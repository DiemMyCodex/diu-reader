# Dịu — Bedtime Book Reader (Android + Vercel 24/7 Sync)

Ứng dụng đọc sách ban đêm viết bằng Kotlin + Jetpack Compose (`arm64-v8a`), kết nối đồng bộ 24/7 với kho sách trên Vercel và lưu offline hoàn toàn trên máy để đọc khi tắt Wi-Fi:

- **Đồng bộ sách mới 24/7 (0 cài đè APK):** Mở app tự kiểm tra và tải sách mới từ kho Dịu trên Vercel (kèm nút **Cập nhật sách mới** 1 chạm), tự gắn nhãn **Mới** và giữ nguyên tiến độ đọc khi cập nhật nội dung.
- **Ánh sáng siêu dịu:** 3 chế độ ban đêm (`OLED Đen #000000`, `Hổ Phách`, `Giấy Tối`), chỉnh độ sáng cửa sổ thật, lớp phủ **Extra Dim** và **Lọc ánh sáng xanh hổ phách**.
- **Âm thanh ru ngủ tổng hợp offline (0 KB asset):** Mưa đêm, Nhiễu nâu, Nhiễu hồng và Gió rừng thông tổng hợp PCM thời gian thực kèm Foreground Service.
- **Hẹn giờ mờ dần:** Tự hạ dần độ sáng, tối lớp phủ và tắt êm âm thanh trong 2 phút cuối rồi nhả `FLAG_KEEP_SCREEN_ON`.

## Build (GitHub Actions)

- Unit tests: `./gradlew :app:testArm64DebugUnitTest --console=plain`
- ARM64 Release APK: `./gradlew :app:assembleArm64Release -x lintVitalArm64Release -x lintVitalAnalyzeArm64Release --console=plain`
