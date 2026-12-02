package io.github.ngth1010v.outgo.ui.component

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.icon.IconStore
import io.github.ngth1010v.outgo.data.icon.TablerIcons
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import kotlinx.coroutines.launch

private const val COLUMNS = 6
private val IconSize = 44.dp

/** A titled block of the gallery: [headerIndex] is its header's position in the grid. */
private class Section(@StringRes val title: Int, val headerIndex: Int)

/**
 * Icon gallery for categories and accounts: imported icons, then the bundled PNGs and the Tabler
 * icons mixed into the groups of [TablerIcons.GROUPS], each under a header that a row of chips
 * jumps to. [selectedIconId], if any, is ringed and scrolled to when the gallery opens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerSheet(
    selectedIconId: Long?,
    onIconSelected: (iconId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Remembered: a fresh Flow per recomposition would restart the query every time.
    // Null until read, as the imported icons shift every position below them.
    val loadedUserIconIds by remember { container.database.iconDao().observeUserIconIds() }.collectAsStateWithLifecycle(initialValue = null)
    val userIconIds = loadedUserIconIds.orEmpty()
    var importError by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val iconId = runCatching {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: error("decode failed")
                val png = IconStore.normalizeToPng(bitmap)
                container.iconStore.ensureUserIcon(png)
            }.getOrNull()
            if (iconId != null) onIconSelected(iconId) else importError = true
        }
    }
    // Drawn while the sheet slides up, so a jump to a later section finds its icons ready
    // instead of blank circles filling in one by one.
    LaunchedEffect(Unit) { container.iconStore.preloadAssets(TablerIcons.GROUPS.flatMap { it.keys }) }
    val pickAsset: (String) -> Unit = { assetKey -> scope.launch { onIconSelected(container.iconStore.ensureBuiltin(assetKey)) } }

    // Section header positions after the imported icons' block, so a chip can scroll to its
    // section and the chip row can follow the scroll. Mirrors the item order in the grid below.
    val sections = remember {
        buildList {
            var index = 0
            TablerIcons.GROUPS.forEach { group ->
                add(Section(group.title, index))
                index += 1 + group.keys.size
            }
        }
    }
    // The imported icons' header and cells come first.
    val offset = if (userIconIds.isEmpty()) 0 else 1 + userIconIds.size
    val gridState = rememberLazyGridState()
    // The section last jumped to. The last ones can't scroll up to the top, so at the grid's end
    // this one counts as current when it is further down than the topmost one.
    var jumped by remember { mutableIntStateOf(0) }
    val current by remember(sections, offset) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            val top = sections.indexOfLast { offset + it.headerIndex <= first }.coerceAtLeast(0)
            if (gridState.canScrollForward) top else maxOf(top, jumped)
        }
    }

    // The selected icon's key when it is a builtin one, which the gallery lists by key, not by id.
    var selectedKey by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState()
    val chipState = rememberLazyListState()
    LaunchedEffect(loadedUserIconIds != null) {
        if (loadedUserIconIds == null || selectedIconId == null) return@LaunchedEffect
        // Each scroll stops a row early, or at the section's header, so the icon has some context above it.
        val userIndex = userIconIds.indexOf(selectedIconId)
        if (userIndex >= 0) {
            gridState.scrollToItem((1 + userIndex - COLUMNS).coerceAtLeast(0))
            return@LaunchedEffect
        }
        val key = container.database.iconDao().findById(selectedIconId)?.assetKey ?: return@LaunchedEffect
        selectedKey = key
        val group = TablerIcons.GROUPS.indexOfFirst { key in it.keys }
        if (group < 0) return@LaunchedEffect
        val index = 1 + TablerIcons.GROUPS[group].keys.indexOf(key)
        gridState.scrollToItem(offset + sections[group].headerIndex + (index - COLUMNS).coerceAtLeast(0))
        jumped = group
        chipState.scrollToItem(group)
        // At the grid's end the icon may be in the half the partly open sheet hides.
        if (!gridState.canScrollForward) sheetState.expand()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.icon_picker_title), style = MaterialTheme.typography.titleMedium)
            TextButton(
                onClick = {
                    importLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(painterResource(R.drawable.ph_image), contentDescription = null)
                Text("  " + stringResource(R.string.icon_picker_import))
            }
            if (importError) {
                Text(
                    stringResource(R.string.icon_picker_import_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (sections.isNotEmpty()) {
                LazyRow(
                    state = chipState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    itemsIndexed(sections) { i, section ->
                        FilterChip(
                            selected = i == current,
                            onClick = {
                                jumped = i
                                scope.launch {
                                    gridState.animateScrollToItem(offset + section.headerIndex)
                                }
                            },
                            label = { Text(stringResource(section.title)) },
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                state = gridState,
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (userIconIds.isNotEmpty()) {
                    header(R.string.setting_section_icons)
                    items(userIconIds, key = { "user_$it" }) { id ->
                        IconCell(selected = id == selectedIconId, onClick = { onIconSelected(id) }) { IconView(iconId = id, size = IconSize) }
                    }
                }
                TablerIcons.GROUPS.forEach { group ->
                    header(group.title)
                    assetItems(group.keys, selectedKey, pickAsset)
                }
            }
        }
    }
}

private fun LazyGridScope.header(@StringRes title: Int) {
    item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
    }
}

private fun LazyGridScope.assetItems(keys: List<String>, selectedKey: String?, onClick: (String) -> Unit) {
    items(keys, key = { it }, contentType = { "asset" }) { key ->
        IconCell(selected = key == selectedKey, onClick = { onClick(key) }) { BuiltinIconImage(assetKey = key, size = IconSize) }
    }
}

@Composable
private fun IconCell(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .selectable(selected = selected, onClick = onClick)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
        ) { content() }
    }
}
