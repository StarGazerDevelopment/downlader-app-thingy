package com.stargazer.silo.data

import kotlinx.serialization.Serializable

@Serializable
enum class MediaKind { AUDIO, VIDEO }

@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val uploader: String? = null,
    val sourceUrl: String? = null,
    val filePath: String,
    val thumbPath: String? = null,
    val kind: MediaKind = MediaKind.AUDIO,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val addedAt: Long = 0L,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val itemIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
)

@Serializable
data class LibraryFile(
    val media: List<MediaItem> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

enum class DownloadStatus { QUEUED, FETCHING, DOWNLOADING, CONVERTING, DONE, FAILED, CANCELED }

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String = "Preparing…",
    val uploader: String? = null,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val speed: String = "",
    val eta: String = "",
    val error: String? = null,
    val kind: MediaKind = MediaKind.AUDIO,
    val isPlaylist: Boolean = false,
    val totalItems: Int = 0,
    val finishedItems: Int = 0,
    val createdAt: Long = 0L,
) {
    val isActive: Boolean
        get() = status == DownloadStatus.QUEUED || status == DownloadStatus.FETCHING ||
            status == DownloadStatus.DOWNLOADING || status == DownloadStatus.CONVERTING
}
