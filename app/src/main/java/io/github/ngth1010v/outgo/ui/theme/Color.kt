package io.github.ngth1010v.outgo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// Static fallback palette for API < 31 (no dynamic color). Loosely modeled
// after a Material 3 tonal scheme seeded from the brand green.
val md_light_primary = Color(0xFF3B6E5A)
val md_light_onPrimary = Color(0xFFFFFFFF)
val md_light_primaryContainer = Color(0xFFBCF0D6)
val md_light_onPrimaryContainer = Color(0xFF00210F)
val md_light_secondary = Color(0xFF4C6358)
val md_light_background = Color(0xFFFBFDF9)
val md_light_surface = Color(0xFFFBFDF9)
val md_light_onSurface = Color(0xFF191C1A)
val md_light_surfaceVariant = Color(0xFFDCE5DD)
val md_light_error = Color(0xFFBA1A1A)

val md_dark_primary = Color(0xFFA1D3BB)
val md_dark_onPrimary = Color(0xFF003820)
val md_dark_primaryContainer = Color(0xFF20513F)
val md_dark_onPrimaryContainer = Color(0xFFBCF0D6)
val md_dark_secondary = Color(0xFFB3CCBF)
val md_dark_background = Color(0xFF101512)
val md_dark_surface = Color(0xFF101512)
val md_dark_onSurface = Color(0xFFE1E3DF)
val md_dark_surfaceVariant = Color(0xFF404943)
val md_dark_error = Color(0xFFFFB4AB)

// Fixed semantic colors that must NOT come from the dynamic palette — the
// amount field and budget progress bars rely on these exact hues everywhere.
// In the dark theme they are lighter shades of the same hues, so they read on the dark background.
val ExpenseRed: Color
    get() = if (darkPalette) Color(0xFFEF7070) else Color(0xFFD32F2F)
val IncomeGreen: Color
    get() = if (darkPalette) Color(0xFF6CC070) else Color(0xFF2E7D32)
val TransferBlue: Color
    get() = if (darkPalette) Color(0xFF64A8F0) else Color(0xFF1565C0)

/** Set by [OutgoTheme]. Snapshot state, so composables and draw blocks reading the colors above update. */
internal var darkPalette by androidx.compose.runtime.mutableStateOf(false)
val BudgetWarningYellow = Color(0xFFF9A825)

/** Dark yellow for warning icons: reads on both the light and the dark background. */
val WarningDarkYellow = Color(0xFFC49000)

/** Unfinished budget-offset transfers: a pale yellow badge with dark amber content. */
val PendingContainer = Color(0xFFFFF3C4)
val OnPendingContainer = Color(0xFF7A5800)
/**
 * Behind a row with a warning (a negative balance, an overspent budget): the normal row color
 * tinted slightly toward amber, so it reads as the same kind of row.
 */
val WarningContainer: Color
    @androidx.compose.runtime.Composable
    get() = androidx.compose.ui.graphics.lerp(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, Color(0xFFFFD54F), 0.3f)

/**
 * Behind cards and list rows (Analysis charts, budgets, savings, categories, accounts): a shade
 * off the page background, in both themes, so they read as cards.
 */
val CardColor: Color
    @androidx.compose.runtime.Composable
    get() = androidx.compose.ui.graphics.lerp(
        androidx.compose.material3.MaterialTheme.colorScheme.background,
        androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
        // Dark needs a bigger step for the card to stand out from the near-black page.
        if (darkPalette) 0.08f else 0.035f,
    )

/** Behind a [CardColor] row with a warning (overspent budget, negative balance): a pale amber tint of it. */
val WarningCardColor: Color
    @androidx.compose.runtime.Composable
    get() = androidx.compose.ui.graphics.lerp(CardColor, Color(0xFFFFD54F), 0.2f)
