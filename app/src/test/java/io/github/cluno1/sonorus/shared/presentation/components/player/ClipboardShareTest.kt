package io.github.cluno1.sonorus.shared.presentation.components.player

import io.github.cluno1.sonorus.features.catalog.domain.CatalogSmartEnrollmentText
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardShareTest {
    private val server = "https://music.sonorous.icu"
    private val code = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(24) { it.toByte() })
    private val song = SongShareText("SUBSONIC::netease:12345", "春雨", "歌手")

    @Test fun invitationIsLocalOnlyForTheClientThatSharedIt() {
        val token = CatalogSmartEnrollmentText.encode(server, code)
        assertEquals(103, token.length)
        val copy = ClipboardShare.parse("复制整段，打开 Sonorous。$token") as ClipboardShare.Invitation
        assertEquals(server, copy.server)
        assertEquals(code, copy.code)
        val sent = ClipboardShare.rememberOwn("", copy.fingerprint)
        assertFalse(sent.contains(code))
        assertFalse(sent.contains(token))
        val forwarded = requireNotNull(ClipboardShare.parse("聊天转发\n$token"))
        assertTrue(forwarded.isOutgoing(sent))
        assertFalse(forwarded.isOutgoing(""))
        val encodedAgain = CatalogSmartEnrollmentText.encode(server, code)
        assertEquals(copy.fingerprint, ClipboardShare.parse(encodedAgain)?.fingerprint)
        assertEquals(copy.eventKey(17), forwarded.eventKey(17))
        assertNotEquals(copy.eventKey(17), forwarded.eventKey(18))
    }

    @Test fun anotherSenderSharingTheSameSongStillPrompts() {
        val original = song.encode()
        val first = "$original\n复制整段 #S0123456789abcdef"
        val second = "$original\n复制整段 #Sfedcba9876543210"
        val own = requireNotNull(ClipboardShare.parse(first))
        val other = requireNotNull(ClipboardShare.parse(second))
        val history = ClipboardShare.rememberOwn("", own.fingerprint)
        assertTrue(ClipboardShare.parse("转发\n$first")!!.isOutgoing(history))
        assertFalse(other.isOutgoing(history))
        assertNotEquals(own.eventKey(0), other.eventKey(0))
        assertEquals(song, SongShareText.parse(first))
        assertEquals(song.eventKey(12), ClipboardShare.parse(original)?.eventKey(12))
    }

    @Test fun rejectMixedMalformedAndMultipleInvitations() {
        val token = CatalogSmartEnrollmentText.encode(server, code)
        assertNull(ClipboardShare.parse("普通剪贴板"))
        assertNull(ClipboardShare.parse("S1A.bad"))
        assertNull(ClipboardShare.parse("$token\n$token"))
        assertNull(ClipboardShare.parse(song.encode() + "\n" + token))
        assertNull(ClipboardShare.parse("a".repeat(4096) + token))
    }

    @Test fun historyIsBoundedAndKeepsRecentDistinctShares() {
        var history = ""
        repeat(140) { history = ClipboardShare.rememberOwn(history, it.toString()) }
        history = ClipboardShare.rememberOwn(history, "20")
        assertEquals(128, history.lines().distinct().size)
        assertEquals("20", history.lines().first())
        assertFalse("0" in history.lines())
    }
}
