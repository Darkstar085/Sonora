package com.sipun.sonora.data.preferences

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

internal class LibraryPreferences(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    init {
        ensureInitialized(preferences)
    }

    val favoriteIdsFlow: StateFlow<Set<Long>> get() = _favoriteIds.asStateFlow()
    val playlistsFlow: StateFlow<List<SonoraPlaylist>> get() = _playlists.asStateFlow()
    val excludedFoldersFlow: StateFlow<Set<String>> get() = _excludedFolders.asStateFlow()

    fun favoriteIds(): Set<Long> = _favoriteIds.value

    fun toggleFavorite(songId: Long): Boolean = synchronized(stateLock) {
        val favorites = favoriteIds().toMutableSet()
        val isFavorite = if (favorites.add(songId)) {
            true
        } else {
            favorites.remove(songId)
            false
        }
        preferences.edit {
            putStringSet(FAVORITE_IDS, favorites.map(Long::toString).toSet())
        }
        _favoriteIds.value = favorites.toSet()
        isFavorite
    }

    fun playlists(): List<SonoraPlaylist> = _playlists.value

    fun createPlaylist(name: String): SonoraPlaylist? = synchronized(stateLock) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return@synchronized null
        if (playlists().any { it.name.equals(cleanName, ignoreCase = true) }) return@synchronized null
        val playlist = SonoraPlaylist(
            id = "playlist_" + java.util.UUID.randomUUID(),
            name = cleanName,
            songIds = emptyList(),
        )
        savePlaylists(playlists() + playlist)
        playlist
    }

    fun deletePlaylist(id: String) = synchronized(stateLock) {
        savePlaylists(playlists().filterNot { it.id == id })
    }

    fun addToPlaylist(playlistId: String, songId: Long) = synchronized(stateLock) {
        savePlaylists(
            playlists().map {
                if (it.id == playlistId && songId !in it.songIds) {
                    it.copy(songIds = it.songIds + songId)
                } else {
                    it
                }
            },
        )
    }

    fun removeFromPlaylist(playlistId: String, songId: Long) = synchronized(stateLock) {
        savePlaylists(
            playlists().map {
                if (it.id == playlistId) {
                    it.copy(songIds = it.songIds.filterNot { id -> id == songId })
                } else {
                    it
                }
            },
        )
    }

    fun sortOption(scope: String): String =
        preferences.getString("$SORT_OPTION_PREFIX$scope", DEFAULT_SORT_OPTION)
            ?: DEFAULT_SORT_OPTION

    fun setSortOption(scope: String, option: String) {
        preferences.edit { putString("$SORT_OPTION_PREFIX$scope", option) }
    }

    fun excludedFolders(): Set<String> = _excludedFolders.value

    fun setExcludedFolders(folders: Set<String>) {
        val cleaned = folders
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "/" && it != "/storage/emulated/0" }
            .toSet()
        preferences.edit { putStringSet(EXCLUDED_FOLDERS, cleaned) }
        _excludedFolders.value = cleaned
    }

    fun addExcludedFolder(folder: String) {
        val clean = folder.trim()
        if (clean.isBlank() || clean == "/" || clean == "/storage/emulated/0") return
        val set = excludedFolders().toMutableSet()
        if (set.add(clean)) {
            setExcludedFolders(set)
        }
    }

    fun removeExcludedFolder(folder: String) {
        val set = excludedFolders().toMutableSet()
        if (set.remove(folder)) {
            setExcludedFolders(set)
        }
    }

    private fun savePlaylists(playlists: List<SonoraPlaylist>) {
        val sorted = playlists.sortedBy { it.name.lowercase() }
        preferences.edit {
            putStringSet(
                PLAYLISTS,
                sorted.map { playlist ->
                    JSONObject().apply {
                        put("id", playlist.id)
                        put("name", playlist.name)
                        put("songIds", JSONArray(playlist.songIds))
                    }.toString()
                }.toSet(),
            )
        }
        _playlists.value = sorted
    }

    private companion object {
        const val FILE_NAME = "sonora_preferences"
        const val FAVORITE_IDS = "favorite_song_ids"
        const val PLAYLISTS = "playlists"
        const val EXCLUDED_FOLDERS = "excluded_folders"
        const val SORT_OPTION_PREFIX = "sort_option_"
        const val DEFAULT_SORT_OPTION = "TITLE_ASC"

        @Volatile
        private var initialized = false
        private val stateLock = Any()
        private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
        private val _playlists = MutableStateFlow<List<SonoraPlaylist>>(emptyList())
        private val _excludedFolders = MutableStateFlow<Set<String>>(emptySet())

        fun ensureInitialized(prefs: android.content.SharedPreferences) {
            if (initialized) return
            synchronized(this) {
                if (initialized) return
                _favoriteIds.value = prefs.getStringSet(FAVORITE_IDS, emptySet())
                    .orEmpty()
                    .mapNotNull(String::toLongOrNull)
                    .toSet()
                _playlists.value = readPlaylists(prefs)
                _excludedFolders.value = prefs.getStringSet(EXCLUDED_FOLDERS, emptySet())
                    .orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotBlank() && it != "/" && it != "/storage/emulated/0" }
                    .toSet()
                initialized = true
            }
        }

        private fun readPlaylists(prefs: android.content.SharedPreferences): List<SonoraPlaylist> =
            prefs.getStringSet(PLAYLISTS, emptySet())
                .orEmpty()
                .mapNotNull { encoded ->
                    if (encoded.startsWith("{")) {
                        runCatching {
                            val json = JSONObject(encoded)
                            val id = json.getString("id")
                            val name = json.getString("name")
                            val songIdsArray = json.optJSONArray("songIds") ?: JSONArray()
                            val ids = buildList(songIdsArray.length()) {
                                for (i in 0 until songIdsArray.length()) {
                                    add(songIdsArray.getLong(i))
                                }
                            }
                            SonoraPlaylist(id, name, ids)
                        }.getOrNull()
                    } else {
                        val parts = encoded.split('|', limit = 3)
                        if (parts.size != 3) return@mapNotNull null
                        val ids = parts[2].split(',').mapNotNull(String::toLongOrNull)
                        SonoraPlaylist(parts[0], parts[1], ids)
                    }
                }
                .sortedBy { it.name.lowercase() }
    }
}
