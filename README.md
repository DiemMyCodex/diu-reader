# Dịu — Bedtime Offline Book Reader (Android)

Ứng dụng đọc sách ban đêm 100% offline viết bằng Kotlin + Jetpack Compose (`arm64-v8a`), thiết kế chuyên biệt cho người khó ngủ:

- **Ánh sáng siêu dịu:** 3 chế độ ban đêm (`OLED Đen #000000`, `Hổ Phách`, `Giấy Tối`), chỉnh độ sáng hệ thống của cửa sổ đọc, lớp phủ **Extra Dim** giảm sáng sâu hơn mức tối thiểu của máy và **Lọc ánh sáng xanh hổ phách**.
- **Tủ sách offline:** Nạp trực tiếp file `.epub`, `.txt`, `.md` hoặc dán chữ trực tiếp, lưu cục bộ kèm 5 tản văn/truyện ngắn ru ngủ tiếng Việt có sẵn.
- **Âm thanh ru ngủ tổng hợp (0 KB asset):** Mưa đêm, Nhiễu nâu (Brown Noise), Nhiễu hồng (Pink Noise) và Gió rừng thông tổng hợp PCM thời gian thực, hỗ trợ chạy nền qua Foreground Service.
- **Hẹn giờ mờ dần:** Tự động hạ dần độ sáng, tối dần lớp phủ và tắt êm âm thanh theo đường cong smoothstep trong 2 phút cuối, sau đó gỡ `FLAG_KEEP_SCREEN_ON` để điện thoại tự tắt màn hình.

## Build (GitHub Actions)

Project được cấu hình build qua [`.github/workflows/ci.yml`](.github/workflows/ci.yml) trên `ubuntu-latest` + JDK 21:

- Unit tests: `./gradlew :app:testArm64DebugUnitTest --console=plain`
- ARM64 Release APK: `./gradlew :app:assembleArm64Release -x lintVitalArm64Release -x lintVitalAnalyzeArm64Release -x lintVitalAnalyzeRelease --console=plain`
