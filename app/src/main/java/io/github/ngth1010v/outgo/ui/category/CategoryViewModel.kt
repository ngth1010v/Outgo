package io.github.ngth1010v.outgo.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ngth1010v.outgo.data.db.dao.BudgetWithProgress
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.data.repo.AccountRepository
import io.github.ngth1010v.outgo.data.repo.BudgetRepository
import io.github.ngth1010v.outgo.data.repo.BudgetSetting
import io.github.ngth1010v.outgo.data.repo.CategoryRepository
import io.github.ngth1010v.outgo.domain.BudgetKind
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.util.MonthKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CategoryUiState(
    val type: Int = CategoryKind.EXPENSE,
    val parents: List<CategoryEntity> = emptyList(),
    val childrenByParent: Map<Long, List<CategoryEntity>> = emptyMap(),
    val budgetsByCategory: Map<Long, BudgetWithProgress> = emptyMap(),
    /** The active accounts (parents too, to group the subaccounts), for a budget's account offset. */
    val accounts: List<AccountEntity> = emptyList(),
    /** The other type's lists, for the swipe preview; null inside it. */
    val other: CategoryUiState? = null,
)

class CategoryViewModel(
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    accountRepository: AccountRepository,
) : ViewModel() {

    private val type = MutableStateFlow(CategoryKind.EXPENSE)

    // Both types observed at once, so a swipe can draw the other type's list too.
    val state: StateFlow<CategoryUiState> = combine(
        type,
        categoryRepository.observeAllOfType(CategoryKind.EXPENSE),
        categoryRepository.observeAllOfType(CategoryKind.INCOME),
        budgetRepository.observeWithProgress(MonthKey.current()),
        accountRepository.observeAll(),
    ) { t, expense, income, budgets, allAccounts ->
        val accounts = allAccounts.filter { !it.archived }
        val budgetsByCategory = budgets.filter { it.kind == BudgetKind.LIMIT && it.categoryId != null }
            .associateBy { it.categoryId!! }
        fun ofType(kind: Int, all: List<CategoryEntity>) = CategoryUiState(
            type = kind,
            parents = all.filter { it.parentId == null },
            childrenByParent = all.filter { it.parentId != null }.groupBy { it.parentId!! },
            budgetsByCategory = budgetsByCategory,
            accounts = accounts,
        )
        val expenseState = ofType(CategoryKind.EXPENSE, expense)
        val incomeState = ofType(CategoryKind.INCOME, income)
        if (t == CategoryKind.EXPENSE) expenseState.copy(other = incomeState) else incomeState.copy(other = expenseState)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryUiState())

    fun setType(newType: Int) {
        type.value = newType
    }

    /** See [CategoryRepository.nameTaken]; [type] null: the type shown. After any queued save. */
    suspend fun nameTaken(type: Int?, parentId: Long?, name: String, exceptId: Long?): Boolean =
        writes.withLock { categoryRepository.nameTaken(type ?: this.type.value, parentId, name, exceptId) }

    suspend fun childCount(parentId: Long): Int = categoryRepository.childCount(parentId)
    suspend fun hasTrades(categoryId: Long): Boolean = categoryRepository.hasTrades(categoryId)

    fun createParent(name: String, iconId: Long?, color: Int, budget: BudgetSetting?, monthKey: Int, description: String?) {
        write { categoryRepository.createParent(type.value, name, iconId, color, budget, monthKey, description) }
    }

    fun createChild(parentId: Long, name: String, iconId: Long?, color: Int, budget: BudgetSetting?, monthKey: Int, description: String?, parentBudgetExempt: Boolean) {
        write { categoryRepository.createChild(parentId, name, iconId, color, budget, monthKey, description, parentBudgetExempt) }
    }

    fun setParentBudgetExempt(categoryId: Long, exempt: Boolean) {
        write { categoryRepository.setParentBudgetExempt(categoryId, exempt) }
    }

    fun update(category: CategoryEntity, name: String, iconId: Long?, color: Int, description: String?) {
        write { categoryRepository.update(category, name, iconId, color, description) }
    }

    suspend fun budgetAt(categoryId: Long, monthKey: Int): BudgetSetting? = 
        // After any queued save, so a month just left reads back what was saved.
        writes.withLock { budgetRepository.settingAt(categoryId, monthKey) }

    /** What [categoryId]'s budget sums in [monthKey] from its subcategories', after any queued save. */
    suspend fun childLimitSum(categoryId: Long, monthKey: Int): Long =
        writes.withLock { budgetRepository.childLimitSum(categoryId, monthKey) }

    fun setBudgetMonth(categoryId: Long, monthKey: Int, setting: BudgetSetting) {
        write { budgetRepository.setMonth(categoryId, monthKey, setting) }
    }

    /** Runs editor saves one after another, in the order they were asked for. */
    private val writes = Mutex()
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writes.withLock { block() } }
    }

    fun reorder(lists: Map<Long?, List<Long>>) {
        viewModelScope.launch { categoryRepository.reorder(lists) }
    }

    fun deleteOrArchive(category: CategoryEntity) {
        write { categoryRepository.deleteOrArchive(category) }
    }
}
