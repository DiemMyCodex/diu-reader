package com.diu.reader.model

import androidx.compose.runtime.Immutable

enum class ReaderTheme(val displayName: String, val description: String) {
    OLED_NOCTURNE("OLED Đen", "Nền đen tuyệt đối, tiết kiệm pin"),
    DEEP_AMBER("Hổ Phách", "Ánh sáng ấm lọc tối đa ánh sáng xanh"),
    MIDNIGHT_SEPIA("Giấy Tối", "Tông giấy ấm nhẹ dịu mắt")
}

enum class ReaderFont(val displayName: String) {
    SERIF("Có chân (Sách)"),
    SANS("Không chân")
}

enum class AmbientTrack(val displayName: String, val subtitle: String) {
    OFF("Tắt", "Đọc trong yên lặng"),
    NIGHT_RAIN("Mưa đêm", "Hạt mưa đều trên mái hiên"),
    BROWN_NOISE("Nhiễu nâu", "Âm trầm sâu làm dịu suy nghĩ"),
    PINK_NOISE("Nhiễu hồng", "Mềm mượt như tiếng gió xa"),
    NIGHT_WIND("Gió rừng thông", "Nhịp gió thổi chậm và êm")
}

@Immutable
data class ReaderSettings(
    val theme: ReaderTheme = ReaderTheme.OLED_NOCTURNE,
    val font: ReaderFont = ReaderFont.SERIF,
    val fontSizeSp: Float = 19f,
    val lineHeightMultiplier: Float = 1.72f,
    val horizontalMarginDp: Int = 24,
    val appBrightness: Float = 0.08f,
    val extraDimAlpha: Float = 0.18f,
    val warmFilterAlpha: Float = 0.22f,
    val ambientTrack: AmbientTrack = AmbientTrack.OFF,
    val ambientVolume: Float = 0.45f,
    val fadeOutEnabled: Boolean = true,
    val keepScreenOn: Boolean = true
)

@Immutable
data class SleepTimerState(
    val isActive: Boolean = false,
    val isFading: Boolean = false,
    val isCompleted: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val fadeFactor: Float = 1f
) {
    val hasCurtain: Boolean
        get() = isCompleted
}
