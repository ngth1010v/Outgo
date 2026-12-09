package io.github.ngth1010v.outgo.ui.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ngth1010v.outgo.data.db.dao.AccountWithProgress
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.repo.AccountRepository
import io.github.ngth1010v.outgo.data.repo.SavingsSetting
import io.github.ngth1010v.outgo.domain.AccountPrivacy
import io.github.ngth1010v.outgo.util.MonthKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class BalanceViewModel(private val accountRepository: AccountRepository) : ViewModel() {

    val accounts: StateFlow<List<AccountWithProgress>> = accountRepository.observeActiveWithProgress(MonthKey.current())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun hasTrades(accountId: Long): Boolean = accountRepository.hasTrades(accountId)
    suspend fun childCount(parentId: Long): Int = accountRepository.childCount(parentId)

    /** See [AccountRepository.nameTaken]; after any queued save. */
    suspend fun nameTaken(parentId: Long?, name: String, exceptId: Long?): Boolean =
        writes.withLock { accountRepository.nameTaken(parentId, name, exceptId) }

    fun create(
        name: String, iconId: Long?, color: Int, balance: Long, accountType: Int, savings: SavingsSetting?, monthKey: Int, description: String?, parentId: Long?,
        parentSavingExempt: Boolean, privacy: AccountPrivacy, openingAt: Long,
    ) {
        write { accountRepository.create(name, iconId, color, balance, accountType, savings, monthKey, description, parentId, parentSavingExempt, privacy, openingAt) }
    }

    fun setParentSavingExempt(accountId: Long, exempt: Boolean) {
        write { accountRepository.setParentSavingExempt(accountId, exempt) }
    }

    fun setPrivacy(accountId: Long, privacy: AccountPrivacy) {
        write { accountRepository.setPrivacy(accountId, privacy) }
    }

    fun update(accountId: Long, name: String, iconId: Long?, color: Int, balance: Long?, accountType: Int, description: String?, openingAt: Long?) {
        write { accountRepository.update(accountId, name, iconId, color, balance, accountType, description, openingAt) }
    }

    suspend fun savingsAt(accountId: Long, monthKey: Int): SavingsSetting? = 
        // After any queued save, so a month just left reads back what was saved.
        writes.withLock { accountRepository.savingsAt(accountId, monthKey) }

    /** What [accountId]'s target sums in [monthKey] from its subaccounts', after any queued save. */
    suspend fun childTargetSum(accountId: Long, monthKey: Int): Long =
        writes.withLock { accountRepository.childTargetSum(accountId, monthKey) }

    fun setSavingsMonth(accountId: Long, monthKey: Int, setting: SavingsSetting) {
        write { accountRepository.setSavingsMonth(accountId, monthKey, setting) }
    }

    /** Runs editor saves one after another, in the order they were asked for. */
    private val writes = Mutex()
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writes.withLock { block() } }
    }

    fun reorder(lists: Map<Long?, List<Long>>) {
        viewModelScope.launch { accountRepository.reorder(lists) }
    }

    fun deleteOrArchive(account: AccountEntity) {
        write { accountRepository.deleteOrArchive(account) }
    }
}
