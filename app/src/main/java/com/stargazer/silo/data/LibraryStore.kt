package com.stargazer.silo.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Single source of truth for downloaded media and playlists.
 * Persisted as a small JSON document in the app's private files directory.
 */
class LibraryStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(context.filesDir, "library.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _media = MutableStateFlow<List<MediaItem>>(emptyList())
    val media: StateFlow<List<MediaItem>> = _media.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    val mediaDir: File = File(context.filesDir, "media").apply { mkdirs() }
    val thumbDir: File = File(context.filesDir, "thumbs").apply { mkdirs() }

    init {
        load()
    }

    private fun load() {
        try {
            if (file.exists()) {
                val parsed = json.decodeFromString(LibraryFile.serializer(), file.readText())
                _media.value = parsed.media.sortedByDescending { it.addedAt }
                _playlists.value = parsed.playlists
            }
        } catch (_: Exception) {
            // Corrupt or missing index: start empty rather than crash.
            _media.value = emptyList()
            _playlists.value = emptyList()
        }
    }

    private fun persist() {
        val snapshot = LibraryFile(_media.value, _playlists.value)
        scope.launch {
            runCatching { file.writeText(json.encodeToString(LibraryFile.serializer(), snapshot)) }
        }
    }

    // ---- Media ---------------------------------------------------------

    fun mediaById(id: String): MediaItem? = _media.value.firstOrNull { it.id == id }

    fun addMedia(item: MediaItem) {
        val existing = _media.value.firstOrNull { it.filePath == item.filePath }
        _media.value = if (existing != null) {
            _media.value.map { if (it.id == existing.id) item.copy(id = existing.id, addedAt = existing.addedAt) else it }
        } else {
            (listOf(item) + _media.value).sortedByDescending { it.addedAt }
        }
        persist()
    }

    fun deleteMedia(id: String) {
        val item = mediaById(id) ?: return
        runCatching { File(item.filePath).delete() }
        item.thumbPath?.let { runCatching { File(it).delete() } }
        _media.value = _media.value.filterNot { it.id == id }
        _playlists.value = _playlists.value.map { p ->
            if (p.itemIds.contains(id)) p.copy(itemIds = p.itemIds - id) else p
        }
        persist()
    }

    fun renameMedia(id: String, title: String) {
        _media.value = _media.value.map { if (it.id == id) it.copy(title = title) else it }
        persist()
    }

    // ---- Playlists -----------------------------------------------------

    fun playlistById(id: String): Playlist? = _playlists.value.firstOrNull { it.id == id }

    fun createPlaylist(name: String): Playlist {
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Untitled" },
            createdAt = System.currentTimeMillis(),
        )
        _playlists.value = _playlists.value + playlist
        persist()
        return playlist
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        persist()
    }

    fun renamePlaylist(id: String, name: String) {
        _playlists.value = _playlists.value.map { if (it.id == id) it.copy(name = name.trim()) else it }
        persist()
    }

    fun addToPlaylist(playlistId: String, mediaId: String) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId && !p.itemIds.contains(mediaId)) p.copy(itemIds = p.itemIds + mediaId) else p
        }
        persist()
    }

    fun addAllToPlaylist(playlistId: String, mediaIds: List<String>) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) p.copy(itemIds = (p.itemIds + mediaIds).distinct()) else p
        }
        persist()
    }

    fun removeFromPlaylist(playlistId: String, mediaId: String) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) p.copy(itemIds = p.itemIds - mediaId) else p
        }
        persist()
    }

    fun moveInPlaylist(playlistId: String, from: Int, to: Int) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id != playlistId) return@map p
            val list = p.itemIds.toMutableList()
            if (from !in list.indices || to !in list.indices) return@map p
            val item = list.removeAt(from)
            list.add(to, item)
            p.copy(itemIds = list)
        }
        persist()
    }

    fun playlistItems(playlistId: String): List<MediaItem> {
        val ids = playlistById(playlistId)?.itemIds ?: return emptyList()
        val byId = _media.value.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }
}
