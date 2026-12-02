package io.github.ngth1010v.outgo.ui.setting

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
import io.github.ngth1010v.outgo.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Third-party work the app ships. Each license text is copied word for word from a package it came in. */
private enum class License(val title: String, val url: String, @StringRes val usage: Int, @RawRes val text: Int) {
    PHOSPHOR("Phosphor Icons", "phosphoricons.com", R.string.license_phosphor_usage, R.raw.license_phosphor),
    TABLER("Tabler Icons", "tabler.io/icons", R.string.license_tabler_usage, R.raw.license_tabler),
    LIBRARIES("AndroidX, Kotlin, Guava", "apache.org/licenses/LICENSE-2.0", R.string.license_libraries_usage, R.raw.license_apache),
}

/** The full license texts, which MIT and Apache 2.0 require with every copy of the app. They stay in English. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicensesSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val texts by produceState(emptyMap<License, String>(), context) {
        value = withContext(Dispatchers.IO) {
            License.entries.associateWith { license ->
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
            License.entries.forEach { license ->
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

/** Joins each paragraph's lines, which the files indent and break at 80 columns: too wide for a phone. */
private fun unwrap(text: String): String =
    text.replace("\r\n", "\n").trim().split("\n\n").joinToString("\n\n") { it.lines().joinToString(" ", transform = String::trim) }
