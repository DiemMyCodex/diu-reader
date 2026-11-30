package com.diu.reader.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diu.reader.model.AmbientTrack
import com.diu.reader.model.BookMeta
import com.diu.reader.model.ReaderSettings
import com.diu.reader.model.SleepTimerState
import com.diu.reader.sleep.SleepTimerMath
import com.diu.reader.ui.components.NightControlTab
import com.diu.reader.ui.theme.LocalDiuPalette
import kotlin.math.roundToInt

@Composable
fun LibraryScreen(
    books: List<BookMeta>,
    settings: ReaderSettings,
    timerState: SleepTimerState,
    isSyncing: Boolean,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onOpenBook: (String) -> Unit,
    onSyncBooks: () -> Unit,
    onOpenNightControl: (NightControlTab) -> Unit,
    onDeleteBook: (String) -> Unit
) {
    val palette = LocalDiuPalette.current
    var pendingDeleteBook by remember { mutableStateOf<BookMeta?>(null) }

    val continueBook = remember(books) {
        books.firstOrNull { it.isNew }
            ?: books.firstOrNull { it.lastOpenedAtMillis > 0L }
            ?: books.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dịu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = "Đọc chậm, dịu mắt, tự cập nhật sách mới",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
            IconButton(
                onClick = { onOpenNightControl(NightControlTab.DISPLAY) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Ánh sáng ban đêm",
                    tint = palette.textPrimary
                )
            }
        }

        if (settings.ambientTrack != AmbientTrack.OFF || timerState.isActive) {
            NightStatusStrip(
                ambientTrack = settings.ambientTrack,
                timerState = timerState,
                onAudioClick = { onOpenNightControl(NightControlTab.AUDIO) },
                onTimerClick = { onOpenNightControl(NightControlTab.TIMER) }
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.accentMuted,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clickable { onClearStatusMessage() }
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (continueBook != null) {
                item(key = "continue_card") {
                    ContinueReadingCard(
                        book = continueBook,
                        onClick = { onOpenBook(continueBook.id) }
                    )
                }
            }

            item(key = "quick_actions") {
                QuickActionsSection(
                    isSyncing = isSyncing,
                    onSyncBooks = onSyncBooks,
                    onSoundClick = { onOpenNightControl(NightControlTab.AUDIO) },
                    onTimerClick = { onOpenNightControl(NightControlTab.TIMER) }
                )
            }

            item(key = "library_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tủ sách của bạn",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${books.size} cuốn",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
            }

            if (books.isEmpty()) {
                item(key = "empty_library") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Tủ sách đang trống",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Chạm Cập nhật sách mới để tải toàn bộ sách từ kho Dịu về máy đọc offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(
                    items = books,
                    key = { it.id }
                ) { book ->
                    BookListCard(
                        book = book,
                        onOpen = { onOpenBook(book.id) },
                        onDeleteRequest = { pendingDeleteBook = book }
                    )
                }
            }
        }
    }

    val target = pendingDeleteBook
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteBook = null },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Xóa khỏi máy?") },
            text = { Text("Cuốn \"${target.title}\" sẽ bị xóa khỏi bộ nhớ offline. Bạn vẫn có thể bấm Cập nhật sách mới để tải lại bất cứ lúc nào.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBook(target.id)
                        pendingDeleteBook = null
                    }
                ) {
                    Text("Xóa", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBook = null }) {
                    Text("Giữ lại", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun NightStatusStrip(
    ambientTrack: AmbientTrack,
    timerState: SleepTimerState,
    onAudioClick: () -> Unit,
    onTimerClick: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (ambientTrack != AmbientTrack.OFF) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.accentMuted,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(40.dp)
                    .clickable(onClick = onAudioClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = ambientTrack.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }
        if (timerState.isActive) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(40.dp)
                    .clickable(onClick = onTimerClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = SleepTimerMath.formatRemaining(timerState.remainingSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    book: BookMeta,
    onClick: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (book.isNew) palette.accent.copy(alpha = 0.65f) else palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when {
                        book.isNew -> "CUỐN MỚI TỪ KHO DỊU"
                        book.lastOpenedAtMillis > 0L -> "ĐỌC TIẾP ĐÊM NAY"
                        else -> "GỢI Ý CHO ĐÊM NAY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
            }
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (book.subtitle.isNotBlank()) {
                Text(
                    text = book.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${book.author} · ~${book.estimatedMinutes} phút đọc",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(book.progressFraction * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
            }
            LinearProgressIndicator(
                progress = { book.progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.accent,
                trackColor = palette.border
            )
        }
    }
}

@Composable
private fun QuickActionsSection(
    isSyncing: Boolean,
    onSyncBooks: () -> Unit,
    onSoundClick: () -> Unit,
    onTimerClick: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.accentMuted,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clickable(enabled = !isSyncing, onClick = onSyncBooks)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudSync,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isSyncing) "Đang đồng bộ sách từ kho Dịu..." else "Cập nhật sách mới",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ActionTile(
                label = "Âm thanh ru ngủ",
                icon = Icons.Rounded.GraphicEq,
                onClick = onSoundClick,
                modifier = Modifier.weight(1f)
            )
            ActionTile(
                label = "Hẹn giờ mờ dần",
                icon = Icons.Rounded.Timer,
                onClick = onTimerClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiuPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .height(52.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookListCard(
    book: BookMeta,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val palette = LocalDiuPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (book.isNew) palette.accent.copy(alpha = 0.55f) else palette.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (book.isNew) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Mới",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onAccent
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.surfaceElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = book.displayBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                    }
                    Text(
                        text = "${book.chapterCount} phần · ~${book.estimatedMinutes}p",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${book.author} · ${(book.progressFraction * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDeleteRequest,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Xóa sách",
                    tint = palette.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
