package io.github.ngth1010v.outgo.ui.mode

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.ngth1010v.outgo.R

/**
 * Simple or expert mode, one card each; a tap picks it. [current] is marked, or null on a new
 * install's first open: then only a pick closes it, and Back ([onDismiss]) leaves the app.
 * [onCompare] opens the guide about the difference, over this dialog.
 */
@Composable
fun ModeDialog(current: Boolean?, onPick: (simple: Boolean) -> Unit, onCompare: () -> Unit, onDismiss: () -> Unit) {
    // The dialog's own window would go back to the system's font scale; keep OutgoTheme's capped one.
    val density = LocalDensity.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = current != null, usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalDensity provides density) {
            Surface(shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.padding(16.dp).widthIn(max = 420.dp).fillMaxWidth()) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(if (current == null) R.string.mode_first_title else R.string.setting_mode),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    // Equal weights in the intrinsic height: both cards are as tall as the taller one needs.
                    Column(Modifier.height(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModeCard(R.drawable.ph_basket, R.string.mode_simple, R.string.mode_simple_who, R.string.mode_simple_points, current == true, Modifier.weight(1f)) { onPick(true) }
                        ModeCard(R.drawable.ph_wallet, R.string.mode_expert, R.string.mode_expert_who, R.string.mode_expert_points, current == false, Modifier.weight(1f)) { onPick(false) }
                    }
                    TextButton(onClick = onCompare, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.mode_compare))
                    }
                    Text(
                        stringResource(if (current == null) R.string.mode_first_note else R.string.mode_switch_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The icon and name, then who the mode is for ([who]) and what it has ([points], one per line). */
@Composable
private fun ModeCard(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes who: Int,
    @StringRes points: Int,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = modifier.fillMaxWidth().semantics { role = Role.RadioButton },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(stringResource(who), style = MaterialTheme.typography.bodyMedium)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                stringResource(points).lines().forEach { point ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Text(point, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
