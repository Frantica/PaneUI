package io.github.frantica.paneui.catalog.gallery

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32
import javax.imageio.ImageIO

/**
 * Writes looping animated PNGs in full colour. After the first frame each frame stores only the
 * rectangle that changed, and a frame that repeats the last one only lengthens it.
 */
internal object Apng {
    fun write(file: File, frames: List<IntArray>, width: Int, height: Int, frameMillis: Int) {
        // Runs of equal frames become one longer frame.
        val kept = mutableListOf<IntArray>()
        val lengths = mutableListOf<Int>()
        for (frame in frames) {
            if (kept.isNotEmpty() && kept.last().contentEquals(frame)) lengths[lengths.size - 1] += frameMillis
            else { kept += frame; lengths += frameMillis }
        }
        val out = ByteArrayOutputStream()
        val png = DataOutputStream(out)
        png.write(byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10))
        var sequence = 0
        kept.forEachIndexed { index, frame ->
            val box = if (index == 0) intArrayOf(0, 0, width, height) else changed(kept[index - 1], frame, width, height)
            val (x, y, w, h) = box.toList()
            val chunks = encode(frame, width, x, y, w, h)
            if (index == 0) {
                png.chunk("IHDR", chunks.getValue("IHDR"))
                png.chunk("acTL", ints(kept.size, 0))
            }
            png.chunk("fcTL", control(sequence++, w, h, x, y, lengths[index]))
            val data = chunks.getValue("IDAT")
            if (index == 0) png.chunk("IDAT", data) else png.chunk("fdAT", ints(sequence++) + data)
        }
        png.chunk("IEND", ByteArray(0))
        file.writeBytes(out.toByteArray())
    }

    /** The smallest rectangle holding every pixel that differs, at least one pixel. */
    private fun changed(before: IntArray, after: IntArray, width: Int, height: Int): IntArray {
        var left = width; var top = height; var right = -1; var bottom = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (before[row + x] != after[row + x]) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    bottom = y
                }
            }
        }
        if (right < 0) return intArrayOf(0, 0, 1, 1)
        return intArrayOf(left, top, right - left + 1, bottom - top + 1)
    }

    /** The PNG chunks ImageIO writes for one rectangle of [frame]; its image data is reused as-is. */
    private fun encode(frame: IntArray, width: Int, x: Int, y: Int, w: Int, h: Int): Map<String, ByteArray> {
        val image = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        for (row in 0 until h) image.setRGB(0, row, w, 1, frame, (y + row) * width + x, width)
        val bytes = ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
        val chunks = mutableMapOf<String, ByteArray>()
        var at = 8
        while (at < bytes.size) {
            val length = ((bytes[at].toInt() and 255) shl 24) or ((bytes[at + 1].toInt() and 255) shl 16) or
                ((bytes[at + 2].toInt() and 255) shl 8) or (bytes[at + 3].toInt() and 255)
            val type = String(bytes, at + 4, 4, Charsets.US_ASCII)
            val data = bytes.copyOfRange(at + 8, at + 8 + length)
            chunks[type] = (chunks[type] ?: ByteArray(0)) + data
            at += 12 + length
        }
        return chunks
    }

    private fun control(sequence: Int, w: Int, h: Int, x: Int, y: Int, millis: Int): ByteArray {
        val delay = ByteArray(4)
        delay[0] = (millis shr 8).toByte(); delay[1] = millis.toByte()
        delay[2] = (1000 shr 8).toByte(); delay[3] = 1000.toByte()
        // Dispose: leave the frame; blend: replace the rectangle.
        return ints(sequence, w, h, x, y) + delay + byteArrayOf(0, 0)
    }

    private fun ints(vararg values: Int): ByteArray =
        ByteArray(values.size * 4) { (values[it / 4] shr (24 - 8 * (it % 4))).toByte() }

    private fun DataOutputStream.chunk(type: String, data: ByteArray) {
        val name = type.toByteArray(Charsets.US_ASCII)
        writeInt(data.size)
        write(name)
        write(data)
        writeInt(CRC32().apply { update(name); update(data) }.value.toInt())
    }
}
