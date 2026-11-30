package com.diu.reader.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.diu.reader.model.AmbientTrack
import com.diu.reader.model.ReaderFont
import com.diu.reader.model.ReaderSettings
import com.diu.reader.model.ReaderTheme
import com.diu.reader.model.SleepTimerState
import com.diu.reader.sleep.SleepTimerMath
import com.diu.reader.ui.theme.LocalDiuPalette
import com.diu.reader.ui.theme.paletteFor
import java.util.Locale
import kotlin.math.roundToInt

enum class NightControlTab(val index: Int, val label: String, val icon: ImageVector) {
    DISPLAY(0, "Ánh sáng", Icons.Rounded.BrightnessLow),
    AUDIO(1, "Âm thanh", Icons.Rounded.GraphicEq),
    TIMER(2, "Hẹn giờ", Icons.Rounded.Timer)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightControlSheet(
    initialTab: NightControlTab,
    settings: ReaderSettings,
    timerState: SleepTimerState,
    onDismiss: () -> Unit,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onStartTimer: (Int) -> Unit,
    onAddTimerMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    val palette = LocalDiuPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTabIndex by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.index) }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NightControlTab.entries.forEach { tab ->
                    val selected = tab.index == selectedTabIndex
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accentMuted else palette.surfaceElevated)
                            .clickable { selectedTabIndex = tab.index },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (selected) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.textPrimary else palette.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTabIndex) {
                    NightControlTab.DISPLAY.index -> DisplayAndLightSection(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )
                    NightControlTab.AUDIO.index -> AmbientSoundSection(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )
                    else -> SleepTimerSection(
                        settings = settings,
                        timerState = timerState,
                        onUpdateSettings = onUpdateSettings,
                        onStartTimer = onStartTimer,
                        onAddTimerMinutes = onAddTimerMinutes,
                        onCancelTimer = onCancelTimer
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayAndLightSection(
    settings: ReaderSettings,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit
) {
    val palette = LocalDiuPalette.current

    Text(
        text = "Chế độ ban đêm",
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ReaderTheme.entries.forEach { theme ->
            val preview = paletteFor(theme)
            val selected = settings.theme == theme
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(66.dp)
                    .clickable { onUpdateSettings { it.copy(theme = theme) } },
                shape = RoundedCornerShape(14.dp),
                color = preview.background,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) palette.accent else palette.border
                )
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(preview.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = preview.textPrimary
                    )
                }
            }
        }
    }

    SliderRow(
        label = "Độ sáng màn hình",
        valueText = if (settings.appBrightness < 0f) {
            "Hệ thống"
        } else {
            "${(settings.appBrightness * 100f).roundToInt()}%"
        },
        value = if (settings.appBrightness < 0f) 0.15f else settings.appBrightness,
        range = 0.01f..0.70f,
        onValueChange = { v -> onUpdateSettings { it.copy(appBrightness = v) } }
    )

    SliderRow(
        label = "Giảm sáng sâu (Extra Dim)",
        valueText = "${(settings.extraDimAlpha * 100f).roundToInt()}%",
        value = settings.extraDimAlpha,
        range = 0f..0.82f,
        onValueChange = { v -> onUpdateSettings { it.copy(extraDimAlpha = v) } }
    )

    SliderRow(
        label = "Lọc ánh sáng xanh (Hổ phách)",
        valueText = "${(settings.warmFilterAlpha * 100f).roundToInt()}%",
        value = settings.warmFilterAlpha,
        range = 0f..0.60f,
        onValueChange = { v -> onUpdateSettings { it.copy(warmFilterAlpha = v) } }
    )

    HorizontalDivider(color = palette.border)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ReaderFont.entries.forEach { font ->
            val selected = settings.font == font
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onUpdateSettings { it.copy(font = font) } },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) palette.accentMuted else palette.surfaceElevated,
                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = font.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) palette.textPrimary else palette.textSecondary
                    )
                }
            }
        }
    }

    SliderRow(
        label = "Cỡ chữ",
        valueText = "${settings.fontSizeSp.roundToInt()} pt",
        value = settings.fontSizeSp,
        range = 15f..28f,
        onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v) } }
    )

    SliderRow(
        label = "Giãn dòng",
        valueText = String.format(Locale.US, "%.2fx", settings.lineHeightMultiplier),
        value = settings.lineHeightMultiplier,
        range = 1.4f..2.1f,
        onValueChange = { v -> onUpdateSettings { it.copy(lineHeightMultiplier = v) } }
    )

    SliderRow(
        label = "Lề trang",
        valueText = "${settings.horizontalMarginDp} dp",
        value = settings.horizontalMarginDp.toFloat(),
        range = 16f..40f,
        onValueChange = { v -> onUpdateSettings { it.copy(horizontalMarginDp = v.roundToInt()) } }
    )

    ToggleRow(
        title = "Giữ màn hình sáng khi đọc",
        subtitle = "Tự động tắt khi hết giờ hẹn ngủ",
        checked = settings.keepScreenOn,
        onCheckedChange = { enabled -> onUpdateSettings { it.copy(keepScreenOn = enabled) } }
    )
}

@Composable
private fun AmbientSoundSection(
    settings: ReaderSettings,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit
) {
    val palette = LocalDiuPalette.current

    Text(
        text = "Âm thanh ru ngủ offline (0 MB tải thêm)",
        style = MaterialTheme.typography.labelMedium,
        color = palette.textSecondary
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AmbientTrack.entries.forEach { track ->
            val selected = settings.ambientTrack == track
            val icon = when (track) {
                AmbientTrack.OFF -> Icons.Rounded.Bedtime
                AmbientTrack.NIGHT_RAIN -> Icons.Rounded.WaterDrop
                AmbientTrack.BROWN_NOISE -> Icons.Rounded.Waves
                AmbientTrack.PINK_NOISE -> Icons.Rounded.GraphicEq
                AmbientTrack.NIGHT_WIND -> Icons.Rounded.Air
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accentMuted else palette.surfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (selected) palette.accent else palette.border,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onUpdateSettings { it.copy(ambientTrack = track) } }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = track.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
                if (selected) {
                    Text(
                        text = "Đang chọn",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                }
            }
        }
    }

    SliderRow(
        label = "Âm lượng dịu",
        valueText = "${(settings.ambientVolume * 100f).roundToInt()}%",
        value = settings.ambientVolume,
        range = 0.05f..1f,
        onValueChange = { v -> onUpdateSettings { it.copy(ambientVolume = v) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerSection(
    settings: ReaderSettings,
    timerState: SleepTimerState,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onStartTimer: (Int) -> Unit,
    onAddTimerMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    val palette = LocalDiuPalette.current
    val presets = listOf(10, 15, 25, 30, 45, 60)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (timerState.isActive) {
                    SleepTimerMath.formatRemaining(timerState.remainingSeconds)
                } else {
                    "Chưa hẹn giờ"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = if (timerState.isActive) palette.accent else palette.textSecondary
            )
            Text(
                text = when {
                    timerState.isFading -> "Đang hạ dần độ sáng và âm lượng để bạn dễ vào giấc..."
                    timerState.isActive -> "Sẽ mờ dần màn hình và tắt âm thanh trong 2 phút cuối"
                    else -> "Chọn thời gian tự tắt màn hình và âm thanh nền"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            if (timerState.isActive) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accentMuted,
                        modifier = Modifier
                            .height(44.dp)
                            .clickable { onAddTimerMinutes(5) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+5 phút",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.accent
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .height(44.dp)
                            .clickable { onCancelTimer() }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hủy hẹn giờ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        presets.forEach { minutes ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onStartTimer(minutes) }
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$minutes phút",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }

    ToggleRow(
        title = "Mờ dần êm ái 2 phút cuối",
        subtitle = "Giảm dần độ sáng và âm thanh thay vì tắt đột ngột",
        checked = settings.fadeOutEnabled,
        onCheckedChange = { enabled -> onUpdateSettings { it.copy(fadeOutEnabled = enabled) } }
    )
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalDiuPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.border
            )
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalDiuPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceElevated
            )
        )
    }
}
