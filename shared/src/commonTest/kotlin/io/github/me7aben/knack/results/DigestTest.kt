package io.github.me7aben.knack.results

import kotlin.test.Test
import kotlin.test.assertEquals

/** The pure hashes, UUIDs and dates must match the published test vectors on every platform. */
class DigestTest {
    private fun sha1(text: String) = Sha1.digest(text.encodeToByteArray()).toHex()

    @Test
    fun sha1MatchesTheFipsVectors() {
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", sha1(""))
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", sha1("abc"))
        assertEquals(
            "84983e441c3bd26ebaae4aa1f95129e5e54670f1",
            sha1("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
    }

    @Test
    fun sha1HandlesSeveralBlocks() {
        assertEquals("291e9a6c66994949b57ba5e650361e98fc36b1ba", sha1("a".repeat(1_000)))
    }

    @Test
    fun uuid5MatchesRfcExamples() {
        // Reference values from Python's uuid.uuid5.
        assertEquals("886313e1-3b8a-5372-9b90-0c9aee199e5d", Uuid5.of(DNS, "python.org"))
        assertEquals(
            "460958d0-10bd-5dae-abc5-e2a2263eaf08",
            Uuid5.of(Uuid5.NAMESPACE_URL, "https://github.com/Me7aBen/knack/xapi"),
        )
        assertEquals("9ab95ab3-4b35-5d18-a56d-4b270fc5280e", Uuid5.of(Uuid5.NAMESPACE_URL, "https://example.org/ñandú"))
    }

    @Test
    fun isoTimeIsUtcWithMilliseconds() {
        assertEquals("1970-01-01T00:00:00.000Z", IsoTime.utc(0))
        assertEquals("1969-12-31T23:59:59.999Z", IsoTime.utc(-1))
        assertEquals("2000-02-29T00:00:00.123Z", IsoTime.utc(951_782_400_123))
        assertEquals("2099-12-31T23:59:59.999Z", IsoTime.utc(4_102_444_799_999))
        assertEquals("0001-01-01T00:00:00.000Z", IsoTime.utc(-62_135_596_800_000))
    }

    @Test
    fun durationsAreSecondsWithUpToTwoDecimals() {
        assertEquals("PT0S", IsoTime.duration(0))
        assertEquals("PT21S", IsoTime.duration(21_000))
        assertEquals("PT7.25S", IsoTime.duration(7_250))
        assertEquals("PT7.5S", IsoTime.duration(7_500))
        assertEquals("PT90.05S", IsoTime.duration(90_059))
    }

    private companion object {
        const val DNS = "6ba7b810-9dad-11d1-80b4-00c04fd430c8"
    }
}
