package com.diu.reader

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diu.reader.sleep.SleepTimerMath
import com.diu.reader.ui.components.NightComfortOverlay
import com.diu.reader.ui.components.NightControlSheet
import com.diu.reader.ui.components.NightControlTab
import com.diu.reader.ui.components.PasteBookSheet
import com.diu.reader.ui.library.LibraryScreen
import com.diu.reader.ui.reader.ReaderScreen
import com.diu.reader.ui.theme.DiuTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val books by viewModel.books.collectAsStateWithLifecycle()
            val activeBook by viewModel.activeBook.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val timerState by viewModel.timerState.collectAsStateWithLifecycle()
            val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

            var nightControlTab by remember { mutableStateOf<NightControlTab?>(null) }
            var pasteSheetOpen by remember { mutableStateOf(false) }
            var readerChromeVisible by remember { mutableStateOf(false) }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importFromUri(uri)
                }
            }

            LaunchedEffect(settings.appBrightness, timerState.fadeFactor, timerState.isCompleted) {
                val effective = SleepTimerMath.computeEffectiveBrightness(
                    baseBrightness = settings.appBrightness,
                    fadeFactor = if (timerState.isCompleted) 0f else timerState.fadeFactor
                )
                val lp = window.attributes
                if (lp.screenBrightness != effective) {
                    lp.screenBrightness = effective
                    window.attributes = lp
                }
            }

            val inReader = activeBook != null
            LaunchedEffect(inReader, settings.keepScreenOn, timerState.isCompleted) {
                if (inReader && settings.keepScreenOn && !timerState.isCompleted) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(inReader, readerChromeVisible) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (inReader && !readerChromeVisible) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            DiuTheme(theme = settings.theme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val session = activeBook
                    if (session == null) {
                        LibraryScreen(
                            books = books,
                            settings = settings,
                            timerState = timerState,
                            statusMessage = statusMessage,
                            onClearStatusMessage = viewModel::clearStatusMessage,
                            onOpenBook = { id ->
                                readerChromeVisible = false
                                viewModel.openBook(id)
                            },
                            onImportFileClick = {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "application/epub+zip",
                                        "text/plain",
                                        "text/markdown",
                                        "text/*",
                                        "application/octet-stream"
                                    )
                                )
                            },
                            onOpenPasteSheet = { pasteSheetOpen = true },
                            onOpenNightControl = { tab -> nightControlTab = tab },
                            onDeleteBook = viewModel::deleteBook
                        )
                    } else {
                        ReaderScreen(
                            meta = session.meta,
                            content = session.content,
                            settings = settings,
                            timerState = timerState,
                            chromeVisible = readerChromeVisible,
                            onChromeVisibleChange = { visible -> readerChromeVisible = visible },
                            onBack = { chapterIdx, paragraphIdx, paragraphCount ->
                                readerChromeVisible = false
                                viewModel.closeBook(chapterIdx, paragraphIdx, paragraphCount)
                            },
                            onProgressChanged = { chapterIdx, paragraphIdx, paragraphCount ->
                                viewModel.saveProgress(
                                    bookId = session.meta.id,
                                    chapterIndex = chapterIdx,
                                    paragraphIndex = paragraphIdx,
                                    chapterParagraphCount = paragraphCount
                                )
                            },
                            onOpenNightControl = { tab -> nightControlTab = tab }
                        )
                    }

                    NightComfortOverlay(
                        extraDimProvider = { settings.extraDimAlpha },
                        warmFilterProvider = { settings.warmFilterAlpha },
                        fadeFactorProvider = { if (timerState.isCompleted) 0f else timerState.fadeFactor },
                        sleepCompleted = timerState.isCompleted,
                        onContinueReading = viewModel::dismissSleepCurtain,
                        onAddFiveMinutes = { viewModel.addSleepTimerMinutes(5) }
                    )
                }

                val activeTab = nightControlTab
                if (activeTab != null) {
                    NightControlSheet(
                        initialTab = activeTab,
                        settings = settings,
                        timerState = timerState,
                        onDismiss = { nightControlTab = null },
                        onUpdateSettings = viewModel::updateSettings,
                        onStartTimer = viewModel::startSleepTimer,
                        onAddTimerMinutes = viewModel::addSleepTimerMinutes,
                        onCancelTimer = viewModel::cancelSleepTimer
                    )
                }

                if (pasteSheetOpen) {
                    PasteBookSheet(
                        onDismiss = { pasteSheetOpen = false },
                        onSave = { title, author, raw ->
                            pasteSheetOpen = false
                            readerChromeVisible = false
                            viewModel.importPastedBook(title, author, raw)
                        }
                    )
                }
            }
        }
    }
}
