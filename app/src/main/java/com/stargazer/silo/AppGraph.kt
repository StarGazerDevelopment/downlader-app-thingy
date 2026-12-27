package com.stargazer.silo

import android.content.Context
import com.stargazer.silo.data.DownloadManager
import com.stargazer.silo.data.LibraryStore
import com.stargazer.silo.data.Prefs
import com.stargazer.silo.player.PlaybackController
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL

/**
 * Tiny hand-rolled dependency graph — the app is small enough that a DI
 * framework would be overkill.
 */
object AppGraph {

    private var initialized = false
    private lateinit var appContext: Context

    lateinit var prefs: Prefs
        private set
    lateinit var library: LibraryStore
        private set
    lateinit var downloads: DownloadManager
        private set
    lateinit var playback: PlaybackController
        private set

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        prefs = Prefs(appContext)
        library = LibraryStore(appContext)
        downloads = DownloadManager(appContext, library, prefs)
        playback = PlaybackController(appContext)
        downloads.ensureStarted()
        startEngine()
    }

    private fun startEngine() {
        Thread({ initEngine(appContext) }, "silo-engine-init").start()
    }

    fun retryEngine() {
        downloads.markEngineLoading()
        startEngine()
    }

    private fun initEngine(context: Context) {
        try {
            YoutubeDL.getInstance().init(context)
            runCatching { FFmpeg.getInstance().init(context) }
            downloads.markEngineReady()
        } catch (t: Throwable) {
            downloads.markEngineFailed(t.message)
        }
    }
}
