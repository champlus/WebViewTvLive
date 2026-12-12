package com.vasthread.webviewtv.playlist

import android.util.Log
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.vasthread.webviewtv.misc.application
import com.vasthread.webviewtv.misc.preference
import com.vasthread.webviewtv.settings.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit

object PlaylistManager {

    private const val TAG = "PlaylistManager"
    private const val CACHE_EXPIRATION_MS = 24 * 60 * 60 * 1000L
    private const val KEY_PLAYLIST_URL = "playlist_url"
    private const val KEY_LAST_UPDATE = "last_update"
    private const val INITIAL_RETRY_DELAY_MS = 10 * 1000L
    private const val MAX_UPDATE_RETRIES = 5

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).readTimeout(5, TimeUnit.SECONDS).build()
    private val gson = GsonBuilder().setPrettyPrinting().create()!!
    private val jsonTypeToken = object : TypeToken<List<Channel>>() {}
    private val playlistFile by lazy { File(application.filesDir, "playlist.json") }
    private const val ASSET_SCHEME = "asset://"
    private val builtInPlaylists = listOf(
        Pair("中国大陆", "${ASSET_SCHEME}playlists/china_mainland.json"),
        Pair("完整", "${ASSET_SCHEME}playlists/full.json"),
    )

    var onPlaylistChange: ((Playlist) -> Unit)? = null
    var onUpdatePlaylistJobStateChange: ((Boolean) -> Unit)? = null
    private var updatePlaylistJob: Job? = null
    private var isUpdating = false
        set(value) {
            if (field == value) return
            field = value
            onUpdatePlaylistJobStateChange?.invoke(value)
        }

    fun getBuiltInPlaylists() = builtInPlaylists

    fun setPlaylistUrl(url: String) {
        preference.edit()
            .putString(KEY_PLAYLIST_URL, url)
            .putLong(KEY_LAST_UPDATE, 0)
            .apply()
        requestUpdatePlaylist()
    }

    fun getPlaylistUrl() = preference.getString(KEY_PLAYLIST_URL, builtInPlaylists[0].second)!!

    fun setLastUpdate(time: Long, requestUpdate: Boolean = false) {
        preference.edit().putLong(KEY_LAST_UPDATE, time).apply()
        if (requestUpdate) requestUpdatePlaylist()
    }

    private fun requestUpdatePlaylist() {
        if (updatePlaylistJob?.isActive == true) {
            Log.i(TAG, "A job is executing, ignore!")
            return
        }
        updatePlaylistJob = scope.launch {
            var attempt = 0
            val needUpdate = { System.currentTimeMillis() - preference.getLong(KEY_LAST_UPDATE, 0L) > CACHE_EXPIRATION_MS }
            isUpdating = true
            try {
                while (needUpdate() && attempt < MAX_UPDATE_RETRIES) {
                    ++attempt
                    Log.i(TAG, "Updating playlist... attempt=$attempt/$MAX_UPDATE_RETRIES")
                    try {
                        val remote = readPlaylistSource(getPlaylistUrl())
                        val local = runCatching { playlistFile.readText() }.getOrNull()
                        if (remote != local) {
                            playlistFile.writeText(remote)
                            onPlaylistChange?.invoke(createPlaylistFromJson(remote))
                        }

                        setLastUpdate(System.currentTimeMillis())
                        Log.i(TAG, "Update playlist successfully.")
                        break
                    } catch (e: Exception) {
                        Log.w(TAG, "Cannot update playlist, reason: ${e.message}")
                    }
                    if (needUpdate() && attempt < MAX_UPDATE_RETRIES) {
                        val backoffDelay = INITIAL_RETRY_DELAY_MS * (1L shl (attempt - 1))
                        delay(backoffDelay)
                    }
                }
            } finally {
                isUpdating = false
            }
        }
    }

    private fun readPlaylistSource(url: String): String {
        if (url.startsWith(ASSET_SCHEME)) {
            return application.assets.open(url.removePrefix(ASSET_SCHEME)).bufferedReader().use(BufferedReader::readText)
        }
        val request = Request.Builder().url(url).get().build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("Response code ${response.code}")
            response.body?.string() ?: throw Exception("Empty response body")
        }
    }

    private fun createPlaylistFromJson(json: String): Playlist {
        val channels = gson.fromJson(json, jsonTypeToken)
        return Playlist.createFromAllChannels("default", channels)
    }

    private fun loadBuiltInPlaylist(): Playlist {
        val url = getPlaylistUrl()
        if (url.startsWith(ASSET_SCHEME)) {
            runCatching {
                val json = readPlaylistSource(url)
                // Cache it so the background update sees no change and doesn't replace the playlist again.
                playlistFile.writeText(json)
                return createPlaylistFromJson(json)
            }.onFailure { Log.w(TAG, "Cannot load built-in playlist, reason: ${it.message}") }
        }
        return createPlaylistFromJson("[]")
    }

    fun loadPlaylist(): Playlist {
        SettingsManager.resetChannelSourcesIfOrderChanged()
        return try {
            // Built-in lists ship inside the APK, so always read the bundled copy: a cache written
            // by an older version would otherwise hide an updated list for up to a day.
            if (getPlaylistUrl().startsWith(ASSET_SCHEME)) return loadBuiltInPlaylist()
            val json = playlistFile.readText()
            createPlaylistFromJson(json)
        } catch (e: Exception) {
            Log.w(TAG, "Cannot load playlist, reason: ${e.message}")
            setLastUpdate(0L)
            loadBuiltInPlaylist()
        } finally {
            requestUpdatePlaylist()
        }
    }

}