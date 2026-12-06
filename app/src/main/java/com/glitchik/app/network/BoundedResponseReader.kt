package com.glitchik.app.network

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Reads an untrusted HTTP response as UTF-8 without allowing it to exhaust app memory.
 * The byte limit is enforced while streaming; Content-Length is never trusted.
 */
internal fun InputStream.readUtf8Limited(maxBytes: Int): String {
    require(maxBytes > 0) { "maxBytes must be positive" }

    val output = ByteArrayOutputStream(minOf(maxBytes, INITIAL_BUFFER_BYTES))
    val buffer = ByteArray(minOf(READ_BUFFER_BYTES, maxBytes))
    var totalBytes = 0L

    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count == 0) {
            val nextByte = read()
            if (nextByte < 0) break
            totalBytes += 1L
            if (totalBytes > maxBytes.toLong()) {
                throw IOException("HTTP response exceeds the $maxBytes-byte limit")
            }
            output.write(nextByte)
            continue
        }

        totalBytes += count.toLong()
        if (totalBytes > maxBytes.toLong()) {
            throw IOException("HTTP response exceeds the $maxBytes-byte limit")
        }
        output.write(buffer, 0, count)
    }

    return output.toString(Charsets.UTF_8.name())
}

private const val INITIAL_BUFFER_BYTES = 8 * 1024
private const val READ_BUFFER_BYTES = 8 * 1024
