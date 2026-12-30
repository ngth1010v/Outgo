package io.github.ngth1010v.outgo.ui.guide

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.ui.component.EditorTitle
import io.github.ngth1010v.outgo.ui.setting.SectionLabel
import io.github.ngth1010v.outgo.ui.setting.SettingRow

/** Settings' "How to use the app": the welcome tour, then one question per row; a tap opens its guide. */
@Composable
fun GuideScreen(onBack: () -> Unit, onOpen: (Guide) -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            EditorTitle(stringResource(R.string.guide_screen_title), onBack)
            Spacer(Modifier.height(16.dp))
            SettingRow(title = stringResource(R.string.guide_tour_row), subtitle = null, onClick = { onOpen(Guide.TOUR) })
            Guide.entries.filter { it.section != null && it.shownPages.isNotEmpty() }.groupBy { it.section!! }.forEach { (section, guides) ->
                HorizontalDivider(Modifier.padding(vertical = 16.dp))
                SectionLabel(stringResource(guideText(section)))
                guides.forEach { guide ->
                    SettingRow(title = stringResource(guideText(guide.title)), subtitle = null, onClick = { onOpen(guide) })
                }
            }
        }
    }
}
