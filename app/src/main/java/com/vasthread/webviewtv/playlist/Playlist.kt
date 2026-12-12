package com.vasthread.webviewtv.playlist

data class Playlist(
    var title: String = "",
    val groups: MutableList<ChannelGroup> = mutableListOf()
) {

    companion object {
        fun createFromAllChannels(title: String, allChannels: Collection<Channel>?): Playlist {
            val groupMap = LinkedHashMap<String, ChannelGroup>()
            allChannels?.forEach { channel ->
                val channelGroup = groupMap.getOrPut(channel.groupName) { ChannelGroup(channel.groupName) }
                channelGroup.channels.add(channel)
            }
            return Playlist(title, groupMap.values.toMutableList())
        }

        fun Playlist?.firstChannel(): Channel? {
            if (this == null) return null
            return groups.firstOrNull { it.channels.isNotEmpty() }?.channels?.first()
        }
    }

    fun getAllChannels(): List<Channel> {
        return groups.flatMap { it.channels }
    }

    fun indexOf(c: Channel): Pair<Int, Int>? {
        for ((i, group) in groups.withIndex()) {
            if (group.name == c.groupName) {
                val j = group.channels.indexOf(c)
                if (j >= 0) return Pair(i, j)
            }
        }
        return null
    }
}