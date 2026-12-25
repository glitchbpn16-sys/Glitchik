package com.glitchik.app.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class Id3TaggerTest {
    private fun fakeMp3(size: Int = 64): ByteArray {
        val data = ByteArray(size)
        data[0] = 0xFF.toByte()
        data[1] = 0xFB.toByte()
        for (i in 2 until size) data[i] = 0x55
        return data
    }

    private fun syncsafeSize(tagged: ByteArray): Int =
        ((tagged[6].toInt() and 0x7F) shl 21) or
            ((tagged[7].toInt() and 0x7F) shl 14) or
            ((tagged[8].toInt() and 0x7F) shl 7) or
            (tagged[9].toInt() and 0x7F)

    @Test
    fun tagsMp3WithHeaderFramesAndAudioIntact() {
        val audio = fakeMp3()
        val tagged = Id3Tagger.tagMp3(audio, "Дождь", "Три дня дождя", "Альбом", byteArrayOf(1, 2, 3))

        assertEquals('I'.code.toByte(), tagged[0])
        assertEquals('D'.code.toByte(), tagged[1])
        assertEquals('3'.code.toByte(), tagged[2])
        assertEquals(3, tagged[3].toInt())
        assertEquals(tagged.size - 10 - audio.size, syncsafeSize(tagged))
        assertArrayEquals(audio, tagged.copyOfRange(tagged.size - audio.size, tagged.size))
        assertTrue(tagged.toString(Charsets.UTF_8).contains("Дождь"))
        assertTrue(Id3Tagger.hasId3Tag(tagged))
    }

    @Test
    fun alreadyTaggedAndNonMp3AreUnchanged() {
        val audio = fakeMp3()
        val tagged = Id3Tagger.tagMp3(audio, "T", "A")
        assertArrayEquals(tagged, Id3Tagger.tagMp3(tagged, "Другой", "Кто-то"))

        val flacLike = byteArrayOf(0x66, 0x4C, 0x61, 0x43, 0x00, 0x01) // "fLaC"
        assertArrayEquals(flacLike, Id3Tagger.tagMp3(flacLike, "T", "A"))
        assertArrayEquals(ByteArray(0), Id3Tagger.tagMp3(ByteArray(0), "T", "A"))
    }

    @Test
    fun textFrameUsesBigEndianSizeAndUtf8() {
        val frame = Id3Tagger.textFrame("TIT2", "AB")
        assertEquals("TIT2", frame.copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertEquals(3, frame[7].toInt()) // payload: encoding byte + "AB"
        assertEquals(3, frame[10].toInt()) // UTF-8 encoding marker
        assertEquals("AB", frame.copyOfRange(11, 13).toString(Charsets.UTF_8))
    }

    @Test
    fun syncsafeHeaderHandlesLargeArtwork() {
        val bigArt = ByteArray(5_000) { 0x11 }
        val tagged = Id3Tagger.tagMp3(fakeMp3(16), "Заголовок", "Артист", null, bigArt)
        assertEquals(tagged.size - 10 - 16, syncsafeSize(tagged))
    }
}
