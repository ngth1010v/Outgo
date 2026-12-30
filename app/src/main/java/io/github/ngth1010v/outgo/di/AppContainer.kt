package io.github.ngth1010v.outgo.di

import android.content.Context
import io.github.ngth1010v.outgo.data.backup.BackupManager
import io.github.ngth1010v.outgo.data.db.OutgoDatabase
import io.github.ngth1010v.outgo.data.draft.DraftStore
import io.github.ngth1010v.outgo.data.icon.IconStore
import io.github.ngth1010v.outgo.data.repo.AccountRepository
import io.github.ngth1010v.outgo.data.repo.AppModeRepository
import io.github.ngth1010v.outgo.data.repo.BudgetRepository
import io.github.ngth1010v.outgo.data.repo.CategoryRepository
import io.github.ngth1010v.outgo.data.repo.SettingRepository
import io.github.ngth1010v.outgo.data.repo.TradeRepository

/**
 * Hand-rolled dependency graph — no Hilt/Koin. Everything is `by lazy`, so
 * building the container in [io.github.ngth1010v.outgo.OutgoApp.onCreate] costs effectively
 * nothing; the database itself isn't opened until something first touches
 * [database], which happens on a background thread (see OutgoApp).
 */
class AppContainer(private val context: Context) {

    val database: OutgoDatabase by lazy { OutgoDatabase.build(context) }

    val iconStore: IconStore by lazy { IconStore(context, database.iconDao()) }

    val tradeRepository: TradeRepository by lazy { TradeRepository(database.tradeDao()) }

    val accountRepository: AccountRepository by lazy {
        AccountRepository(database, database.accountDao(), tradeRepository)
    }

    val budgetRepository: BudgetRepository by lazy { BudgetRepository(database, database.budgetDao(), tradeRepository) }

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepository(database, database.categoryDao(), budgetRepository)
    }

    val settingRepository: SettingRepository by lazy { SettingRepository(context, database.settingDao()) }

    val appModeRepository: AppModeRepository by lazy { AppModeRepository(context, database, accountRepository) }

    /** The draft list: in memory only, see [DraftStore]. */
    val draftStore: DraftStore by lazy { DraftStore() }

    val statDao get() = database.statDao()

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = context,
            databaseProvider = { database },
            closeDatabase = { database.close() },
        )
    }
}
