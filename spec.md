# Spec: Diu — Bedtime Offline Book Reader (Android Native)

## 1. Goal & Non-Goals
- **Goal:** Ship a zero-glare, offline-first Android bedtime reader (`com.diu.reader`, Kotlin + Jetpack Compose, ARM64 APK via GitHub Actions) that lets insomniac readers import `EPUB`/`TXT`/`MD` or paste text, read bundled Vietnamese bedtime stories in ultra-dim OLED/amber themes, play synthesized offline sleep sounds (rain, brown/pink noise, night wind), and fall asleep to a gradual brightness + audio fade-out timer.
- **Non-Goals:** No sleep-cycle 90-minute calculator or wake-up alarm (explicitly declined by user), no cloud sync/login/analytics, no online book store, no TTS voice engine, no PDF OCR, no local Gradle build on Termux ARM64.

## 2. File Impact Map
| File | Action | Single Responsibility |
|---|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` | create | Gradle 9.3.1 + AGP 9.0.0 + Kotlin 2.3.10 + Compose 1.10.2 build config |
| `app/build.gradle.kts`, `app/proguard-rules.pro`, `compose_compiler_config.conf` | create | App module (`minSdk 29`, `targetSdk 35`, `compileSdk 37`), ARM64 flavor, R8 keep rules |
| `.github/workflows/ci.yml` | create | Cached GitHub Actions unit tests + signed/debug ARM64 APK artifacts |
| `app/src/main/AndroidManifest.xml`, `app/src/main/res/**` | create | Pure-black launch theme, adaptive vector icon, `SleepAudioService` declaration |
| `app/src/main/java/com/diu/reader/model/BookModels.kt` | create | `@Immutable` `BookMeta`, `BookChapter`, `BookContent`, `BookSourceType` |
| `app/src/main/java/com/diu/reader/model/ReaderSettings.kt` | create | `@Immutable` `ReaderTheme`, `ReaderFont`, `AmbientTrack`, `ReaderSettings`, `SleepTimerState` |
| `app/src/main/java/com/diu/reader/data/BuiltInStories.kt` | create | 5 original long-form Vietnamese bedtime essays/short stories |
| `app/src/main/java/com/diu/reader/data/BookImporter.kt` | create | Pure-JVM `EPUB` (ZIP + OPF + Jsoup), `TXT`, `MD`, and pasted-text parser |
| `app/src/main/java/com/diu/reader/data/LibraryStore.kt` | create | Atomic JSON index + per-book storage in `filesDir/library`, one-time story seeding |
| `app/src/main/java/com/diu/reader/data/SettingsRepository.kt` | create | DataStore Preferences persistence for themes, dimmer, warmth, audio, timer |
| `app/src/main/java/com/diu/reader/audio/AmbientSynthesizer.kt` | create | Pure-Kotlin 22.05kHz PCM16 synthesizer for Rain, Brown, Pink, and Wind audio |
| `app/src/main/java/com/diu/reader/audio/AmbientAudioEngine.kt` | create | `AudioTrack` loop on `Dispatchers.Default`, `AudioFocus`, smooth gain ramp |
| `app/src/main/java/com/diu/reader/audio/SleepAudioService.kt` | create | `mediaPlayback` foreground service keeping ambient sound alive until sleep timer ends |
| `app/src/main/java/com/diu/reader/sleep/SleepTimerMath.kt` | create | Pure-Kotlin smoothstep fade-out curve, effective brightness, and `MM:SS` formatter |
| `app/src/main/java/com/diu/reader/sleep/SleepTimerController.kt` | create | `elapsedRealtime` countdown state machine driving fade-out + audio stop |
| `app/src/main/java/com/diu/reader/ui/theme/DiuTheme.kt` | create | 3 nocturnal color palettes (`OLED_NOCTURNE`, `DEEP_AMBER`, `MIDNIGHT_SEPIA`) |
| `app/src/main/java/com/diu/reader/ui/components/NightComfortOverlay.kt` | create | Non-blocking `drawBehind` Extra-Dim + Warm-Amber + Sleep-Curtain overlay |
| `app/src/main/java/com/diu/reader/ui/components/NightControlSheet.kt` | create | 3-tab bottom sheet: Light/Typography, Ambient Sound, Sleep Timer |
| `app/src/main/java/com/diu/reader/ui/components/PasteBookSheet.kt` | create | Bottom sheet to paste custom text/stories into offline library |
| `app/src/main/java/com/diu/reader/ui/library/LibraryScreen.kt` | create | Bedtime library with Continue Reading card, SAF file import, delete confirm |
| `app/src/main/java/com/diu/reader/ui/reader/ReaderScreen.kt` | create | Immersive 120fps reader, brightness control, chapter sheet, tap-to-toggle chrome |
| `app/src/main/java/com/diu/reader/MainViewModel.kt`, `DiuApp.kt`, `MainActivity.kt` | create | App container, unidirectional state holder, edge-to-edge OLED entry |
| `app/src/test/java/com/diu/reader/**Test.kt` | create | JUnit 4 tests for EPUB/TXT/MD import, PCM synthesis, timer curve, and store |

## 3. Data Contracts & State
- `BookMeta`: `{ id: String, title: String, author: String, sourceType: BookSourceType, chapterCount: Int, wordCount: Int, currentChapterIndex: Int, currentParagraphIndex: Int, progressFraction: Float, addedAtMillis: Long, lastOpenedAtMillis: Long }`
- `BookContent`: `{ bookId: String, chapters: List<BookChapter> }` where `BookChapter = { index: Int, title: String, paragraphs: List<String> }`
- `ReaderSettings`: `{ theme: ReaderTheme, font: ReaderFont, fontSizeSp: Float (15..28), lineHeightMultiplier: Float (1.4..2.1), horizontalMarginDp: Int (16..40), appBrightness: Float (-1f or 0.01f..0.70f), extraDimAlpha: Float (0f..0.85f), warmFilterAlpha: Float (0f..0.60f), ambientTrack: AmbientTrack, ambientVolume: Float (0f..1f), fadeOutEnabled: Boolean, keepScreenOn: Boolean }`
- `SleepTimerState`: `Inactive -> Running(remainingSeconds, totalSeconds, fadeFactor = 1f) -> Fading(remainingSeconds, totalSeconds, fadeFactor in 0f..1f) -> Completed(curtainVisible = true)`
- Navigation state: `Library <-> Reader(bookId)` with back-press saving current chapter + paragraph index before returning.

## 4. Edge Cases & Constraints
- **EPUB safety:** Reject Zip Slip (`..` outside archive root), cap uncompressed read at 25 MB, strip `<script>`/`<style>`, fallback to sorted `.xhtml`/`.html` entries if `container.xml`/OPF is malformed, return typed `ImportResult.Error` instead of crashing.
- **Large TXT/MD files:** Split single-chapter texts >6,000 chars on paragraph boundaries into navigable sections so `LazyColumn` stays smooth at 120fps.
- **Audio & Android 14/15 FGS safety:** Wrap `startForegroundService` with `try/catch`; if system blocks FGS or notification permission is denied, fall back to in-process `AudioTrack` playback without crashing. Handle `AudioFocus` loss cleanly.
- **Brightness & Screen Lock:** Always restore `WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE` (`-1f`) when leaving `ReaderScreen`; clear `FLAG_KEEP_SCREEN_ON` immediately when Sleep Timer reaches `00:00` so the phone locks naturally.
- **UI Invariants:** Zero white flash on cold start (`#000000` splash/window), `>=48dp` touch targets, `0` emojis across UI/code, `LazyColumn` keyed items, deferred `graphicsLayer`/`drawBehind` overlay reads.

## 5. Verification Gate
- Local static checks (ARM64 proot, no local JDK):
  - `wc -l /root/workspaces/apps/diu-reader/spec.md` (`<= 150`)
  - `grep -nE "java-version|setup-gradle|upload-artifact|gradlew" /root/workspaces/apps/diu-reader/.github/workflows/ci.yml`
  - Node static audit verifying XML well-formedness, YAML CI keys, zero emojis, balanced Kotlin delimiters, `R.*` refs, and internal imports.
- Remote CI gates (`.github/workflows/ci.yml` on GitHub Actions `ubuntu-latest`, JDK 21):
  - `./gradlew :app:testArm64DebugUnitTest --console=plain` (passes `BookImporterTest`, `SleepTimerMathTest`, `AmbientSynthesizerTest`, `LibraryStoreTest`)
  - `./gradlew :app:assembleArm64Release -x lintVitalArm64Release -x lintVitalAnalyzeArm64Release -x lintVitalAnalyzeRelease --console=plain` (outputs ARM64 APK artifact)
