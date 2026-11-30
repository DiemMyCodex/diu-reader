# Spec: Diu — Bedtime Book Reader with Vercel 24/7 Book Sync (Android)

## 1. Goal & Non-Goals
- **Goal:** Ship a zero-glare, offline-first Android bedtime reader (`com.diu.reader` v1.1.0, Kotlin + Jetpack Compose, ARM64 APK via GitHub Actions) that auto-syncs new books 24/7 from the companion Vercel book hub (`diu-books`), caches them offline for airplane/night reading, offers OLED/amber ultra-dim display themes, offline synthesized sleep audio (rain, brown/pink noise, night wind), and a gradual brightness + audio fade-out sleep timer.
- **Non-Goals:** No local EPUB/TXT import or Paste Text buttons (explicitly removed by user in favor of 24/7 Vercel sync), no 90-minute sleep-cycle alarm, no user accounts or analytics, no local Gradle builds on ARM64 proot.

## 2. File Impact Map
| File | Action | Single Responsibility |
|---|---|---|
| `app/src/main/AndroidManifest.xml` | modify | Add `INTERNET` + `ACCESS_NETWORK_STATE`, pure-black launch theme, `SleepAudioService` |
| `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro` | modify | Remove unused `jsoup`, bump `versionCode = 2` (`1.1.0`), keep serialization rules |
| `app/src/main/java/com/diu/reader/model/BookModels.kt` | modify | Add `BookSourceType.CLOUD`, `badge`, `remoteUpdatedAtMillis`, `isNew`, `deletedBookIds` |
| `app/src/main/java/com/diu/reader/data/RemoteCatalogClient.kt` | create | HTTPS JSON client for Vercel `/api/catalog.json` and `/api/books/<id>.json` |
| `app/src/main/java/com/diu/reader/data/LibraryStore.kt` | modify | Atomic JSON store + `upsertSyncedBook` preserving reading progress + deletion tombstones |
| `app/src/main/java/com/diu/reader/MainViewModel.kt` | modify | Auto-sync on launch, manual `syncCatalogFromCloud`, remove local import handlers |
| `app/src/main/java/com/diu/reader/ui/library/LibraryScreen.kt` | modify | Remove EPUB/TXT and Paste buttons; add "Cập nhật sách mới" button + `Mới` badges |
| `app/src/main/java/com/diu/reader/MainActivity.kt` | modify | Remove SAF file picker & paste sheet; wire sync trigger into `LibraryScreen` |
| `app/src/main/java/com/diu/reader/data/BookImporter.kt`, `ui/components/PasteBookSheet.kt` | delete | Obsolete local import & paste code removed |
| `app/src/test/java/com/diu/reader/data/RemoteCatalogClientTest.kt`, `LibraryStoreTest.kt` | create/modify | Unit tests for Vercel JSON catalog parsing and progress-preserving upsert |

## 3. Data Contracts & State
- Remote `GET /api/catalog.json`: `{ version: Int, updatedAt: String, books: List<RemoteBookEntry> }`
- `RemoteBookEntry`: `{ id, title, author, subtitle, badge, contentUrl, chapterCount, wordCount, updatedAtMillis }`
- Remote `GET /api/books/<id>.json`: `{ bookId: String, chapters: List<{ index, title, paragraphs }> }`
- Sync state: `Idle -> Syncing -> Updated(added, updated) | Offline(graceful fallback to cached books)`

## 4. Edge Cases & Constraints
- **Offline bedtime reading:** Sync failure never wipes cached books or blocks reading; 5 built-in stories remain bundled as offline fallback with matching IDs so cloud sync deduplicates cleanly.
- **Progress preservation:** Updating an existing book's content on Vercel keeps `currentChapterIndex`, `currentParagraphIndex`, and `progressFraction` intact (clamped to new chapter bounds).
- **UI Invariants:** Zero white flash (`#000000`), `>=48dp` touch targets, `0` emojis, deferred `drawBehind` comfort overlay.

## 5. Verification Gate
- Local static checks: `wc -l spec.md <= 150`, Node static audit (XML, YAML, Kotlin braces/imports/`R.*`/0 emojis).
- Live Vercel check: `curl -fsSL <vercel_url>/api/catalog.json` returns `HTTP 200` with `goi_tin_2608` and all chapters.
- Remote CI gates (`.github/workflows/ci.yml`):
  - `./gradlew :app:testArm64DebugUnitTest --console=plain`
  - `./gradlew :app:assembleArm64Release -x lintVitalArm64Release -x lintVitalAnalyzeArm64Release --console=plain`
