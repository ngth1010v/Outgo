package io.github.ngth1010v.outgo

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import io.github.ngth1010v.outgo.data.backup.BackupManager
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.nav.OutgoRoot
import io.github.ngth1010v.outgo.ui.theme.AppMotion
import io.github.ngth1010v.outgo.ui.theme.OutgoTheme
import io.github.ngth1010v.outgo.ui.theme.isAppInDarkTheme
import io.github.ngth1010v.outgo.util.LocalePrefs
import io.github.ngth1010v.outgo.util.ThemePrefs

class MainActivity : ComponentActivity() {
    /** The font size this activity was built with. */
    private var fontPercent = ThemePrefs.FONT_SYSTEM

    override fun attachBaseContext(newBase: Context) {
        fontPercent = ThemePrefs.fontPercent
        super.attachBaseContext(ThemePrefs.wrapFont(LocalePrefs.wrap(newBase)))
    }

    override fun onStart() {
        super.onStart()
        AppMotion.system = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // Switches off the plain-color "starting" theme (see themes.xml) and
        // into the real Material theme before the first Compose frame.
        setTheme(R.style.Theme_Outgo)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OutgoApp).container
        // Only on a fresh launch, so rotating later doesn't yank the user back to Setting.
        val openSetting = savedInstanceState == null &&
            intent.getBooleanExtra(BackupManager.EXTRA_RESTORED, false)

        // The default recomposer, except that AppMotion says how long animations take.
        setContent(window.decorView.createLifecycleAwareWindowRecomposer(AppMotion, lifecycle)) {
            // System bar icons follow the app's light/dark pick, not only the phone's.
            val dark = isAppInDarkTheme()
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { dark },
                )
            }
            // Picked in Settings, or brought by a restored backup.
            LaunchedEffect(ThemePrefs.fontPercent) { if (ThemePrefs.fontPercent != fontPercent) recreate() }
            CompositionLocalProvider(LocalAppContainer provides container) {
                OutgoTheme {
                    OutgoRoot(openSetting = openSetting)
                }
            }
        }
    }
}

// The scrims enableEdgeToEdge() uses by default (androidx.activity keeps its own private).
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
