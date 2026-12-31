package io.github.ngth1010v.outgo.ui.setting

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ngth1010v.outgo.data.backup.BackupManager
import io.github.ngth1010v.outgo.data.repo.AppModeRepository
import io.github.ngth1010v.outgo.data.repo.SettingRepository
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.NumberStyle
import io.github.ngth1010v.outgo.util.ThemePrefs
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class SettingViewModel(
    private val backupManager: BackupManager,
    private val settingRepository: SettingRepository,
    private val appModeRepository: AppModeRepository,
) : ViewModel() {

    fun setSimpleMode(simple: Boolean) {
        viewModelScope.launch { appModeRepository.setSimple(simple) }
    }

    /** BCP-47 language tag ("en", "vi"), or "" to follow the system locale. */
    val locale: StateFlow<String> = settingRepository.observeLocale()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    /** Currency symbol appended to every amount. */
    val currency: StateFlow<String> = settingRepository.observeCurrency()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Money.symbol)

    val numberStyle: StateFlow<NumberStyle> = settingRepository.observeNumberStyle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Money.style)

    val decimals: StateFlow<Int> = settingRepository.observeDecimals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Money.decimals)

    val predictEnabled: StateFlow<Boolean> = settingRepository.observePredictEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val predictMinConfidence: StateFlow<Int> = settingRepository.observePredictMinConfidence()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingRepository.DEFAULT_PREDICT_MIN_CONFIDENCE)

    val clearAfterAdd: StateFlow<Boolean> = settingRepository.observeClearAfterAdd()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setClearAfterAdd(on: Boolean) {
        viewModelScope.launch { settingRepository.setClearAfterAdd(on) }
    }

    fun setMonthFirst(on: Boolean) {
        viewModelScope.launch { settingRepository.setMonthFirst(on) }
    }

    fun setAmPm(on: Boolean) {
        viewModelScope.launch { settingRepository.setAmPm(on) }
    }

    /** The theme color, or null for the phone's colors. */
    val themeColor: StateFlow<Int?> = settingRepository.observeThemeColor()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemePrefs.color)

    /** [ThemePrefs.FONT_SYSTEM] or one of [ThemePrefs.FONT_PERCENTS]. */
    fun setFontPercent(percent: Int) {
        viewModelScope.launch { settingRepository.setFontPercent(percent) }
    }

    /** See [ThemePrefs.nameLines]. */
    fun setNameLines(lines: Int) {
        viewModelScope.launch { settingRepository.setNameLines(lines) }
    }

    /** See [ThemePrefs.noAnimation]. */
    fun setNoAnimation(on: Boolean) {
        viewModelScope.launch { settingRepository.setNoAnimation(on) }
    }

    fun setThemeColor(color: Int?) {
        viewModelScope.launch { settingRepository.setThemeColor(color) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingRepository.setThemeMode(mode) }
    }

    fun setPredictEnabled(on: Boolean) {
        viewModelScope.launch { settingRepository.setPredictEnabled(on) }
    }

    fun setPredictMinConfidence(percent: Int) {
        viewModelScope.launch { settingRepository.setPredictMinConfidence(percent) }
    }

    fun setNumberStyle(style: NumberStyle) {
        viewModelScope.launch { settingRepository.setNumberStyle(style) }
    }

    fun setDecimals(decimals: Int) {
        viewModelScope.launch { settingRepository.setDecimals(decimals) }
    }

    fun setCurrency(symbol: String) {
        viewModelScope.launch { settingRepository.setCurrency(symbol) }
    }

    fun setLocale(languageTag: String) {
        viewModelScope.launch { settingRepository.setLocale(languageTag) }
    }

    suspend fun export(uri: Uri): Result<Long> = backupManager.export(uri)

    suspend fun validateRestore(uri: Uri): Result<File> = backupManager.validate(uri)

    fun applyRestore(file: File) {
        // Kills and restarts the process — nothing after this call runs.
        viewModelScope.launch { backupManager.applyAndRestart(file) }
    }
}
