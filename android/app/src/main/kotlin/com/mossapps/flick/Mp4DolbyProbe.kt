package com.mossapps.flick

import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * Reads MP4/M4A boxes to tell whether an audio track is AC-3 or E-AC-3.
 * The file extension cannot show this, and only the box headers are read.
 */
object Mp4DolbyProbe {
    private val containers = setOf("moov", "trak", "mdia", "minf", "stbl")

    fun isDolby(channel: FileChannel): Boolean = scan(channel, 0L, channel.size(), 0)

    private fun read(channel: FileChannel, position: Long, length: Int): ByteBuffer? {
        val buffer = ByteBuffer.allocate(length)
        var at = position
        while (buffer.hasRemaining()) {
            val n = channel.read(buffer, at)
            if (n <= 0) return null
            at += n
        }
        buffer.flip()
        return buffer
    }

    private fun name(value: Int): String =
        String(ByteBuffer.allocate(4).putInt(value).array(), Charsets.ISO_8859_1)

    private fun scan(channel: FileChannel, start: Long, end: Long, depth: Int): Boolean {
        var position = start
        var boxes = 0
        while (position + 8 <= end && boxes++ < 4096) {
            val header = read(channel, position, 8) ?: return false
            var size = header.int.toLong() and 0xffffffffL
            val type = name(header.int)
            var headerSize = 8L
            if (size == 1L) {
                size = (read(channel, position + 8, 8) ?: return false).long
                headerSize = 16L
            } else if (size == 0L) {
                size = end - position
            }
            if (size < headerSize || size > end - position) return false
            val body = position + headerSize
            val next = position + size
            if (type in containers && depth < 8) {
                if (scan(channel, body, next, depth + 1)) return true
            } else if (type == "stsd") {
                // version/flags (4), entry count (4), then the sample entries.
                var entry = body + 8
                var count = 0
                while (entry + 8 <= next && count++ < 16) {
                    val e = read(channel, entry, 8) ?: return false
                    val entrySize = e.int.toLong() and 0xffffffffL
                    val codec = name(e.int)
                    if (codec == "ac-3" || codec == "ec-3") return true
                    if (entrySize < 8) break
                    entry += entrySize
                }
            }
            position = next
        }
        return false
    }
}
