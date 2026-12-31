package io.github.ngth1010v.outgo.ui.setting

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.backup.RestoreError
import io.github.ngth1010v.outgo.data.backup.RestoreException
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.theme.isAppInDarkTheme
import io.github.ngth1010v.outgo.ui.component.ColorField
import io.github.ngth1010v.outgo.ui.component.ConfirmDialog
import io.github.ngth1010v.outgo.util.LocalePrefs
import io.github.ngth1010v.outgo.util.ThemePrefs
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.ui.mode.ModeDialog
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.NumberStyle
import kotlinx.coroutines.launch
import java.io.File
import io.github.ngth1010v.outgo.util.DateTimePrefs
import io.github.ngth1010v.outgo.util.formatDate
import io.github.ngth1010v.outgo.util.formatTime
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Date
import java.util.Locale

/** The privacy policy (source: docs/privacy.md), hosted on Cloudflare Workers. Play Console links to it too, so keep it working. */
private const val PRIVACY_POLICY_URL = "https://outgo.ngth1010v.workers.dev/license/"
private const val GITHUB_URL = "https://github.com/ngth1010v/Outgo"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(onOpenGuide: () -> Unit, onCompareModes: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel: SettingViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingViewModel(container.backupManager, container.settingRepository, container.appModeRepository) } },
    )
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "2.3.0"
    }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<File?>(null) }
    var showModePicker by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var showNumberStylePicker by remember { mutableStateOf(false) }
    var showDecimalsPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showOverflowPicker by remember { mutableStateOf(false) }
    var showLinesPicker by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    // A theme color close to the warning/delete colors, waiting for the user to confirm it.
    var pendingThemeColor by remember { mutableStateOf<Int?>(null) }
    val locale by viewModel.locale.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val numberStyle by viewModel.numberStyle.collectAsStateWithLifecycle()
    val decimals by viewModel.decimals.collectAsStateWithLifecycle()
    val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()
    val predictEnabled by viewModel.predictEnabled.collectAsStateWithLifecycle()
    val clearAfterAdd by viewModel.clearAfterAdd.collectAsStateWithLifecycle()
    val predictMinConfidence by viewModel.predictMinConfidence.collectAsStateWithLifecycle()

    val exportSuccessTemplate = stringResource(R.string.backup_export_success)
    val exportError = stringResource(R.string.backup_export_failed)
    val invalidFile = stringResource(R.string.backup_restore_invalid_file)
    val newerAppRequired = stringResource(R.string.backup_restore_newer_app_required)
    val corrupted = stringResource(R.string.backup_restore_corrupted)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.export(uri)
                .onSuccess { bytes -> statusMessage = exportSuccessTemplate.format("${bytes / 1024} KB") }
                .onFailure { statusMessage = exportError }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.validateRestore(uri)
                .onSuccess { file -> pendingRestore = file }
                .onFailure { t ->
                    statusMessage = when ((t as? RestoreException)?.error) {
                        RestoreError.NotAnOutgoBackup -> invalidFile
                        RestoreError.NewerAppRequired -> newerAppRequired
                        RestoreError.Corrupted -> corrupted
                        else -> t.message
                    }
                }
        }
    }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_setting)) }) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
        ) {
            SettingRow(
                title = stringResource(R.string.setting_mode),
                subtitle = stringResource(if (AppMode.simple) R.string.mode_simple else R.string.mode_expert),
                onClick = { showModePicker = true },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SectionLabel(stringResource(R.string.setting_section_display))
            SettingRow(
                title = stringResource(R.string.setting_language),
                subtitle = languageLabel(locale),
                onClick = { showLanguagePicker = true },
            )
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.setting_theme_color), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 16.dp))
                ColorField(
                    color = themeColor,
                    onColorChange = { if (it != null && isWarningLikeColor(it)) pendingThemeColor = it else viewModel.setThemeColor(it) },
                    defaultLabel = stringResource(R.string.setting_theme_color_default),
                )
            }
            DarkModeRow(dark = isAppInDarkTheme(), onDarkChange = { viewModel.setThemeMode(if (it) ThemePrefs.MODE_DARK else ThemePrefs.MODE_LIGHT) })
            FontSizeSettings(ThemePrefs.fontPercent, viewModel::setFontPercent)
            SettingRow(
                title = stringResource(R.string.setting_text_overflow),
                subtitle = overflowLabel(ThemePrefs.nameLines > 1),
                onClick = { showOverflowPicker = true },
            )
            if (ThemePrefs.nameLines > 1) {
                SettingRow(
                    title = stringResource(R.string.setting_max_lines),
                    subtitle = linesLabel(ThemePrefs.nameLines),
                    onClick = { showLinesPicker = true },
                )
            }
            SwitchRow(
                stringResource(R.string.setting_no_animation),
                stringResource(R.string.setting_no_animation_desc),
                ThemePrefs.noAnimation,
                viewModel::setNoAnimation,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SectionLabel(stringResource(R.string.setting_section_formats))
            SettingRow(
                title = stringResource(R.string.setting_currency),
                subtitle = currency,
                onClick = { showCurrencyPicker = true },
            )
            SettingRow(
                title = stringResource(R.string.setting_number_format),
                subtitle = numberStyleSample(numberStyle),
                onClick = { showNumberStylePicker = true },
            )
            SettingRow(
                title = stringResource(R.string.setting_decimals),
                subtitle = decimalsLabel(decimals, numberStyle),
                onClick = { showDecimalsPicker = true },
            )
            SettingRow(
                title = stringResource(R.string.setting_date_format),
                subtitle = dateFormatLabel(DateTimePrefs.monthFirst),
                onClick = { showDatePicker = true },
            )
            SettingRow(
                title = stringResource(R.string.setting_time_format),
                subtitle = timeFormatLabel(DateTimePrefs.amPm),
                onClick = { showTimePicker = true },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SectionLabel(stringResource(R.string.setting_section_autofill))
            PredictSettings(predictEnabled, predictMinConfidence, viewModel::setPredictEnabled, viewModel::setPredictMinConfidence)
            SwitchRow(
                stringResource(R.string.setting_clear_after_add),
                stringResource(R.string.setting_clear_after_add_desc),
                clearAfterAdd,
                viewModel::setClearAfterAdd,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SectionLabel(stringResource(R.string.setting_section_data))
            SettingRow(
                title = stringResource(R.string.setting_export_backup),
                subtitle = stringResource(R.string.setting_export_backup_desc),
                onClick = {
                    val name = "outgo-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.sqlite"
                    exportLauncher.launch(name)
                },
            )
            SettingRow(
                title = stringResource(R.string.setting_import_backup),
                subtitle = stringResource(R.string.setting_import_backup_desc),
                onClick = { importLauncher.launch(arrayOf("*/*")) },
            )
            statusMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SectionLabel(stringResource(R.string.setting_section_about))
            SettingRow(
                title = stringResource(R.string.guide_screen_title),
                subtitle = stringResource(R.string.guide_screen_desc),
                onClick = onOpenGuide,
            )
            SettingRow(title = stringResource(R.string.setting_version), subtitle = versionName, onClick = null)
            SettingRow(title = stringResource(R.string.setting_licenses), subtitle = stringResource(R.string.setting_licenses_body), onClick = { showLicenses = true })
            SettingRow(
                title = stringResource(R.string.setting_privacy_policy),
                subtitle = PRIVACY_POLICY_URL.removePrefix("https://"),
                // Throws when no app can open links; the address stays readable in the row.
                onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } },
            )
            SettingRow(
                title = "GitHub", // brand name, same in every language
                subtitle = GITHUB_URL.removePrefix("https://"),
                onClick = { runCatching { uriHandler.openUri(GITHUB_URL) } },
            )
        }
    }

    if (showModePicker) {
        ModeDialog(
            current = AppMode.simple,
            onPick = { simple ->
                showModePicker = false
                if (simple != AppMode.simple) viewModel.setSimpleMode(simple)
            },
            onCompare = onCompareModes,
            onDismiss = { showModePicker = false },
        )
    }

    pendingThemeColor?.let { color ->
        ConfirmDialog(
            title = stringResource(R.string.theme_color_warning_title),
            message = stringResource(R.string.theme_color_warning_message),
            onConfirm = {
                pendingThemeColor = null
                viewModel.setThemeColor(color)
            },
            onDismiss = { pendingThemeColor = null },
            confirmLabel = stringResource(R.string.theme_color_warning_use),
            dismissLabel = stringResource(R.string.theme_color_warning_pick_other),
        )
    }

    pendingRestore?.let { file ->
        ConfirmDialog(
            title = stringResource(R.string.backup_restore_confirm_title),
            message = stringResource(R.string.backup_restore_confirm_message),
            onConfirm = {
                pendingRestore = null
                viewModel.applyRestore(file)
            },
            onDismiss = {
                file.delete()
                pendingRestore = null
            },
        )
    }

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            selected = currency,
            onSelect = { symbol ->
                showCurrencyPicker = false
                viewModel.setCurrency(symbol)
            },
            onDismiss = { showCurrencyPicker = false },
        )
    }

    if (showNumberStylePicker) {
        OptionSheet(
            title = stringResource(R.string.setting_number_format),
            options = NumberStyle.entries,
            selected = numberStyle,
            label = { numberStyleSample(it) },
            onSelect = { style ->
                showNumberStylePicker = false
                viewModel.setNumberStyle(style)
            },
            onDismiss = { showNumberStylePicker = false },
        )
    }

    if (showDecimalsPicker) {
        OptionSheet(
            title = stringResource(R.string.setting_decimals),
            options = (0..Money.MAX_DECIMALS).toList(),
            selected = decimals,
            label = { decimalsLabel(it, numberStyle) },
            onSelect = { n ->
                showDecimalsPicker = false
                viewModel.setDecimals(n)
            },
            onDismiss = { showDecimalsPicker = false },
        )
    }

    if (showDatePicker) {
        OptionSheet(
            title = stringResource(R.string.setting_date_format),
            options = listOf(false, true),
            selected = DateTimePrefs.monthFirst,
            label = { dateFormatLabel(it) },
            onSelect = { monthFirst ->
                showDatePicker = false
                viewModel.setMonthFirst(monthFirst)
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showTimePicker) {
        OptionSheet(
            title = stringResource(R.string.setting_time_format),
            options = listOf(false, true),
            selected = DateTimePrefs.amPm,
            label = { timeFormatLabel(it) },
            onSelect = { amPm ->
                showTimePicker = false
                viewModel.setAmPm(amPm)
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showOverflowPicker) {
        OptionSheet(
            title = stringResource(R.string.setting_text_overflow),
            options = listOf(false, true),
            selected = ThemePrefs.nameLines > 1,
            label = { overflowLabel(it) },
            onSelect = { wrap ->
                showOverflowPicker = false
                // Picking "New line" again keeps the line limit already set.
                if (wrap != ThemePrefs.nameLines > 1) viewModel.setNameLines(if (wrap) 2 else 1)
            },
            onDismiss = { showOverflowPicker = false },
        )
    }

    if (showLinesPicker) {
        OptionSheet(
            title = stringResource(R.string.setting_max_lines),
            options = listOf(2, 3, Int.MAX_VALUE),
            selected = ThemePrefs.nameLines,
            label = { linesLabel(it) },
            onSelect = { lines ->
                showLinesPicker = false
                viewModel.setNameLines(lines)
            },
            onDismiss = { showLinesPicker = false },
        )
    }

    if (showLicenses) LicensesSheet(onDismiss = { showLicenses = false })

    if (showLanguagePicker) {
        LanguagePickerSheet(
            selected = locale,
            onSelect = { tag ->
                showLanguagePicker = false
                // Write the SharedPreferences mirror synchronously before recreating —
                // viewModel.setLocale's DB write is async and attachBaseContext (which
                // runs synchronously inside recreate()) would otherwise still see the
                // previous value, applying the opposite of what was just picked.
                LocalePrefs.set(context, tag)
                viewModel.setLocale(tag)
                (context as? Activity)?.recreate()
            },
            onDismiss = { showLanguagePicker = false },
        )
    }
}

/** BCP-47 language tag ("en", "vi"), or "" to follow the system locale. */
private val LanguageOptions = listOf("", "en", "vi")

@Composable
private fun languageLabel(tag: String): String = when (tag) {
    "en" -> stringResource(R.string.setting_language_english)
    "vi" -> stringResource(R.string.setting_language_vietnamese)
    else -> stringResource(R.string.setting_language_system)
}

/** The custom font size: on/off (off follows the phone), and the size, x0.7 to x1.3. */
@Composable
private fun FontSizeSettings(percent: Int, onPercentChange: (Int) -> Unit) {
    val custom = percent != ThemePrefs.FONT_SYSTEM
    val range = ThemePrefs.FONT_PERCENTS
    // Turning it on starts from the size on screen now, so nothing jumps.
    val current = ((LocalDensity.current.fontScale * 20).roundToInt() * 5).coerceIn(range)
    SwitchRow(
        stringResource(R.string.setting_font_custom),
        stringResource(R.string.setting_font_custom_desc),
        custom,
        { onPercentChange(if (it) current else ThemePrefs.FONT_SYSTEM) },
    )
    if (!custom) return
    // Follows the finger; applied once let go, since applying recreates the activity.
    var value by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    val shown = (value / 5).roundToInt() * 5
    val label = stringResource(R.string.setting_font_size, "x${shown / 100}.${(shown % 100).toString().padStart(2, '0')}")
    Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
    Slider(
        value = value,
        onValueChange = { value = it },
        onValueChangeFinished = { onPercentChange((value / 5).roundToInt() * 5) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = 11,
        // At x0.7 the thumb is at the screen edge, where a drag would be the back gesture.
        modifier = Modifier.systemGestureExclusion().semantics { contentDescription = label },
    )
}

@Composable
private fun overflowLabel(wrap: Boolean): String =
    stringResource(if (wrap) R.string.setting_text_overflow_wrap else R.string.setting_text_overflow_cut)

@Composable
private fun linesLabel(lines: Int): String =
    if (lines == Int.MAX_VALUE) stringResource(R.string.setting_max_lines_unlimited) else lines.toString()

/**
 * Dark mode on/off. Until the first flip it shows the phone's mode (the setting follows the phone);
 * a flip then fixes the app to light or dark.
 */
@Composable
private fun DarkModeRow(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDarkChange(!dark) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.setting_theme_mode), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 16.dp))
        Switch(checked = dark, onCheckedChange = onDarkChange)
    }
}

/** "2 (1,234.00)": [n] decimals, with a sample written in [style]. */
private fun decimalsLabel(n: Int, style: NumberStyle): String =
    "$n (1${style.grouping}234" + (if (n > 0) style.decimal + "0".repeat(n) else "") + ")"

/** "1,234.56" written in [style], whatever the current one is. */
private fun numberStyleSample(style: NumberStyle): String = "1${style.grouping}234${style.decimal}56"

/** "dd/mm/yyyy (31/12/2026)": the sample's day can't be read as a month. */
private fun dateFormatLabel(monthFirst: Boolean): String =
    (if (monthFirst) "mm/dd/yyyy" else "dd/mm/yyyy") + " (" + formatDate(LocalDate.of(2026, 12, 31), monthFirst) + ")"

/** "24h (14:30)", "AM/PM (2:30 PM)". */
private fun timeFormatLabel(amPm: Boolean): String =
    (if (amPm) "AM/PM" else "24h") + " (" + formatTime(LocalTime.of(14, 30), amPm) + ")"

@Composable
private fun LanguagePickerSheet(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    OptionSheet(stringResource(R.string.setting_language), LanguageOptions, selected, { languageLabel(it) }, onSelect, onDismiss)
}

/** A bottom sheet of radio rows; picking one calls [onSelect]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> OptionSheet(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(option) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = option == selected, onClick = { onSelect(option) })
                    Text(label(option), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** The Trade screen's predictions: on/off, and the confidence a prediction needs to show. */
@Composable
private fun PredictSettings(enabled: Boolean, minConfidence: Int, onEnabledChange: (Boolean) -> Unit, onMinConfidenceChange: (Int) -> Unit) {
    SwitchRow(stringResource(R.string.setting_predict), stringResource(R.string.setting_predict_desc), enabled, onEnabledChange)
    if (!enabled) return
    // Follows the finger; stored once let go.
    var value by remember(minConfidence) { mutableFloatStateOf(minConfidence.toFloat()) }
    Text(stringResource(R.string.setting_predict_confidence, value.roundToInt()), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
    Text(stringResource(R.string.setting_predict_confidence_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Slider(
        value = value,
        onValueChange = { value = it },
        onValueChangeFinished = { onMinConfidenceChange(value.roundToInt()) },
        valueRange = 10f..100f,
        steps = 17,
    )
}

@Composable
internal fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
internal fun SettingRow(title: String, subtitle: String?, onClick: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = 10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Red through orange to yellow (hue 345-65 degrees), saturated and bright enough to read as that
 * hue: a theme in it blends with the red delete and yellow warning colors.
 */
private fun isWarningLikeColor(color: Int): Boolean {
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) }
    return (hsv[0] >= 345f || hsv[0] <= 65f) && hsv[1] >= 0.35f && hsv[2] >= 0.35f
}
