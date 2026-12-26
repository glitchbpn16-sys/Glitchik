package com.glitchik.app.download

/**
 * Minimal ID3v2.3 writer for downloaded MP3 files.
 *
 * Prepends TIT2 (title), TPE1 (artist), TALB (album) and APIC (cover art)
 * frames to MP3 bytes that do not already carry an ID3 tag. Files that
 * already have a tag, or are not MP3 at all, are returned unchanged — the
 * downloader checks the first bytes, so AAC/FLAC/OPUS stay untouched.
 *
 * Text frames use encoding byte 3 (UTF-8), which every modern player
 * (including Android's MediaMetadataRetriever) reads correctly.
 */
object Id3Tagger {

    fun looksLikeMp3(data: ByteArray): Boolean {
        if (data.size >= 3 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()) {
            return true
        }
        // MPEG audio frame sync: 11 bits set across the first two bytes.
        return data.size >= 2 && data[0] == 0xFF.toByte() && (data[1].toInt() and 0xE0) == 0xE0
    }

    fun hasId3Tag(data: ByteArray): Boolean =
        data.size >= 3 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()

    fun tagMp3(
        audio: ByteArray,
        title: String,
        artist: String,
        album: String? = null,
        artwork: ByteArray? = null
    ): ByteArray {
        if (audio.isEmpty() || hasId3Tag(audio) || !looksLikeMp3(audio)) return audio

        val frames = mutableListOf<ByteArray>()
        if (title.isNotBlank()) frames += textFrame("TIT2", title)
        if (artist.isNotBlank()) frames += textFrame("TPE1", artist)
        if (!album.isNullOrBlank()) frames += textFrame("TALB", album)
        if (artwork != null && artwork.isNotEmpty()) frames += pictureFrame(artwork)

        var bodySize = 0
        frames.forEach { bodySize += it.size }
        val header = ByteArray(10)
        header[0] = 'I'.code.toByte()
        header[1] = 'D'.code.toByte()
        header[2] = '3'.code.toByte()
        header[3] = 3 // ID3v2.3
        header[4] = 0
        header[5] = 0 // no flags
        writeSyncsafe(header, 6, bodySize)

        val tagged = ByteArray(header.size + bodySize + audio.size)
        System.arraycopy(header, 0, tagged, 0, header.size)
        var offset = header.size
        for (frame in frames) {
            System.arraycopy(frame, 0, tagged, offset, frame.size)
            offset += frame.size
        }
        System.arraycopy(audio, 0, tagged, offset, audio.size)
        return tagged
    }

    fun textFrame(id: String, text: String): ByteArray {
        require(id.length == 4) { "ID3 frame id must be 4 characters." }
        val textBytes = text.toByteArray(Charsets.UTF_8)
        val payload = ByteArray(1 + textBytes.size)
        payload[0] = 3 // UTF-8
        System.arraycopy(textBytes, 0, payload, 1, textBytes.size)
        return frame(id, payload)
    }

    fun pictureFrame(jpegBytes: ByteArray, mimeType: String = "image/jpeg"): ByteArray {
        val mimeBytes = mimeType.toByteArray(Charsets.US_ASCII)
        // encoding(1) + mime + 0x00 + picture type 0x03 (cover front) + description 0x00 + data
        val payload = ByteArray(1 + mimeBytes.size + 1 + 1 + 1 + jpegBytes.size)
        payload[0] = 3 // UTF-8 description encoding
        System.arraycopy(mimeBytes, 0, payload, 1, mimeBytes.size)
        payload[1 + mimeBytes.size] = 0
        payload[2 + mimeBytes.size] = 3
        payload[3 + mimeBytes.size] = 0
        System.arraycopy(jpegBytes, 0, payload, 4 + mimeBytes.size, jpegBytes.size)
        return frame("APIC", payload)
    }

    private fun frame(id: String, payload: ByteArray): ByteArray {
        val out = ByteArray(10 + payload.size)
        for (i in 0..3) out[i] = id[i].code.toByte()
        // ID3v2.3 frame sizes are plain big-endian ints (not syncsafe).
        out[4] = (payload.size ushr 24).toByte()
        out[5] = (payload.size ushr 16).toByte()
        out[6] = (payload.size ushr 8).toByte()
        out[7] = payload.size.toByte()
        out[8] = 0
        out[9] = 0
        System.arraycopy(payload, 0, out, 10, payload.size)
        return out
    }

    private fun writeSyncsafe(target: ByteArray, offset: Int, size: Int) {
        target[offset] = (size ushr 21 and 0x7F).toByte()
        target[offset + 1] = (size ushr 14 and 0x7F).toByte()
        target[offset + 2] = (size ushr 7 and 0x7F).toByte()
        target[offset + 3] = (size and 0x7F).toByte()
    }
}
