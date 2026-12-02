package app.outgo.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The theme color [app.outgo.ui.theme.OutgoTheme] paints with, null for the phone's own colors.
 * Source of truth is the `setting` table ([app.outgo.data.db.entity.SettingKeys.THEME_COLOR]); this
 * SharedPreferences mirror lets the first frame use it before the database opens, like [CurrencyPrefs].
 */
object ThemePrefs {
    private const val KEY = "theme_color"

    /** Snapshot state, so changing it recolors the app at once. */
    var color by mutableStateOf<Int?>(null)

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE)
        color = if (prefs.contains(KEY)) prefs.getInt(KEY, 0) else null
    }

    fun save(context: Context, value: Int?) {
        color = value
        val edit = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit()
        (if (value == null) edit.remove(KEY) else edit.putInt(KEY, value)).apply()
    }
}
