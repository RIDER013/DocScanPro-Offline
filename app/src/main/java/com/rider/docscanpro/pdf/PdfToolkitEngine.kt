package com.rider.docscanpro.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object PdfToolkitEngine {
    fun initialize(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    fun createFromImages(images: List<File>, output: File) {
        require(images.isNotEmpty()) { "Select at least one image" }
        PDDocument().use { document ->
            images.forEach { file ->
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    ?: throw IllegalArgumentException("Unable to read image: ${file.name}")
                try {
                    val page = PDPage(PDRectangle(bitmap.width.toFloat(), bitmap.height.toFloat()))
                    document.addPage(page)
                    val image = LosslessFactory.createFromImage(document, bitmap)
                    PDPageContentStream(document, page).use { stream ->
                        stream.drawImage(image, 0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
                    }
                } finally {
                    bitmap.recycle()
                }
            }
            document.save(output)
        }
    }

    fun merge(inputs: List<File>, output: File) {
        require(inputs.size >= 2) { "Select at least two PDFs to merge" }
        PDDocument().use { target ->
            inputs.forEach { input ->
                PDDocument.load(input).use { source ->
                    for (pageIndex in 0 until source.numberOfPages) {
                        target.importPage(source.getPage(pageIndex))
                    }
                }
            }
            require(target.numberOfPages > 0) { "No pages found in selected PDFs" }
            target.save(output)
        }
    }

    fun reorder(input: File, requestedOrder: List<Int>, output: File) {
        PDDocument.load(input).use { source ->
            val order = PdfToolkitRules.normalizedOrder(source.numberOfPages, requestedOrder)
            PDDocument().use { target ->
                order.forEach { target.importPage(source.getPage(it)) }
                target.save(output)
            }
        }
    }

    fun removePage(input: File, pageIndex: Int, output: File) {
        PDDocument.load(input).use { document ->
            val keep = PdfToolkitRules.pagesExcept(document.numberOfPages, pageIndex)
            PDDocument().use { target ->
                keep.forEach { target.importPage(document.getPage(it)) }
                target.save(output)
            }
        }
    }

    fun rotateAll(input: File, degrees: Int, output: File) {
        require(degrees % 90 == 0) { "Rotation must be a multiple of 90 degrees" }
        PDDocument.load(input).use { document ->
            for (index in 0 until document.numberOfPages) {
                val page = document.getPage(index)
                page.rotation = ((page.rotation + degrees) % 360 + 360) % 360
            }
            document.save(output)
        }
    }

    /** Re-encodes page images as JPEG while retaining text/vector content. */
    fun compress(input: File, output: File, requestedQuality: Int = 65, maxDimension: Int = 1800) {
        val quality = PdfToolkitRules.compressionQuality(requestedQuality) / 100f
        require(maxDimension >= 320) { "Maximum image dimension is too small" }
        PDDocument.load(input).use { document ->
            for (pageIndex in 0 until document.numberOfPages) {
                val page = document.getPage(pageIndex)
                val resources = page.resources ?: continue
                val names = resources.xObjectNames.toList()
                names.forEach { name ->
                    val xObject = resources.getXObject(name)
                    if (xObject is PDImageXObject) {
                        val sourceBitmap = xObject.image ?: return@forEach
                        val scale = minOf(1f, maxDimension.toFloat() / maxOf(sourceBitmap.width, sourceBitmap.height))
                        val width = (sourceBitmap.width * scale).toInt().coerceAtLeast(1)
                        val height = (sourceBitmap.height * scale).toInt().coerceAtLeast(1)
                        val resized = if (width == sourceBitmap.width && height == sourceBitmap.height) {
                            sourceBitmap
                        } else {
                            Bitmap.createScaledBitmap(sourceBitmap, width, height, true)
                        }
                        try {
                            resources.put(name, JPEGFactory.createFromImage(document, resized, quality))
                        } finally {
                            if (resized !== sourceBitmap) resized.recycle()
                            sourceBitmap.recycle()
                        }
                    }
                }
            }
            document.save(output)
        }
    }

    fun splitToZip(input: File, outputZip: File) {
        PDDocument.load(input).use { source ->
            require(source.numberOfPages > 1) { "Split requires a PDF with at least two pages" }
            ZipOutputStream(FileOutputStream(outputZip)).use { zip ->
                for (index in 0 until source.numberOfPages) {
                    val pageFile = File(outputZip.parentFile, "page_${index + 1}.pdf")
                    try {
                        PDDocument().use { singlePage ->
                            singlePage.importPage(source.getPage(index))
                            singlePage.save(pageFile)
                        }
                        zip.putNextEntry(ZipEntry("page_${index + 1}.pdf"))
                        pageFile.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    } finally {
                        pageFile.delete()
                    }
                }
            }
        }
    }
}
