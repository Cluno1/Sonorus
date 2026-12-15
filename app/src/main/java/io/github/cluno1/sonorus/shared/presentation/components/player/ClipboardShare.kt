package io.github.cluno1.sonorus.shared.presentation.components.player

import io.github.cluno1.sonorus.features.catalog.data.remote.CatalogEndpoint
import io.github.cluno1.sonorus.features.catalog.domain.CatalogSmartEnrollmentText
import java.security.MessageDigest

/** Only fingerprints may be written to preferences. Never persist a clipboard invitation. */
internal sealed class ClipboardShare(val fingerprint: String) {
    class Invitation(val server: String, val code: String) :
        ClipboardShare(hash("invite\n$server\n$code"))

    class Song(val share: SongShareText, val reference: String?) :
        ClipboardShare(hash("song\n" + share.encode() + "\n" + reference.orEmpty()))

    fun isOutgoing(history: String): Boolean = fingerprint in history.lineSequence()

    fun eventKey(timestamp: Long): String =
        if (this is Song && reference == null) share.eventKey(timestamp) else hash("$timestamp\n$fingerprint")

    companion object {
        // The optional reference follows the hint so older clients can still read the v1 marker.
        private val referencePattern = Regex("""#S[0-9a-f]{16}\b""")

        private fun hash(value: String) =
            MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
                .joinToString("") { "%02x".format(it) }

        fun parse(text: String): ClipboardShare? {
            if (text.length !in 1..CatalogSmartEnrollmentText.MAX_INPUT_LENGTH) return null
            if (CatalogSmartEnrollmentText.TOKEN_PREFIX in text) {
                if ("[Sonorous:1:" in text) return null
                return runCatching {
                    val payload = CatalogSmartEnrollmentText.decodeFromText(text)
                    Invitation(CatalogEndpoint.normalize(payload.serverUrl), payload.inviteCode)
                }.getOrNull()
            }
            val share = SongShareText.parse(text) ?: return null
            return Song(share, referencePattern.find(text.substringAfterLast("[Sonorous:1:"))?.value)
        }

        fun rememberOwn(previous: String, fingerprint: String): String =
            (listOf(fingerprint) + previous.lines().filter { it.isNotBlank() && it != fingerprint })
                .take(128).joinToString("\n")
    }
}
