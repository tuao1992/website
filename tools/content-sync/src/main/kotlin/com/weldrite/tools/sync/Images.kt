package com.weldrite.tools.sync

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/** Scales site images down for bundling and encodes them as JPEG or PNG. */
object Images {

    fun decode(bytes: ByteArray): BufferedImage =
        ImageIO.read(ByteArrayInputStream(bytes)) ?: throw IllegalArgumentException("not a readable image")

    /** Scales [source] to at most [maxWidth] pixels wide, halving first for a sharper result. */
    fun scaleToWidth(source: BufferedImage, maxWidth: Int): BufferedImage {
        var current = draw(source, source.width, source.height)
        if (current.width <= maxWidth) return current
        val targetHeight = (current.height.toLong() * maxWidth / current.width).toInt().coerceAtLeast(1)
        while (current.width / 2 >= maxWidth) {
            current = draw(current, current.width / 2, (current.height / 2).coerceAtLeast(1))
        }
        return if (current.width == maxWidth) current else draw(current, maxWidth, targetHeight)
    }

    /** Writes [image] as an asset, choosing the format from the file extension. */
    fun write(image: BufferedImage, file: File) {
        file.parentFile.mkdirs()
        when (file.extension.lowercase()) {
            "jpg", "jpeg" -> writeJpeg(image, file)
            "png" -> check(ImageIO.write(image, "png", file)) { "no PNG writer" }
            else -> throw IllegalArgumentException("unsupported image type: ${file.name}")
        }
    }

    private fun writeJpeg(image: BufferedImage, file: File, quality: Float = 0.86f) {
        // JPEG has no alpha: flatten transparent product cut-outs onto white, like the site.
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply {
            color = Color.WHITE
            fillRect(0, 0, image.width, image.height)
            drawImage(image, 0, 0, null)
            dispose()
        }
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        val params = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = quality
        }
        ImageIO.createImageOutputStream(file).use { out ->
            writer.output = out
            writer.write(null, IIOImage(rgb, null, null), params)
        }
        writer.dispose()
    }

    private fun draw(source: BufferedImage, width: Int, height: Int): BufferedImage {
        val target = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        target.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            drawImage(source, 0, 0, width, height, null)
            dispose()
        }
        return target
    }
}
