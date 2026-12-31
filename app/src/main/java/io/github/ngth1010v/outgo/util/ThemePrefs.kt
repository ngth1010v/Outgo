package io.github.ngth1010v.outgo.util

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The theme color and light/dark mode [io.github.ngth1010v.outgo.ui.theme.OutgoTheme] paints with,
 * the font size, and how many lines a name may take.
 * Source of truth is the `setting` table ([io.github.ngth1010v.outgo.data.db.entity.SettingKeys.THEME_COLOR],
 * [io.github.ngth1010v.outgo.data.db.entity.SettingKeys.THEME_MODE]); this SharedPreferences mirror lets the first
 * frame use them before the database opens, like [CurrencyPrefs].
 */
object ThemePrefs {
    private const val KEY = "theme_color"
    private const val KEY_MODE = "theme_mode"

    private const val KEY_FONT = "font_percent"
    private const val KEY_LINES = "name_lines"
    private const val KEY_NO_ANIMATION = "no_animation"

    /** Follow the phone's font size. */
    const val FONT_SYSTEM = 0

    /** The custom font sizes, in steps of 5. */
    val FONT_PERCENTS = 70..130

    const val MODE_SYSTEM = ""
    const val MODE_LIGHT = "light"
    const val MODE_DARK = "dark"

    /** Snapshot state, so changing it recolors the app at once. */
    var color by mutableStateOf<Int?>(null)

    /** [MODE_SYSTEM], [MODE_LIGHT] or [MODE_DARK]. Snapshot state, like [color]. */
    var mode by mutableStateOf(MODE_SYSTEM)

    /** [FONT_SYSTEM] or one of [FONT_PERCENTS]. Applied by [wrapFont]; MainActivity recreates itself when it changes. */
    var fontPercent by mutableIntStateOf(FONT_SYSTEM)

    /**
     * The `maxLines` of every name and note: 1 cuts them with "…", more lets them wrap, and
     * [Int.MAX_VALUE] never cuts. Buttons, toggles, tables and chart labels stay on one line.
     */
    var nameLines by mutableIntStateOf(1)

    /** Animations jump to their end, except a swipe's; see [io.github.ngth1010v.outgo.ui.theme.AppMotion]. */
    var noAnimation by mutableStateOf(false)

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE)
        color = if (prefs.contains(KEY)) prefs.getInt(KEY, 0) else null
        mode = prefs.getString(KEY_MODE, MODE_SYSTEM) ?: MODE_SYSTEM
        fontPercent = prefs.getInt(KEY_FONT, FONT_SYSTEM)
        nameLines = prefs.getInt(KEY_LINES, 1)
        noAnimation = prefs.getBoolean(KEY_NO_ANIMATION, false)
    }

    fun save(context: Context, value: Int?) {
        color = value
        val edit = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit()
        (if (value == null) edit.remove(KEY) else edit.putInt(KEY, value)).apply()
    }

    fun saveFontPercent(context: Context, value: Int) {
        fontPercent = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_FONT, value).apply()
    }

    fun saveNameLines(context: Context, value: Int) {
        nameLines = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putInt(KEY_LINES, value).apply()
    }

    fun saveNoAnimation(context: Context, value: Boolean) {
        noAnimation = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_NO_ANIMATION, value).apply()
    }

    /**
     * Wraps [context] with the picked font size, for the activity's `attachBaseContext`. On the
     * context rather than through LocalDensity, so sheets and dialogs (windows of their own, which
     * read the context's density again) follow it too.
     */
    fun wrapFont(context: Context): Context {
        if (fontPercent == FONT_SYSTEM) return context
        val config = Configuration().apply {
            // This override replaces the one LocalePrefs.wrap made, so it carries the picked language on.
            setLocales(context.resources.configuration.locales)
            fontScale = fontPercent / 100f
        }
        return context.createConfigurationContext(config)
    }

    fun saveMode(context: Context, value: String) {
        mode = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_MODE, value).apply()
        // Also tells the system (API 31+, kept across restarts), so the starting window and
        // values-night resources match the pick before Compose draws anything.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (value) {
                    MODE_LIGHT -> UiModeManager.MODE_NIGHT_NO
                    MODE_DARK -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_AUTO
                },
            )
        }
    }
}
