package com.vasthread.webviewtv.playlist

import com.vasthread.webviewtv.playlist.Playlist.Companion.firstChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistAndChannelTest {

    @Test
    fun channel_equalsAndHashCode_consistentByNameAndGroup() {
        val c1 = Channel("CCTV-1", "央视", listOf("https://a.example.com"))
        val c2 = Channel("CCTV-1", "央视", listOf("https://b.example.com"))
        val c3 = Channel("CCTV-2", "央视", listOf("https://a.example.com"))

        assertEquals(c1, c2)
        assertEquals(c1.hashCode(), c2.hashCode())
        assertNotEquals(c1, c3)
    }

    @Test
    fun playlist_createFromAllChannels_groupsPreservingOrder() {
        val channels = listOf(
            Channel("CCTV-1", "央视", listOf("https://1")),
            Channel("湖南卫视", "卫视", listOf("https://2")),
            Channel("CCTV-2", "央视", listOf("https://3")),
        )
        val playlist = Playlist.createFromAllChannels("default", channels)

        assertEquals(2, playlist.groups.size)
        assertEquals("央视", playlist.groups[0].name)
        assertEquals(listOf("CCTV-1", "CCTV-2"), playlist.groups[0].channels.map { it.name })
        assertEquals("卫视", playlist.groups[1].name)
        assertEquals(3, playlist.getAllChannels().size)
    }

    @Test
    fun playlist_firstChannel_handlesNullAndEmpty() {
        val nullPlaylist: Playlist? = null
        assertNull(nullPlaylist.firstChannel())
        assertNull(Playlist("empty").firstChannel())
        assertNull(Playlist("emptyGroup", mutableListOf(ChannelGroup("G1"))).firstChannel())

        val ch = Channel("CCTV-1", "央视", listOf("https://1"))
        val playlist = Playlist.createFromAllChannels("test", listOf(ch))
        assertEquals(ch, playlist.firstChannel())
    }

    @Test
    fun playlist_indexOf_matchesRebuiltChannelInstance() {
        val playlist = Playlist.createFromAllChannels(
            "test",
            listOf(
                Channel("CCTV-1", "央视", listOf("https://1")),
                Channel("CCTV-2", "央视", listOf("https://2")),
                Channel("广东卫视", "卫视", listOf("https://3")),
            )
        )
        val freshCopy = Channel("CCTV-2", "央视", listOf("https://2-new"))
        assertEquals(Pair(0, 1), playlist.indexOf(freshCopy))
        assertNull(playlist.indexOf(Channel("不存在", "央视", emptyList())))
    }
}
