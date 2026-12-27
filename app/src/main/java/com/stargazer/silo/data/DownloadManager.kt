package com.stargazer.silo.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.stargazer.silo.download.DownloadService
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.UUID

/**
 * Owns the download queue and talks to the bundled yt-dlp engine.
 * Works with a large range of sites (YouTube, SoundCloud, Bandcamp, direct
 * media links, ...) and expands playlists into individual downloads.
 */
class DownloadManager(
    private val context: Context,
    private val library: LibraryStore,
    private val prefs: Prefs,
) {
    companion object {
        private const val TAG = "DownloadManager"
        private val json = Json { ignoreUnknownKeys = true }
    }

    private data class Pending(
        val id: String,
        val url: String,
        val mode: DownloadMode,
        val audioFormat: AudioFormat,
        val videoQuality: VideoQuality,
        val isPlaylist: Boolean,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<Pending>(Channel.UNLIMITED)
    private val tasksLock = Mutex()

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _engineState = MutableStateFlow(EngineState.LOADING)
    val engineState: StateFlow<EngineState> = _engineState.asStateFlow()

    @Volatile private var started = false
    private val workers = mutableListOf<kotlinx.coroutines.Job>()

    enum class EngineState { LOADING, READY, FAILED }

    @Volatile var lastError: String? = null
        private set

    fun markEngineReady() {
        _engineState.value = EngineState.READY
    }

    fun markEngineLoading() {
        _engineState.value = EngineState.LOADING
        lastError = null
    }

    fun markEngineFailed(message: String?) {
        lastError = message
        _engineState.value = EngineState.FAILED
    }

    fun ensureStarted() {
        if (started) return
        started = true
        repeat(prefs.concurrency.coerceIn(1, 4)) { index ->
            workers += scope.launch(Dispatchers.IO) { workerLoop(index) }
        }
    }

    private suspend fun workerLoop(index: Int) {
        for (pending in queue) {
            runCatching { processPending(pending) }
                .onFailure { Log.e(TAG, "download failed", it) }
        }
    }

    fun enqueue(
        url: String,
        mode: DownloadMode = prefs.defaultMode,
        audioFormat: AudioFormat = prefs.audioFormat,
        videoQuality: VideoQuality = prefs.videoQuality,
    ): String? {
        val clean = url.trim()
        if (clean.isBlank()) return null
        ensureStarted()
        val id = UUID.randomUUID().toString()
        val looksLikePlaylist = clean.contains("list=") ||
            clean.contains("/playlist") ||
            clean.contains("/sets/") ||
            clean.contains("/album/")
        val task = DownloadTask(
            id = id,
            url = clean,
            status = DownloadStatus.QUEUED,
            kind = if (mode == DownloadMode.VIDEO) MediaKind.VIDEO else MediaKind.AUDIO,
            isPlaylist = looksLikePlaylist,
            createdAt = System.currentTimeMillis(),
        )
        scope.launch { mutateTasks { it + task } }
        scope.launch {
            try {
                context.startService(Intent(context, DownloadService::class.java))
            } catch (t: Throwable) {
                Log.w(TAG, "could not start service", t)
            }
        }
        queue.trySend(
            Pending(id, clean, mode, audioFormat, videoQuality, looksLikePlaylist)
        )
        return id
    }

    fun cancel(id: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(id) }
        scope.launch { updateTask(id) { it.copy(status = DownloadStatus.CANCELED, speed = "", eta = "") } }
    }

    fun retry(id: String) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        enqueue(task.url, if (task.kind == MediaKind.VIDEO) DownloadMode.VIDEO else DownloadMode.AUDIO)
        removeTask(id)
    }

    fun removeTask(id: String) {
        scope.launch { mutateTasks { list -> list.filterNot { it.id == id } } }
    }

    fun clearFinished() {
        scope.launch {
            mutateTasks { list -> list.filter { it.isActive } }
        }
    }

    val activeCount: Int
        get() = _tasks.value.count { it.isActive }

    // ---- internals -----------------------------------------------------

    private suspend fun mutateTasks(block: (List<DownloadTask>) -> List<DownloadTask>) {
        tasksLock.withLock { _tasks.value = block(_tasks.value) }
    }

    private suspend fun updateTask(id: String, block: (DownloadTask) -> DownloadTask) {
        tasksLock.withLock {
            _tasks.value = _tasks.value.map { if (it.id == id) block(it) else it }
        }
    }

    private suspend fun processPending(pending: Pending) {
        if (_tasks.value.firstOrNull { it.id == pending.id }?.status == DownloadStatus.CANCELED) return
        updateTask(pending.id) { it.copy(status = DownloadStatus.FETCHING, speed = "", eta = "") }

        val meta = try {
            fetchMetadata(pending.url)
        } catch (t: Throwable) {
            Meta()
        }

        val entryCount = meta.entryCount.coerceAtLeast(1)
        updateTask(pending.id) {
            it.copy(
                title = meta.title ?: it.title,
                uploader = meta.uploader,
                isPlaylist = pending.isPlaylist && entryCount > 1,
                totalItems = if (pending.isPlaylist) entryCount else 1,
                status = DownloadStatus.DOWNLOADING,
            )
        }

        val workDir = File(context.cacheDir, "dl_${pending.id}").apply {
            deleteRecursively(); mkdirs()
        }

        val succeeded = runCatching {
            runEngine(pending, workDir, entryCount)
        }.onFailure { t ->
            Log.e(TAG, "engine error", t)
            updateTask(pending.id) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    error = t.message?.take(240) ?: "Download failed",
                    speed = "",
                    eta = "",
                )
            }
        }.isSuccess

        if (!succeeded) {
            workDir.deleteRecursively()
            return
        }

        try {
            ingest(pending, workDir, meta)
        } catch (t: Throwable) {
            Log.e(TAG, "ingest failed", t)
            workDir.deleteRecursively()
            updateTask(pending.id) {
                it.copy(status = DownloadStatus.FAILED, error = t.message?.take(240) ?: "Could not save file")
            }
            return
        }
        workDir.deleteRecursively()
        updateTask(pending.id) { it.copy(status = DownloadStatus.DONE, progress = 1f, speed = "", eta = "") }
        delay(1200)
        mutateTasks { list -> list.filterNot { it.id == pending.id } }
    }

    private fun runEngine(pending: Pending, workDir: File, entryCount: Int) {
        val request = YoutubeDLRequest(pending.url)
        request.addOption("--no-mtime")
        request.addOption("--newline")
        request.addOption("--no-warnings")
        request.addOption("--no-check-certificates")
        request.addOption("--socket-timeout", "20")
        request.addOption("--retries", "5")
        request.addOption("--fragment-retries", "5")
        request.addOption("--no-part")
        request.addOption("--write-thumbnail")
        request.addOption("--convert-thumbnails", "jpg")
        request.addOption("-o", File(workDir, "%(title).100s [%(id)s].%(ext)s").absolutePath)

        when (pending.mode) {
            DownloadMode.AUDIO -> {
                request.addOption("-x")
                request.addOption("--audio-format", pending.audioFormat.ext)
                request.addOption("--audio-quality", "0")
            }
            DownloadMode.VIDEO -> {
                val height = when (pending.videoQuality) {
                    VideoQuality.BEST -> null
                    VideoQuality.Q1080 -> "1080"
                    VideoQuality.Q720 -> "720"
                    VideoQuality.Q480 -> "480"
                }
                val fmt = if (height == null) "bv*+ba/b" else "bv*[height<=$height]+ba/b[height<=$height]/b"
                request.addOption("-f", fmt)
                request.addOption("--merge-output-format", "mp4")
            }
        }

        if (!pending.isPlaylist) {
            request.addOption("--no-playlist")
        } else {
            request.addOption("--yes-playlist")
            request.addOption("--playlist-end", "300")
        }

        val processId = pending.id
        YoutubeDL.getInstance().execute(request, processId) { progressValue, etaSeconds, _ ->
            // The engine reports a 0-100 percentage; guard against 0-1 too.
            val fraction = if (progressValue > 1.5f) progressValue / 100f else progressValue
            val perItem = fraction.coerceIn(0f, 1f)
            val overall = if (entryCount > 1) {
                val done = finishedItemsFor(processId)
                ((done + perItem) / entryCount.toFloat()).coerceIn(0f, 1f)
            } else perItem
            val eta = if (etaSeconds > 0) formatEta(etaSeconds) else ""
            scope.launch {
                updateTask(processId) { it.copy(progress = overall, eta = eta) }
            }
        }
    }

    private fun finishedItemsFor(id: String): Int =
        _tasks.value.firstOrNull { it.id == id }?.finishedItems ?: 0

    private fun ingest(pending: Pending, workDir: File, meta: Meta) {
        val mediaExt = setOf("mp3", "m4a", "opus", "aac", "webm", "mp4", "mkv", "ogg", "flac", "wav")
        val files = workDir.listFiles()?.filter {
            it.isFile && it.extension.lowercase() in mediaExt
        }.orEmpty()
        if (files.isEmpty()) {
            throw IllegalStateException("No media produced by the engine")
        }
        files.sortedBy { it.name }.forEach { file ->
            val base = file.nameWithoutExtension
            val thumb = workDir.listFiles()?.firstOrNull {
                it.isFile && it.nameWithoutExtension == base && it.extension.lowercase() == "jpg"
            } ?: workDir.listFiles()?.firstOrNull {
                it.isFile && it.extension.lowercase() == "jpg"
            }

            val id = UUID.randomUUID().toString()
            val safeName = "${id}.${file.extension.lowercase()}"
            val dest = File(library.mediaDir, safeName)
            runCatching { file.copyTo(dest, overwrite = true) }
            val thumbDest = thumb?.let {
                val destThumb = File(library.thumbDir, "$id.jpg")
                runCatching { it.copyTo(destThumb, overwrite = true) }
                if (destThumb.exists()) destThumb.absolutePath else null
            }

            val isVideo = file.extension.lowercase() in setOf("mp4", "mkv", "webm") && pending.mode == DownloadMode.VIDEO
            val title = if (files.size == 1 && meta.title != null) meta.title!! else prettifyName(file.nameWithoutExtension)
            library.addMedia(
                MediaItem(
                    id = id,
                    title = title,
                    uploader = meta.uploader,
                    sourceUrl = pending.url,
                    filePath = dest.absolutePath,
                    thumbPath = thumbDest,
                    kind = if (isVideo) MediaKind.VIDEO else MediaKind.AUDIO,
                    durationMs = if (files.size == 1) meta.durationMs else 0L,
                    sizeBytes = dest.length(),
                    addedAt = System.currentTimeMillis(),
                )
            )
            updateTask(pending.id) { it.copy(finishedItems = it.finishedItems + 1) }
        }
    }

    private fun prettifyName(name: String): String =
        name.replace(Regex("\\s*\\[[^\\]]+\\]\\s*$"), "").replace('_', ' ').trim()

    private fun formatEta(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    private data class Meta(
        val title: String? = null,
        val uploader: String? = null,
        val durationMs: Long = 0L,
        val entryCount: Int = 1,
    )

    private fun fetchMetadata(url: String): Meta {
        val request = YoutubeDLRequest(url)
        request.addOption("--dump-single-json")
        request.addOption("--no-warnings")
        request.addOption("--flat-playlist")
        request.addOption("--playlist-end", "300")
        request.addOption("--no-check-certificates")
        val response = YoutubeDL.getInstance().execute(request)
        val root = json.parseToJsonElement(response.out).jsonObject
        val type = root["_type"]?.jsonPrimitive?.contentOrNull
        val isPlaylist = type == "playlist" || type == "multi_video"
        val entries = root["entries"]?.jsonArray
        val first = entries?.firstOrNull()?.let { runCatching { it.jsonObject }.getOrNull() }
        val title = root.string("title") ?: first?.string("title")
        val uploader = root.string("uploader") ?: root.string("channel") ?: first?.string("uploader")
        val duration = root.double("duration") ?: first?.double("duration") ?: 0.0
        val count = when {
            entries != null -> entries.size
            root.long("playlist_count") != null -> root.long("playlist_count")!!.toInt()
            else -> 1
        }
        return Meta(
            title = title,
            uploader = uploader,
            durationMs = (duration * 1000).toLong(),
            entryCount = if (isPlaylist) count.coerceAtLeast(1) else 1,
        )
    }
}

private fun JsonObject.string(key: String): String? =
    this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.takeIf { it.isNotBlank() }

private fun JsonObject.double(key: String): Double? =
    this[key]?.let { runCatching { it.jsonPrimitive.content.toDoubleOrNull() }.getOrNull() }

private fun JsonObject.long(key: String): Long? =
    this[key]?.let { runCatching { it.jsonPrimitive.content.toLongOrNull() }.getOrNull() }
