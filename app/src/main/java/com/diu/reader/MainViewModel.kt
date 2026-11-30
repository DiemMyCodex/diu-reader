package com.diu.reader

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.diu.reader.audio.SleepAudioService
import com.diu.reader.data.BookImporter
import com.diu.reader.data.ImportResult
import com.diu.reader.model.AmbientTrack
import com.diu.reader.model.BookContent
import com.diu.reader.model.BookMeta
import com.diu.reader.model.ReaderSettings
import com.diu.reader.model.SleepTimerState
import com.diu.reader.sleep.SleepTimerMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class ActiveBookSession(
    val meta: BookMeta,
    val content: BookContent
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DiuApp
    private val libraryStore = app.libraryStore
    private val settingsRepo = app.settingsRepository
    private val audioEngine = app.ambientAudioEngine
    private val sleepTimer = app.sleepTimerController

    private val _books = MutableStateFlow<List<BookMeta>>(emptyList())
    val books: StateFlow<List<BookMeta>> = _books.asStateFlow()

    private val _activeBook = MutableStateFlow<ActiveBookSession?>(null)
    val activeBook: StateFlow<ActiveBookSession?> = _activeBook.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val settings: StateFlow<ReaderSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ReaderSettings()
    )

    val timerState: StateFlow<SleepTimerState> = sleepTimer.state

    init {
        viewModelScope.launch {
            _books.value = libraryStore.loadLibrary()
        }

        viewModelScope.launch {
            var lastServiceKey: Triple<Boolean, AmbientTrack, Int>? = null
            combine(settings, timerState) { currentSettings, currentTimer ->
                currentSettings to currentTimer
            }.collect { (currentSettings, currentTimer) ->
                sleepTimer.setFadeOutEnabled(currentSettings.fadeOutEnabled)

                val effectiveFade = if (currentTimer.isCompleted) 0f else currentTimer.fadeFactor
                audioEngine.configure(
                    track = currentSettings.ambientTrack,
                    volume = currentSettings.ambientVolume,
                    fadeFactor = effectiveFade
                )

                val shouldRunService = currentSettings.ambientTrack != AmbientTrack.OFF && !currentTimer.isCompleted
                val remainingMinutesBucket = if (currentTimer.isActive) {
                    (currentTimer.remainingSeconds + 59) / 60
                } else {
                    0
                }
                val serviceKey = Triple(shouldRunService, currentSettings.ambientTrack, remainingMinutesBucket)
                if (serviceKey != lastServiceKey) {
                    lastServiceKey = serviceKey
                    val timerText = if (remainingMinutesBucket > 0) {
                        "$remainingMinutesBucket phút"
                    } else {
                        ""
                    }
                    SleepAudioService.sync(
                        context = app,
                        active = shouldRunService,
                        trackLabel = currentSettings.ambientTrack.displayName,
                        timerLabel = timerText
                    )
                }
            }
        }
    }

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        viewModelScope.launch {
            settingsRepo.update(transform)
        }
    }

    fun openBook(bookId: String) {
        viewModelScope.launch {
            val content = libraryStore.loadBookContent(bookId)
            val meta = _books.value.firstOrNull { it.id == bookId }
            if (content == null || meta == null) {
                _statusMessage.value = "Không thể mở nội dung sách này."
                return@launch
            }
            val now = System.currentTimeMillis()
            val updatedList = libraryStore.updateProgress(
                bookId = bookId,
                chapterIndex = meta.currentChapterIndex,
                paragraphIndex = meta.currentParagraphIndex,
                chapterParagraphCount = content.chapters.getOrNull(meta.currentChapterIndex)?.paragraphs?.size ?: 1,
                openedAtMillis = now
            )
            _books.value = updatedList
            val freshMeta = updatedList.firstOrNull { it.id == bookId } ?: meta
            _activeBook.value = ActiveBookSession(meta = freshMeta, content = content)
        }
    }

    fun closeBook(chapterIndex: Int, paragraphIndex: Int, chapterParagraphCount: Int) {
        val current = _activeBook.value
        _activeBook.value = null
        if (current != null) {
            saveProgress(current.meta.id, chapterIndex, paragraphIndex, chapterParagraphCount)
        }
    }

    fun saveProgress(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        chapterParagraphCount: Int
    ) {
        viewModelScope.launch {
            val updated = libraryStore.updateProgress(
                bookId = bookId,
                chapterIndex = chapterIndex,
                paragraphIndex = paragraphIndex,
                chapterParagraphCount = chapterParagraphCount
            )
            _books.value = updated
            val currentSession = _activeBook.value
            if (currentSession != null && currentSession.meta.id == bookId) {
                val freshMeta = updated.firstOrNull { it.id == bookId } ?: currentSession.meta
                _activeBook.value = currentSession.copy(meta = freshMeta)
            }
        }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            if (_activeBook.value?.meta?.id == bookId) {
                _activeBook.value = null
            }
            _books.value = libraryStore.deleteBook(bookId)
            _statusMessage.value = "Đã xóa sách khỏi tủ offline."
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val fileName = resolveDisplayName(uri)
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        BookImporter.importStream(stream, fileName)
                    } ?: ImportResult.Failure("Không thể đọc tệp đã chọn.")
                }.getOrElse { error ->
                    ImportResult.Failure("Lỗi nhập tệp: ${error.message ?: "không xác định"}")
                }
            }
            handleImportResult(result)
        }
    }

    fun importPastedBook(title: String, author: String, rawText: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                BookImporter.importPastedText(title = title, author = author, rawText = rawText)
            }
            handleImportResult(result)
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimer.start(minutes = minutes, fadeEnabled = settings.value.fadeOutEnabled)
    }

    fun addSleepTimerMinutes(minutes: Int) {
        sleepTimer.addMinutes(minutes)
    }

    fun cancelSleepTimer() {
        sleepTimer.cancel()
    }

    fun dismissSleepCurtain() {
        sleepTimer.dismissSleepCurtain()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private suspend fun handleImportResult(result: ImportResult) {
        when (result) {
            is ImportResult.Success -> {
                val updated = libraryStore.saveImportedBook(result.meta, result.content)
                _books.value = updated
                _statusMessage.value = "Đã thêm \"${result.meta.title}\" (${result.meta.chapterCount} phần)."
                _activeBook.value = ActiveBookSession(meta = result.meta, content = result.content)
            }
            is ImportResult.Failure -> {
                _statusMessage.value = result.reason
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        val cursor = runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        }.getOrNull()
        cursor?.use {
            if (it.moveToFirst()) {
                val colIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (colIndex >= 0) {
                    val name = it.getString(colIndex)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "SachMoi.txt"
    }
}
