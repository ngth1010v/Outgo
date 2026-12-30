package io.github.ngth1010v.outgo.data.repo

import androidx.room.withTransaction
import io.github.ngth1010v.outgo.data.db.OutgoDatabase
import io.github.ngth1010v.outgo.data.db.dao.AccountDao
import io.github.ngth1010v.outgo.data.db.dao.AccountWithProgress
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.SavingsMonthEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingKeys
import io.github.ngth1010v.outgo.domain.AccountPrivacy
import io.github.ngth1010v.outgo.domain.AccountType
import io.github.ngth1010v.outgo.domain.sameName
import io.github.ngth1010v.outgo.util.MonthKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext

/**
 * A savings account's target for one month, as the account editor shows and saves it.
 * [sumChildren] (a parent account only): the target is its subaccounts' targets summed; [target] is kept.
 */
data class SavingsSetting(val enabled: Boolean, val target: Long, val sumChildren: Boolean = false)

/** Each of [accounts]' privacy settings as they apply, its parent's included (see [AccountPrivacy.resolve]), by id. */
fun resolvePrivacy(accounts: List<AccountEntity>): Map<Long, AccountPrivacy> {
    val byId = accounts.associateBy { it.id }
    return accounts.associate { a ->
        a.id to AccountPrivacy.resolve(a.ownPrivacy, a.parentId?.let { byId[it] }?.ownPrivacy, a.accountType == AccountType.SAVINGS)
    }
}

/**
 * `account.balance` is never assigned directly here — editing "current
 * balance" in the UI is translated into an adjustment [TradeRepository]
 * trade, so the balance always stays equal to the sum of that account's
 * trades (see architecture.md §7.3).
 */
class AccountRepository(
    private val db: OutgoDatabase,
    private val accountDao: AccountDao,
    private val tradeRepository: TradeRepository,
) {
    fun observeActive(): Flow<List<AccountEntity>> = accountDao.observeActive()
    /** Shared by Home and Accounts: one live query per month however many screens watch it. */
    fun observeActiveWithProgress(monthKey: Int): Flow<List<AccountWithProgress>> = synchronized(progress) {
        progress.getOrPut(monthKey) {
            accountDao.observeActiveWithProgress(monthKey, MonthKey.minus(monthKey, 1))
                .shareIn(shareScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1)
        }
    }

    private val progress = HashMap<Int, Flow<List<AccountWithProgress>>>()
    private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    fun observeAll(): Flow<List<AccountEntity>> = accountDao.observeAll()

    suspend fun findById(id: Long): AccountEntity? = withContext(Dispatchers.IO) { accountDao.findById(id) }

    /**
     * Creates a subaccount of [parentId], or with null a parent plus its default subaccount (same
     * name, icon, color, description and type): trades only ever target a subaccount. The
     * [initialBalance] goes to the subaccount as its opening balance, dated [openingAt]; [savings]
     * to the account created at that level.
     * A savings parent's subaccounts are always savings accounts too.
     */
    suspend fun create(
        name: String,
        iconId: Long?,
        color: Int,
        initialBalance: Long,
        accountType: Int = AccountType.NORMAL,
        savings: SavingsSetting? = null,
        monthKey: Int = MonthKey.current(),
        description: String? = null,
        parentId: Long? = null,
        parentSavingExempt: Boolean = false,
        privacy: AccountPrivacy = AccountPrivacy(),
        openingAt: Long = System.currentTimeMillis(),
    ): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val type = if (parentId != null && accountDao.findById(parentId)?.accountType == AccountType.SAVINGS) AccountType.SAVINGS else accountType
            fun row(parent: Long?, order: Int) = AccountEntity(
                parentId = parent,
                name = name,
                description = description,
                iconId = iconId,
                balance = 0,
                color = color,
                accountType = type,
                sortOrder = order,
                createdAt = now,
                updatedAt = now,
            )
            // The privacy settings go on the account created at this level; a new parent's default
            // subaccount follows them through its parent.
            val id = accountDao.insert(
                row(parentId, accountDao.maxSortOrder(parentId) + 1).copy(
                    parentSavingExempt = parentId != null && parentSavingExempt,
                    hideBalance = privacy.hideBalance,
                    hideSavingProgress = privacy.progressHide,
                    savingProgressInAnalysis = privacy.progressInAnalysis,
                ),
            )
            val subId = if (parentId == null) accountDao.insert(row(id, 0)) else id
            if (initialBalance != 0L) tradeRepository.recordAdjustment(subId, initialBalance, openingAt)
            if (savings != null && type == AccountType.SAVINGS) setSavingsMonth(id, monthKey, savings)
            id
        }
    }

    /**
     * [newBalance] is null for a parent: its balance is its subaccounts', not set by hand. A parent
     * made a savings account makes its subaccounts savings ones too (the editor asks first).
     * [openingAt] dates the change when it is the account's opening balance (it has no history
     * yet); otherwise the change is an adjustment made now.
     */
    suspend fun update(
        accountId: Long,
        name: String,
        iconId: Long?,
        color: Int,
        newBalance: Long?,
        accountType: Int,
        description: String?,
        openingAt: Long? = null,
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val existing = accountDao.findById(accountId) ?: return@withTransaction
            val opening = openingAt?.takeIf { accountDao.countTrades(accountId) == 0 }
            accountDao.update(
                existing.copy(
                    name = name,
                    description = description,
                    iconId = iconId,
                    color = color,
                    accountType = accountType,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            if (existing.isParent && accountType == AccountType.SAVINGS) accountDao.setTypeWithChildren(listOf(accountId), AccountType.SAVINGS)
            val delta = (newBalance ?: existing.balance) - existing.balance
            if (delta != 0L) tradeRepository.recordAdjustment(accountId, delta, opening ?: System.currentTimeMillis())
            val edited = existing.name != name || existing.description != description || existing.iconId != iconId ||
                existing.color != color || existing.accountType != accountType || delta != 0L
            if (edited) releaseSystemAccount(accountId)
        }
    }

    /** Leaves a subaccount's income out of its parent's savings progress (or counts it again), in every month. */
    suspend fun setParentSavingExempt(accountId: Long, exempt: Boolean) =
        withContext(Dispatchers.IO) {
            accountDao.setParentSavingExempt(accountId, exempt)
            releaseSystemAccount(accountId)
        }

    /** Saves [accountId]'s own privacy settings; a parent's cover its subaccounts as they are read (see [resolvePrivacy]). */
    suspend fun setPrivacy(accountId: Long, privacy: AccountPrivacy) = withContext(Dispatchers.IO) {
        accountDao.setPrivacy(accountId, privacy.hideBalance, privacy.progressHide, privacy.progressInAnalysis)
        releaseSystemAccount(accountId)
    }

    /**
     * The user edited [accountId]: if it is simple mode's system account (or its parent), it becomes
     * an ordinary account of theirs, and the next switch to simple mode makes a new one.
     */
    private suspend fun releaseSystemAccount(accountId: Long) {
        val subId = db.settingDao().get(SettingKeys.SYSTEM_ACCOUNT_ID)?.toLongOrNull() ?: return
        if (accountId == subId || accountDao.findById(subId)?.parentId == accountId) {
            db.settingDao().set(SettingEntity(SettingKeys.SYSTEM_ACCOUNT_ID, ""))
        }
    }

    /** [accountId]'s savings target in effect in [monthKey], or null when it has none by then. */
    suspend fun savingsAt(accountId: Long, monthKey: Int): SavingsSetting? = withContext(Dispatchers.IO) {
        accountDao.savingsAt(accountId, monthKey)?.let { SavingsSetting(it.enabled, it.target, it.sumChildren) }
    }

    /** Every savings target snapshot, oldest first within an account. */
    suspend fun allSavingsMonths(): List<SavingsMonthEntity> = withContext(Dispatchers.IO) { accountDao.allSavingsMonths() }

    /** What [accountId]'s target sums in [monthKey] when it sums its subaccounts'. */
    suspend fun childTargetSum(accountId: Long, monthKey: Int): Long =
        withContext(Dispatchers.IO) { accountDao.childTargetSum(accountId, monthKey) }

    /**
     * Saves [setting] as [accountId]'s savings target from [monthKey] on. Like
     * [BudgetRepository.setMonth], a past month's edit first gives the month after a snapshot of
     * what it had, so it changes only that month.
     */
    suspend fun setSavingsMonth(accountId: Long, monthKey: Int, setting: SavingsSetting) = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (monthKey < MonthKey.current()) {
                val next = MonthKey.minus(monthKey, -1)
                if (!accountDao.hasSavingsMonth(accountId, next)) {
                    accountDao.putSavingsMonth(
                        accountDao.savingsAt(accountId, next)?.copy(monthKey = next)
                            ?: SavingsMonthEntity(accountId, next, enabled = false, target = 0),
                    )
                }
            }
            accountDao.putSavingsMonth(SavingsMonthEntity(accountId, monthKey, setting.enabled, setting.target, setting.sumChildren))
            releaseSystemAccount(accountId)
        }
    }

    suspend fun hasTrades(accountId: Long): Boolean = withContext(Dispatchers.IO) { accountDao.countTrades(accountId) > 0 }
    /** Whether an active account under [parentId] (null: the parents), other than [exceptId], is already called [name] (see [sameName]). */
    suspend fun nameTaken(parentId: Long?, name: String, exceptId: Long? = null): Boolean = withContext(Dispatchers.IO) {
        accountDao.siblings(parentId).any { it.id != exceptId && sameName(it.name, name) }
    }

    suspend fun childCount(parentId: Long): Int = withContext(Dispatchers.IO) { accountDao.childIds(parentId).size }

    /**
     * Saves each list's order as its rows' sort_order, under that list's parent (null: the top
     * level). A subaccount listed under a new parent moves there, its history with it; one moved
     * into a savings parent becomes a savings account (the list asks first).
     */
    suspend fun reorder(lists: Map<Long?, List<Long>>) = withContext(Dispatchers.IO) {
        db.withTransaction {
            // Another order leaves the system account as it is; another parent is an edit.
            lists.forEach { (parentId, ids) -> ids.forEach { if (accountDao.findById(it)?.parentId != parentId) releaseSystemAccount(it) } }
            lists.forEach { (parentId, ids) -> ids.forEachIndexed { index, id -> accountDao.setPosition(id, parentId, index) } }
            val savingsParents = lists.keys.filterNotNull().filter { accountDao.findById(it)?.accountType == AccountType.SAVINGS }
            if (savingsParents.isNotEmpty()) accountDao.setTypeWithChildren(savingsParents, AccountType.SAVINGS)
        }
    }

    /**
     * Hard-deletes an account with no history, otherwise archives it (hidden, history kept). A
     * parent first applies that to each subaccount, and is archived while an archived one remains.
     */
    suspend fun deleteOrArchive(account: AccountEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            releaseSystemAccount(account.id)
            val ids = (if (account.isParent) accountDao.childIds(account.id) else emptyList()) + account.id
            for (id in ids) {
                val row = accountDao.findById(id) ?: continue
                if (accountDao.countTrades(id) > 0 || accountDao.childIds(id).isNotEmpty()) {
                    accountDao.update(row.copy(archived = true))
                } else {
                    accountDao.delete(row)
                }
            }
        }
    }
}
