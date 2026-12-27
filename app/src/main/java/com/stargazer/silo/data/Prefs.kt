package com.stargazer.silo.data

import android.content.Context
import androidx.core.content.edit

 enum class AudioFormat(val ext: String, val label: String) {
    MP3("mp3", "MP3"),
    M4A("m4a", "M4A"),
    OPUS("opus", "Opus"),
}

enum class VideoQuality(val label: String) {
    BEST("Best"),
    Q1080("1080p"),
    Q720("720p"),
    Q480("480p"),
}

enum class DownloadMode(val label: String) {
    AUDIO("Audio only"),
    VIDEO("Video + audio"),
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("silo_prefs", Context.MODE_PRIVATE)

    var audioFormat: AudioFormat
        get() = runCatching { AudioFormat.valueOf(sp.getString("audio_format", AudioFormat.MP3.name)!!) }.getOrDefault(AudioFormat.MP3)
        set(v) = sp.edit { putString("audio_format", v.name) }

    var videoQuality: VideoQuality
        get() = runCatching { VideoQuality.valueOf(sp.getString("video_quality", VideoQuality.BEST.name)!!) }.getOrDefault(VideoQuality.BEST)
        set(v) = sp.edit { putString("video_quality", v.name) }

    var defaultMode: DownloadMode
        get() = runCatching { DownloadMode.valueOf(sp.getString("default_mode", DownloadMode.AUDIO.name)!!) }.getOrDefault(DownloadMode.AUDIO)
        set(v) = sp.edit { putString("default_mode", v.name) }

    var concurrency: Int
        get() = sp.getInt("concurrency", 2)
        set(v) = sp.edit { putInt("concurrency", v.coerceIn(1, 4)) }

    var embedThumbnail: Boolean
        get() = sp.getBoolean("embed_thumb", true)
        set(v) = sp.edit { putBoolean("embed_thumb", v) }
}
