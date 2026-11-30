package com.diu.reader

import android.app.Application
import com.diu.reader.audio.AmbientAudioEngine
import com.diu.reader.audio.SleepAudioService
import com.diu.reader.data.LibraryStore
import com.diu.reader.data.SettingsRepository
import com.diu.reader.model.AmbientTrack
import com.diu.reader.sleep.SleepTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class DiuApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var libraryStore: LibraryStore
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var ambientAudioEngine: AmbientAudioEngine
        private set

    lateinit var sleepTimerController: SleepTimerController
        private set

    override fun onCreate() {
        super.onCreate()
        libraryStore = LibraryStore(File(filesDir, "library"))
        settingsRepository = SettingsRepository(this)
        ambientAudioEngine = AmbientAudioEngine(this)
        sleepTimerController = SleepTimerController(
            onFadeFactorChanged = { fade ->
                ambientAudioEngine.updateFadeFactor(fade)
            },
            onCompleted = {
                ambientAudioEngine.stop()
                SleepAudioService.sync(
                    context = this,
                    active = false,
                    trackLabel = "",
                    timerLabel = ""
                )
                appScope.launch {
                    settingsRepository.update { it.copy(ambientTrack = AmbientTrack.OFF) }
                }
            }
        )
    }

    fun stopAmbientAndTimerFromNotification() {
        ambientAudioEngine.stop()
        SleepAudioService.sync(
            context = this,
            active = false,
            trackLabel = "",
            timerLabel = ""
        )
        appScope.launch {
            settingsRepository.update { it.copy(ambientTrack = AmbientTrack.OFF) }
        }
    }
}
