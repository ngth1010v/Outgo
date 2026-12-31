package io.github.ngth1010v.outgo

import android.app.Application
import android.content.Context
import io.github.ngth1010v.outgo.di.AppContainer
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.util.LocalePrefs
import io.github.ngth1010v.outgo.util.CurrencyPrefs
import io.github.ngth1010v.outgo.util.DateTimePrefs
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.ThemePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class OutgoApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocalePrefs.wrap(base))
    }

    /** Long-lived scope for work that should survive any single screen (e.g. warming up the DB). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Read from the prefs mirror, not the database: the Trade screen's amount field paints
        // this symbol in the first frame, long before the database finishes opening.
        Money.symbol = CurrencyPrefs.get(this)
        Money.style = CurrencyPrefs.getNumberStyle(this)
        Money.decimals = CurrencyPrefs.getDecimals(this)
        ThemePrefs.load(this)
        DateTimePrefs.load(this)
        AppMode.load(this)

        // Kick off opening the database on a background thread right away so it's
        // usually already open by the time the Trade screen asks for data — but
        // never block the very first Compose frame on it (see architecture.md §4).
        appScope.launch(Dispatchers.IO) {
            container.database.openHelper.writableDatabase
            // Decode icons in the background so no screen has to swap placeholders in mid-slide.
            launch { container.iconStore.warmUp() }
            // A new month's budget-offset transfers, made once per month on the first start in it.
            launch { container.budgetRepository.settleAccountOffsets() }
            launch { container.appModeRepository.repair() }
            launch { container.appModeRepository.observeSimple().collect { AppMode.save(this@OutgoApp, it) } }
            // Keeps the currency symbol every screen formats with in sync with the setting
            // row. Money.symbol is snapshot state, so this also covers changing it at runtime.
            launch { container.settingRepository.observeNumberStyle().collect { Money.style = it } }
            launch { container.settingRepository.observeDecimals().collect { Money.decimals = it } }
            // Also refreshes the mirror after a restore brings another theme color.
            launch { container.settingRepository.observeThemeColor().collect { ThemePrefs.save(this@OutgoApp, it) } }
            launch { container.settingRepository.observeThemeMode().collect { ThemePrefs.saveMode(this@OutgoApp, it) } }
            launch { container.settingRepository.observeFontPercent().collect { ThemePrefs.saveFontPercent(this@OutgoApp, it) } }
            launch { container.settingRepository.observeNameLines().collect { ThemePrefs.saveNameLines(this@OutgoApp, it) } }
            launch { container.settingRepository.observeNoAnimation().collect { ThemePrefs.saveNoAnimation(this@OutgoApp, it) } }
            launch { container.settingRepository.observeMonthFirst().collect { DateTimePrefs.saveMonthFirst(this@OutgoApp, it) } }
            launch { container.settingRepository.observeAmPm().collect { DateTimePrefs.saveAmPm(this@OutgoApp, it) } }
            container.settingRepository.observeCurrency().collect { Money.symbol = it }
        }
    }
}
