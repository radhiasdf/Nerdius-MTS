package com.nerdius.game.data.remote

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream

object PdfParser {
    data class PdfMetadata(
        val fileName: String,
        val pageCount: Int,
        val byteSize: Long,
        val file: File
    )

    fun inspectPdf(context: Context, uri: Uri): PdfMetadata? {
        return try {
            val contentResolver = context.contentResolver
            val tempFile = File(context.cacheDir, "temp_upload_${System.currentTimeMillis()}.pdf")
            
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) return null

            val descriptor = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(descriptor)
            val pageCount = renderer.pageCount
            renderer.close()
            descriptor.close()

            val fileName = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "study_material.pdf"

            PdfMetadata(
                fileName = fileName,
                pageCount = pageCount,
                byteSize = tempFile.length(),
                file = tempFile
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
