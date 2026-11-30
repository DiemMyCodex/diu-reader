package com.diu.reader.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diu.reader.data.LibraryStore
import com.diu.reader.model.AmbientTrack
import com.diu.reader.model.BookChapter
import com.diu.reader.model.BookContent
import com.diu.reader.model.BookMeta
import com.diu.reader.model.ReaderFont
import com.diu.reader.model.ReaderSettings
import com.diu.reader.model.SleepTimerState
import com.diu.reader.sleep.SleepTimerMath
import com.diu.reader.ui.components.NightControlTab
import com.diu.reader.ui.theme.LocalDiuPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    meta: BookMeta,
    content: BookContent,
    settings: ReaderSettings,
    timerState: SleepTimerState,
    chromeVisible: Boolean,
    onChromeVisibleChange: (Boolean) -> Unit,
    onBack: (chapterIndex: Int, paragraphIndex: Int, chapterParagraphCount: Int) -> Unit,
    onProgressChanged: (chapterIndex: Int, paragraphIndex: Int, chapterParagraphCount: Int) -> Unit,
    onOpenNightControl: (NightControlTab) -> Unit
) {
    val palette = LocalDiuPalette.current
    val chapters = content.chapters
    if (chapters.isEmpty()) {
        BackHandler { onBack(0, 0, 1) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Sách không có nội dung để hiển thị.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary
            )
        }
        return
    }

    var currentChapterIndex by rememberSaveable(meta.id) {
        mutableIntStateOf(meta.currentChapterIndex.coerceIn(0, chapters.lastIndex))
    }
    var chaptersSheetOpen by remember { mutableStateOf(false) }

    val chapter = chapters[currentChapterIndex.coerceIn(0, chapters.lastIndex)]
    val listState = rememberLazyListState()

    LaunchedEffect(meta.id, currentChapterIndex) {
        val targetParagraph = if (currentChapterIndex == meta.currentChapterIndex) {
            meta.currentParagraphIndex.coerceIn(0, (chapter.paragraphs.size - 1).coerceAtLeast(0))
        } else {
            0
        }
        val targetItem = if (targetParagraph == 0) 0 else targetParagraph + 1
        listState.scrollToItem(targetItem)
    }

    LaunchedEffect(meta.id, currentChapterIndex, chapter.paragraphs.size) {
        snapshotFlow { (listState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
            .distinctUntilChanged()
            .collectLatest { paragraphIdx ->
                delay(500L)
                onProgressChanged(currentChapterIndex, paragraphIdx, chapter.paragraphs.size)
            }
    }

    BackHandler {
        val paragraphIdx = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
        onBack(currentChapterIndex, paragraphIdx, chapter.paragraphs.size)
    }

    val fontFamily = when (settings.font) {
        ReaderFont.SERIF -> FontFamily.Serif
        ReaderFont.SANS -> FontFamily.SansSerif
    }
    val bodySizeSp = settings.fontSizeSp.sp
    val bodyLineHeightSp = (settings.fontSizeSp * settings.lineHeightMultiplier).sp
    val horizontalPad = settings.horizontalMarginDp.dp

    val visibleParagraph = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
    val liveProgress = LibraryStore.computeProgressFraction(
        chapterIndex = currentChapterIndex,
        chapterCount = chapters.size,
        paragraphIndex = visibleParagraph,
        chapterParagraphCount = chapter.paragraphs.size
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onChromeVisibleChange(!chromeVisible) }
                ),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 76.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "chapter_header_${chapter.index}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meta.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chapter.title,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (settings.fontSizeSp + 4f).sp,
                        lineHeight = ((settings.fontSizeSp + 4f) * 1.35f).sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = palette.border.copy(alpha = 0.65f))
                }
            }

            itemsIndexed(
                items = chapter.paragraphs,
                key = { idx, _ -> "p_${chapter.index}_$idx" }
            ) { _, paragraph ->
                Text(
                    text = paragraph,
                    fontFamily = fontFamily,
                    fontSize = bodySizeSp,
                    lineHeight = bodyLineHeightSp,
                    color = palette.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "chapter_footer_${chapter.index}") {
                ChapterEndControls(
                    chapterIndex = currentChapterIndex,
                    chapterCount = chapters.size,
                    onPrevious = {
                        if (currentChapterIndex > 0) {
                            currentChapterIndex -= 1
                            onProgressChanged(currentChapterIndex, 0, chapters[currentChapterIndex].paragraphs.size)
                        }
                    },
                    onNext = {
                        if (currentChapterIndex < chapters.lastIndex) {
                            currentChapterIndex += 1
                            onProgressChanged(currentChapterIndex, 0, chapters[currentChapterIndex].paragraphs.size)
                        }
                    }
                )
            }
        }

        if (!chromeVisible) {
            SubtleNightFooter(
                chapterTitle = chapter.title,
                progressPercent = (liveProgress * 100f).roundToInt(),
                ambientTrack = settings.ambientTrack,
                timerState = timerState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val pIdx = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                            onBack(currentChapterIndex, pIdx, chapter.paragraphs.size)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại tủ sách",
                            tint = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meta.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${chapter.title} · ${(liveProgress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { chaptersSheetOpen = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Mục lục",
                            tint = palette.textPrimary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReaderToolbarAction(
                        icon = Icons.Rounded.Tune,
                        label = "Ánh sáng",
                        highlighted = false,
                        onClick = { onOpenNightControl(NightControlTab.DISPLAY) }
                    )
                    ReaderToolbarAction(
                        icon = Icons.Rounded.GraphicEq,
                        label = if (settings.ambientTrack == AmbientTrack.OFF) {
                            "Âm thanh"
                        } else {
                            settings.ambientTrack.displayName
                        },
                        highlighted = settings.ambientTrack != AmbientTrack.OFF,
                        onClick = { onOpenNightControl(NightControlTab.AUDIO) }
                    )
                    ReaderToolbarAction(
                        icon = Icons.Rounded.Timer,
                        label = if (timerState.isActive) {
                            SleepTimerMath.formatRemaining(timerState.remainingSeconds)
                        } else {
                            "Hẹn giờ"
                        },
                        highlighted = timerState.isActive,
                        onClick = { onOpenNightControl(NightControlTab.TIMER) }
                    )
                    ReaderToolbarAction(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        label = "${currentChapterIndex + 1}/${chapters.size}",
                        highlighted = false,
                        onClick = { chaptersSheetOpen = true }
                    )
                }
            }
        }
    }

    if (chaptersSheetOpen) {
        ChaptersSheet(
            chapters = chapters,
            currentChapterIndex = currentChapterIndex,
            onSelect = { idx ->
                currentChapterIndex = idx
                chaptersSheetOpen = false
                onProgressChanged(idx, 0, chapters[idx].paragraphs.size)
            },
            onDismiss = { chaptersSheetOpen = false }
        )
    }
}

@Composable
private fun SubtleNightFooter(
    chapterTitle: String,
    progressPercent: Int,
    ambientTrack: AmbientTrack,
    timerState: SleepTimerState,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiuPalette.current
    val statusParts = buildList {
        if (ambientTrack != AmbientTrack.OFF) add(ambientTrack.displayName)
        if (timerState.isActive) add(SleepTimerMath.formatRemaining(timerState.remainingSeconds))
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = chapterTitle,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = if (statusParts.isNotEmpty()) {
                "${statusParts.joinToString(" · ")} · $progressPercent%"
            } else {
                "$progressPercent%"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (timerState.isActive) {
                palette.accent.copy(alpha = 0.78f)
            } else {
                palette.textMuted.copy(alpha = 0.72f)
            }
        )
    }
}

@Composable
private fun ChapterEndControls(
    chapterIndex: Int,
    chapterCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(color = palette.border.copy(alpha = 0.65f))
        if (chapterIndex >= chapterCount - 1) {
            Text(
                text = "Hết chương cuối rồi. Chúc bạn một giấc ngủ thật êm.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chapterIndex > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable(onClick = onPrevious)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                        Text(
                            text = "Phần trước",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
            if (chapterIndex < chapterCount - 1) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentMuted,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable(onClick = onNext)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phần tiếp theo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accent
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderToolbarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) palette.accent else palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlighted) palette.accent else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ChaptersSheet(
    chapters: List<BookChapter>,
    currentChapterIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDiuPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        scrimColor = palette.background.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Mục lục (${chapters.size} phần)",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = chapters,
                    key = { idx, _ -> "toc_$idx" }
                ) { idx, item ->
                    val active = idx == currentChapterIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.accentMuted else palette.surfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (active) palette.accent else palette.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(idx) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) palette.accent else palette.textMuted,
                                modifier = Modifier.width(28.dp)
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) palette.textPrimary else palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
