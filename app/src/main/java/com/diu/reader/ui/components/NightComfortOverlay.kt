package com.diu.reader.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.diu.reader.sleep.SleepTimerMath
import com.diu.reader.ui.theme.LocalDiuPalette

private val WarmAmberFilterColor = Color(0xFFFF6D00)

@Composable
fun NightComfortOverlay(
    extraDimProvider: () -> Float,
    warmFilterProvider: () -> Float,
    fadeFactorProvider: () -> Float,
    sleepCompleted: Boolean,
    onContinueReading: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiuPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val warmAlpha = (warmFilterProvider().coerceIn(0f, 0.60f) * 0.45f)
                if (warmAlpha > 0.004f) {
                    drawRect(color = WarmAmberFilterColor.copy(alpha = warmAlpha))
                }
                val dimAlpha = SleepTimerMath.computeSleepDimOverlay(
                    baseExtraDim = extraDimProvider(),
                    fadeFactor = fadeFactorProvider(),
                    isCompleted = sleepCompleted
                )
                if (dimAlpha > 0.004f) {
                    drawRect(color = Color.Black.copy(alpha = dimAlpha))
                }
            }
    )

    AnimatedVisibility(
        visible = sleepCompleted,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = palette.accent.copy(alpha = 0.72f),
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Đã hết giờ đọc rồi",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Âm thanh đã tắt và màn hình sẽ tự khóa để bạn nghỉ ngơi. Chúc ngủ ngon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onAddFiveMinutes,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentMuted,
                        contentColor = palette.textPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Đọc thêm 5 phút")
                }
                OutlinedButton(
                    onClick = onContinueReading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Tắt hẹn giờ và đọc tiếp",
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}
