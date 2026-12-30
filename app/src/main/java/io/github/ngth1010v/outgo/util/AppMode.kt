package io.github.ngth1010v.outgo.util

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Simple mode (expenses and budgets only) or expert mode (everything). Simple mode only hides: both
 * work on the same data. Source of truth is the `setting` table
 * ([io.github.ngth1010v.outgo.data.db.entity.SettingKeys.APP_MODE], written by
 * [io.github.ngth1010v.outgo.data.repo.AppModeRepository]); this SharedPreferences mirror lets the
 * first frame draw the right form before the database opens, like [ThemePrefs].
 */
object AppMode {
    private const val KEY = "simple_mode"

    /** Snapshot state, so a switch redraws every screen at once. */
    var simple by mutableStateOf(false)
        private set

    fun load(context: Context) {
        simple = context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun save(context: Context, value: Boolean) {
        simple = value
        context.getSharedPreferences(LocalePrefs.PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
    }
}
