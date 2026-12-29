package io.github.frantica.paneui.catalog.gallery

import java.awt.image.BufferedImage
import java.awt.image.IndexColorModel
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageTypeSpecifier
import javax.imageio.metadata.IIOMetadataNode

/** Writes looping GIFs with one palette for all frames, chosen by median cut. */
internal object Gif {
    private const val Exact = 32

    fun write(file: File, frames: List<IntArray>, width: Int, height: Int, frameMillis: Int) {
        // Runs of the same frame become one longer frame.
        val runs = mutableListOf<Pair<IntArray, Int>>()
        for (frame in frames) {
            val last = runs.lastOrNull()
            if (last != null && last.first.contentEquals(frame)) runs[runs.lastIndex] = last.first to last.second + frameMillis
            else runs += frame to frameMillis
        }
        val palette = palette(frames)
        val model = IndexColorModel(8, palette.size, IntArray(palette.size) { palette[it] or (0xFF shl 24) }, 0, false, -1, java.awt.image.DataBuffer.TYPE_BYTE)
        val nearest = HashMap<Int, Int>()
        fun index(color: Int): Int = nearest.getOrPut(color and 0xFFFFFF) {
            var best = 0
            var bestDistance = Int.MAX_VALUE
            val r = color shr 16 and 0xFF
            val g = color shr 8 and 0xFF
            val b = color and 0xFF
            for (i in palette.indices) {
                val p = palette[i]
                val dr = r - (p shr 16 and 0xFF)
                val dg = g - (p shr 8 and 0xFF)
                val db = b - (p and 0xFF)
                val d = 3 * dr * dr + 4 * dg * dg + 2 * db * db
                if (d < bestDistance) {
                    bestDistance = d
                    best = i
                }
            }
            best
        }

        val writer = ImageIO.getImageWritersByFormatName("gif").next()
        file.delete()
        ImageIO.createImageOutputStream(file).use { stream ->
            writer.output = stream
            writer.prepareWriteSequence(null)
            runs.forEachIndexed { n, (pixels, millis) ->
                val image = BufferedImage(width, height, BufferedImage.TYPE_BYTE_INDEXED, model)
                val raster = image.raster
                val row = IntArray(width)
                for (y in 0 until height) {
                    for (x in 0 until width) row[x] = index(pixels[y * width + x])
                    raster.setPixels(0, y, width, 1, row)
                }
                val param = writer.defaultWriteParam
                val metadata = writer.getDefaultImageMetadata(ImageTypeSpecifier(image), param)
                val format = metadata.nativeMetadataFormatName
                val root = metadata.getAsTree(format) as IIOMetadataNode
                root.child("GraphicControlExtension").apply {
                    setAttribute("disposalMethod", "none")
                    setAttribute("userInputFlag", "FALSE")
                    setAttribute("transparentColorFlag", "FALSE")
                    setAttribute("delayTime", (millis / 10).toString())
                    setAttribute("transparentColorIndex", "0")
                }
                if (n == 0) {
                    val loop = IIOMetadataNode("ApplicationExtension").apply {
                        setAttribute("applicationID", "NETSCAPE")
                        setAttribute("authenticationCode", "2.0")
                        userObject = byteArrayOf(1, 0, 0)
                    }
                    root.child("ApplicationExtensions").appendChild(loop)
                }
                metadata.setFromTree(format, root)
                writer.writeToSequence(IIOImage(image, null, metadata), param)
            }
            writer.endWriteSequence()
        }
        writer.dispose()
    }

    private fun IIOMetadataNode.child(name: String): IIOMetadataNode {
        for (i in 0 until length) if (item(i).nodeName == name) return item(i) as IIOMetadataNode
        return IIOMetadataNode(name).also { appendChild(it) }
    }

    /** Up to 256 colours that cover every frame. */
    private fun palette(frames: List<IntArray>): IntArray {
        val counts = HashMap<Int, Int>()
        for (frame in frames) for (c in frame) counts.merge(c and 0xFFFFFF, 1, Int::plus)
        if (counts.size <= 256) return counts.keys.toIntArray()
        // The most common colours, such as the page and surfaces, keep their exact values; the rest share
        // what is left by median cut.
        val exact = counts.entries.sortedByDescending { it.value }.take(Exact).map { it.key }
        val kept = exact.toSet()
        val colors = counts.keys.filter { it !in kept }.toIntArray()
        val weights = IntArray(colors.size) { counts.getValue(colors[it]) }
        var boxes = listOf(colors.indices.toList())
        while (boxes.size < 256 - Exact) {
            // Split the box with the widest weighted spread.
            val (index, channel) = boxes.withIndex()
                .filter { it.value.size > 1 }
                .maxByOrNull { spread(it.value, colors, weights).first }
                ?.let { it.index to spread(it.value, colors, weights).second } ?: break
            val box = boxes[index].sortedBy { colors[it] shr channel and 0xFF }
            val total = box.sumOf { weights[it].toLong() }
            var acc = 0L
            var cut = 1
            for ((i, c) in box.withIndex()) {
                acc += weights[c]
                if (acc * 2 >= total) {
                    cut = (i + 1).coerceIn(1, box.size - 1)
                    break
                }
            }
            boxes = boxes.toMutableList().apply {
                removeAt(index)
                add(box.subList(0, cut))
                add(box.subList(cut, box.size))
            }
        }
        return exact.toIntArray() + IntArray(boxes.size) { b ->
            var r = 0L
            var g = 0L
            var bl = 0L
            var w = 0L
            for (i in boxes[b]) {
                val c = colors[i]
                val k = weights[i].toLong()
                r += (c shr 16 and 0xFF) * k
                g += (c shr 8 and 0xFF) * k
                bl += (c and 0xFF) * k
                w += k
            }
            ((r / w).toInt() shl 16) or ((g / w).toInt() shl 8) or (bl / w).toInt()
        }
    }

    /** The spread of a box, its range times the log of its weight, and the channel shift it is widest in. */
    private fun spread(box: List<Int>, colors: IntArray, weights: IntArray): Pair<Double, Int> {
        var best = -1.0
        var channel = 16
        val weight = box.sumOf { weights[it].toLong() }
        for (shift in intArrayOf(16, 8, 0)) {
            var lo = 255
            var hi = 0
            for (i in box) {
                val v = colors[i] shr shift and 0xFF
                if (v < lo) lo = v
                if (v > hi) hi = v
            }
            val s = (hi - lo) * Math.log(weight.toDouble() + 1)
            if (s > best) {
                best = s
                channel = shift
            }
        }
        return best to channel
    }
}
