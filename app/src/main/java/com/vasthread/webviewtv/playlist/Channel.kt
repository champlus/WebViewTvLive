package com.vasthread.webviewtv.playlist

import com.google.gson.annotations.SerializedName
import com.vasthread.webviewtv.settings.SettingsManager

data class Channel @JvmOverloads constructor(
    var name: String = "",
    @SerializedName("group")
    var groupName: String = "",
    var urls: List<String> = emptyList(),
) {

    val url: String
        get() {
            if (urls.isEmpty()) return ""
            var index = SettingsManager.getChannelLastSourceIndex(name)
            if (index >= urls.size || index < 0) index = 0
            return urls[index]
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Channel) return false
        return name == other.name && groupName == other.groupName
    }

    override fun toString(): String {
        return "name=$name, groupName=$groupName, urls=$urls"
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + groupName.hashCode()
        return result
    }
}