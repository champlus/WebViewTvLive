package com.vasthread.webviewtv.settings

import com.vasthread.webviewtv.misc.preference
import com.vasthread.webviewtv.playlist.PlaylistManager
import java.util.UUID

object SettingsManager {

    private const val KEY_WEB_VIEW_TOUCHABLE = "web_view_touchable"
    private const val KEY_MAX_LOADING_TIME = "max_loading_time"
    private const val KEY_UUID = "uuid"
    private const val KEY_VIDEO_QUALITY = "video_quality"
    private const val KEY_SOURCE_ORDER_VERSION = "source_order_version"
    private const val SOURCE_ORDER_VERSION = 2
    private const val SOURCE_INDEX_PREFIX = "source_index["

    const val VIDEO_QUALITY_HIGHEST = 0

    var onVideoQualityChanged: (() -> Unit)? = null

    fun getPlaylistNames(): Array<String> {
        return PlaylistManager.getBuiltInPlaylists().map { it.first }.toTypedArray()
    }

    fun getSelectedPlaylistPosition(): Int {
        val playlistUrl = PlaylistManager.getPlaylistUrl()
        return PlaylistManager.getBuiltInPlaylists()
            .indexOfFirst { it.second == playlistUrl }
            .coerceAtLeast(0)
    }

    fun setSelectedPlaylistPosition(position: Int) {
        val builtInPlaylists = PlaylistManager.getBuiltInPlaylists()
        val entry = builtInPlaylists.getOrNull(position) ?: return
        PlaylistManager.setPlaylistUrl(entry.second)
    }

    fun setWebViewTouchable(touchable: Boolean) {
        preference.edit().putBoolean(KEY_WEB_VIEW_TOUCHABLE, touchable).apply()
    }

    fun isWebViewTouchable(): Boolean {
        return preference.getBoolean(KEY_WEB_VIEW_TOUCHABLE, false)
    }

    fun setMaxLoadingTime(second: Int) {
        preference.edit().putInt(KEY_MAX_LOADING_TIME, second).apply()
    }

    fun getMaxLoadingTime(): Int {
        return preference.getInt(KEY_MAX_LOADING_TIME, 15)
    }

    /** 0 = highest, 1 = medium, 2 = lowest. */
    fun getVideoQuality(): Int {
        return preference.getInt(KEY_VIDEO_QUALITY, VIDEO_QUALITY_HIGHEST)
    }

    fun setVideoQuality(quality: Int) {
        if (quality == getVideoQuality()) return
        preference.edit().putInt(KEY_VIDEO_QUALITY, quality).apply()
        onVideoQualityChanged?.invoke()
    }

    /**
     * The built-in lists now put yangshipin.cn (1080P) first, so saved per-channel source indexes
     * from older versions point at the wrong source. Clear them once so every channel starts on source 1.
     */
    fun resetChannelSourcesIfOrderChanged() {
        if (preference.getInt(KEY_SOURCE_ORDER_VERSION, 0) >= SOURCE_ORDER_VERSION) return
        val editor = preference.edit()
        preference.all.keys.filter { it.startsWith(SOURCE_INDEX_PREFIX) }.forEach { editor.remove(it) }
        editor.putInt(KEY_SOURCE_ORDER_VERSION, SOURCE_ORDER_VERSION).apply()
    }

    private fun lastSourceIndexKey(channelName: String) = "$SOURCE_INDEX_PREFIX$channelName]"

    fun setChannelLastSourceIndex(channelName: String, index: Int) {
        preference.edit().putInt(lastSourceIndexKey(channelName), index).apply()
    }

    fun getChannelLastSourceIndex(channelName: String): Int {
        return preference.getInt(lastSourceIndexKey(channelName), 0)
    }

    fun getUserId(): String {
        var uuid = preference.getString(KEY_UUID, null)
        if (uuid.isNullOrBlank()) {
            uuid = UUID.randomUUID().toString()
            preference.edit().putString(KEY_UUID, uuid).apply()
        }
        return uuid
    }
}