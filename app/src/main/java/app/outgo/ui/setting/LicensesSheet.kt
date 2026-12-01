package app.outgo.ui.setting

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.outgo.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An icon set the app ships, with its license text copied word for word from the set's npm package. */
private enum class IconLicense(val title: String, val url: String, @StringRes val usage: Int, @RawRes val text: Int) {
    PHOSPHOR("Phosphor Icons", "phosphoricons.com", R.string.license_phosphor_usage, R.raw.license_phosphor),
    TABLER("Tabler Icons", "tabler.io/icons", R.string.license_tabler_usage, R.raw.license_tabler),
}

/** The icon sets' full license texts, which MIT requires in every copy of the app. They stay in English. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicensesSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val texts by produceState(emptyMap<IconLicense, String>(), context) {
        value = withContext(Dispatchers.IO) {
            IconLicense.entries.associateWith { license ->
                unwrap(context.resources.openRawResource(license.text).bufferedReader().use { it.readText() })
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            Text(stringResource(R.string.setting_licenses), style = MaterialTheme.typography.titleLarge)
            IconLicense.entries.forEach { license ->
                Spacer(Modifier.height(20.dp))
                Text(license.title, style = MaterialTheme.typography.titleMedium)
                Text(license.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(license.usage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
                Text(texts[license].orEmpty(), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Joins each paragraph's lines, which the files break at 80 columns: too wide for a phone. */
private fun unwrap(text: String): String =
    text.replace("\r\n", "\n").trim().split("\n\n").joinToString("\n\n") { it.replace('\n', ' ') }
