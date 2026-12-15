package io.github.cluno1.sonorus.shared.presentation.components.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongShareTextTest {
    private val online = "SUBSONIC::netease:12345"

    @Test fun chatTextRoundTripsWithUnicodeAndLineBreaks() {
        val share = requireNotNull(SongShareText.create(online, "春\n雨", "歌手 🎵", 0))
        val message = "推荐给你\r\n" + share.encode().replace("\n", "\r\n") + "\r\n复制后打开 Sonorous"
        assertEquals(SongShareText(online, "春 雨", "歌手 🎵"), SongShareText.parse(message))
    }

    @Test fun catalogUsesOnlyStableRendition() {
        val id = "rhythm-catalog:rendition:2b0ab826-b782-4fb6-a60e-07b2a45b5aa2"
        val share = requireNotNull(SongShareText.create("$id:asset:other", "曲", "人", 10))
        assertFalse(share.encode().contains("asset"))
        assertEquals(id, SongShareText.parse(share.encode())?.id)
    }

    @Test fun localIdentityRequiresSameMetadataAndDuration() {
        val share = requireNotNull(SongShareText.create("456789", "曲", "人", 9000))
        assertFalse(share.encode().contains("456789"))
        assertTrue(share.matchesLocal("曲", "人", 9000))
        assertFalse(share.matchesLocal("曲", "人", 9100))
        assertFalse(share.matchesLocal("曲", "其他", 9000))
    }

    @Test fun onlyNewCopyEventsPromptAgain() {
        val share = SongShareText(online, "曲", "人")
        val parsed = requireNotNull(SongShareText.parse(share.encode()))
        assertEquals(share.eventKey(123), parsed.eventKey(123))
        assertNotEquals(share.eventKey(123), parsed.eventKey(124))
        assertNotEquals(share.eventKey(0), share.copy(id = "local:1").eventKey(0))
    }

    @Test fun ignoreUnrecognizedAmbiguousAndUnsafeInput() {
        val message = SongShareText(online, "曲", "人").encode()
        assertNull(SongShareText.parse("分享歌曲"))
        assertNull(SongShareText.parse(message.replace(":1:", ":2:")))
        assertNull(SongShareText.parse("$message\n$message"))
        assertNull(SongShareText.parse(message + "a".repeat(4096)))
        for (id in listOf("https://example.org", "SUBSONIC::source:../a", "rhythm-catalog:rendition:bad", "local:-2")) {
            assertNull(SongShareText.parse(message.replace(online, id)))
        }
    }
}
