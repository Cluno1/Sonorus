package io.github.cluno1.sonorus.features.catalog.data.local

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogQueueRecordTest {
    @Test
    fun oldOnlineRowsDoNotRequireDeviceLibraryAccess() {
        val json = """{"entries":[
            {"source":"device","deviceSongId":"SUBSONIC::kuwo:42"},
            {"source":"device","deviceSongId":"17"},
            {"source":"device","deviceSongId":"SUBSONIC::kuwo:42"}
        ],"currentIndex":2,"positionMs":12500}"""
        val record = Gson().fromJson(json, CatalogQueueRecord::class.java)
        assertFalse(record.entries.first().isDevice())
        assertTrue(record.entries[1].isDevice())
        assertEquals("SUBSONIC::kuwo:42", record.entries[record.currentIndex].onlineId())
    }

    @Test
    fun onlineQueueRoundTripKeepsOrderDuplicatesAndRejectsAnEmbeddedUrl() {
        val a = CatalogQueueRecordEntry(source = "online", deviceSongId = "SUBSONIC::kuwo:42", title = "A")
        val b = a.copy(deviceSongId = "SUBSONIC::other:42", title = "B")
        val queue = CatalogQueueRecord(listOf(a, b, a), 2, 12500L)
        val gson = Gson()
        val restored = gson.fromJson(gson.toJson(queue), CatalogQueueRecord::class.java)
        assertEquals(queue, restored)
        assertEquals(listOf("SUBSONIC::kuwo:42", "SUBSONIC::other:42", "SUBSONIC::kuwo:42"),
            restored.entries.map { it.onlineId() })
        assertNull(a.copy(deviceSongId = "SUBSONIC::https://example.org/audio").onlineId())
    }
}
