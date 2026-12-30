package io.github.ngth1010v.outgo.ui.guide

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.ngth1010v.outgo.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A guide in the middle of the screen, one page at a time (swipe, or Next). The x, a tap outside,
 * Back and the last page's button all close it. The dialog window dims what is behind it; the
 * caller blurs that (see OutgoRoot).
 */
@Composable
fun GuideDialog(guide: Guide, onDismiss: () -> Unit) {
    val pages = guide.shownPages
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    // A fixed height, so the dialog doesn't resize between pages: the image takes what the text leaves.
    val height = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
    // The dialog's own window would go back to the system's font scale; keep OutgoTheme's capped one.
    val density = LocalDensity.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides density) {
            // Fills the window and handles outside taps itself: the platform also counts 16dp around a
            // smaller dialog as inside, which is nearly all of the side margins.
            Box(
                Modifier.fillMaxSize().pointerInput(onDismiss) { detectTapGestures { onDismiss() } },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(0.9f).height(height)
                        // Keeps a tap on the popup itself from reaching the box behind it.
                        .pointerInput(Unit) { detectTapGestures { } },
                ) {
                    Column(Modifier.padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 8.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(guideText(guide.title)),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    painterResource(R.drawable.ph_x),
                                    contentDescription = stringResource(R.string.common_close),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        HorizontalPager(pagerState, modifier = Modifier.weight(1f)) { index ->
                            GuidePageContent(pages[index], maxTextHeight = height * 0.35f)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val page = pagerState.currentPage
                            val last = page == pages.lastIndex
                            if (pages.size > 1) {
                                Text("${page + 1}/${pages.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.weight(1f))
                            if (page > 0) {
                                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(page - 1) } }) {
                                    Text(stringResource(R.string.common_back))
                                }
                            }
                            Button(onClick = { if (last) onDismiss() else scope.launch { pagerState.animateScrollToPage(page + 1) } }) {
                                Text(stringResource(if (last) R.string.guide_done else R.string.guide_next))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidePageContent(page: GuidePage, maxTextHeight: Dp) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).padding(top = 4.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(16.dp)
            GuideImage(
                page.image,
                Modifier
                    .aspectRatio(GUIDE_IMAGE_RATIO, matchHeightConstraintsFirst = true)
                    .clip(shape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
            )
        }
        Text(
            stringResource(page.text),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .heightIn(max = maxTextHeight)
                .verticalScroll(rememberScrollState()),
        )
    }
}

/**
 * Draws a still or animated (GIF, WebP) image, decoded off the main thread. The platform's decoder
 * plays both, so no image library is needed. The text under it says what it shows, so it has no
 * description of its own.
 */
@Composable
private fun GuideImage(@DrawableRes image: Int, modifier: Modifier) {
    val resources = LocalContext.current.resources
    val drawable by produceState<Drawable?>(null, image, resources) {
        value = withContext(Dispatchers.IO) {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, image))
        }
    }
    AndroidView(
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { view ->
            view.setImageDrawable(drawable)
            (drawable as? AnimatedImageDrawable)?.start()
        },
        onRelease = { view -> (view.drawable as? AnimatedImageDrawable)?.stop() },
        modifier = modifier,
    )
}
