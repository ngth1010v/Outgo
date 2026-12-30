package io.github.ngth1010v.outgo.data.repo

import android.content.Context
import androidx.room.withTransaction
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.db.OutgoDatabase
import io.github.ngth1010v.outgo.data.db.SeedPalette
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingEntity
import io.github.ngth1010v.outgo.data.db.entity.SettingKeys
import io.github.ngth1010v.outgo.util.LocalePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The app's mode (see [io.github.ngth1010v.outgo.util.AppMode]) and simple mode's system account:
 * the "Cash" account every expense added in simple mode goes to. The account is an ordinary one;
 * what marks it is its subaccount's id in [SettingKeys.SYSTEM_ACCOUNT_ID], so the schema is the same
 * in both modes and a backup opens in either. [AccountRepository] takes the mark off when the user
 * edits the account.
 */
class AppModeRepository(
    private val context: Context,
    private val db: OutgoDatabase,
    private val accountRepository: AccountRepository,
) {
    private val settings = db.settingDao()
    private val accounts = db.accountDao()

    /** No row (every install and backup from before the modes) means expert. */
    fun observeSimple(): Flow<Boolean> = settings.observe(SettingKeys.APP_MODE).map { it == SIMPLE }

    /** The subaccount simple mode's new expenses go to. */
    fun observeSystemAccountId(): Flow<Long?> = settings.observe(SettingKeys.SYSTEM_ACCOUNT_ID).map { it?.toLongOrNull() }

    /** A new install whose user hasn't picked a mode yet. */
    suspend fun isPickPending(): Boolean = settings.get(SettingKeys.MODE_PENDING) == "1"

    suspend fun setSimple(simple: Boolean) = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (simple) ensureSystemAccount(adoptStarter = isPickPending())
            settings.set(SettingEntity(SettingKeys.MODE_PENDING, "0"))
            settings.set(SettingEntity(SettingKeys.APP_MODE, if (simple) SIMPLE else EXPERT))
        }
    }

    /** At start: simple mode never runs without its account, whatever a restored backup holds. */
    suspend fun repair() = withContext(Dispatchers.IO) {
        db.withTransaction { if (settings.get(SettingKeys.APP_MODE) == SIMPLE) ensureSystemAccount(adoptStarter = false) }
    }

    /** Keeps the marked account while it is in use, else makes and marks a new one. */
    private suspend fun ensureSystemAccount(adoptStarter: Boolean) {
        val marked = settings.get(SettingKeys.SYSTEM_ACCOUNT_ID)?.toLongOrNull()?.let { accounts.findById(it) }
        val parent = marked?.parentId?.let { accounts.findById(it) }
        if (marked?.archived == false && parent?.archived == false) return

        // The language picked in the app, which the application's own context may be behind on.
        val texts = LocalePrefs.wrap(context)
        val cash = texts.getString(R.string.system_account_name)
        val description = texts.getString(R.string.system_account_description)
        val subId = (if (adoptStarter) adoptStarter(cash, description) else null) ?: run {
            var name = cash
            var n = 2
            while (accountRepository.nameTaken(null, name)) name = "$cash ${n++}"
            val iconId = db.iconDao().findByAssetKey("wallet")?.id
            accounts.childIds(accountRepository.create(name, iconId, SeedPalette[0], 0, description = description)).single()
        }
        settings.set(SettingEntity(SettingKeys.SYSTEM_ACCOUNT_ID, subId.toString()))
    }

    /** A new install's untouched starter account becomes the system account; null when there is no such account. */
    private suspend fun adoptStarter(name: String, description: String): Long? {
        val parent = accounts.siblings(null).singleOrNull() ?: return null
        val sub = accounts.siblings(parent.id).singleOrNull() ?: return null
        if (accounts.countTrades(sub.id) > 0) return null
        fun AccountEntity.asSystem() = copy(name = name, description = description, updatedAt = System.currentTimeMillis())
        accounts.update(parent.asSystem())
        accounts.update(sub.asSystem())
        return sub.id
    }

    private companion object {
        const val SIMPLE = "simple"
        const val EXPERT = "expert"
    }
}
