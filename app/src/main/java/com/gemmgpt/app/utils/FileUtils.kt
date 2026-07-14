package com.gemmgpt.app.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object FileUtils {
    private const val TAG = "FileUtils"

    val SUPPORTED_TEXT_MIMES = setOf(
        "text/plain",
        "text/markdown",
        "text/x-markdown",
        "application/pdf",
        "text/x-kotlin",
        "text/x-python",
        "text/javascript",
        "text/typescript",
        "text/x-java",
        "text/x-c",
        "text/x-c++",
        "application/octet-stream"
    )

    fun getFileName(context: Context, uri: Uri): String {
        var name = "unknown_file"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) {
                name = cursor.getString(nameIndex)
            }
        }
        return name
    }

    fun getFileSize(context: Context, uri: Uri): Long {
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst() && sizeIndex >= 0) {
                size = cursor.getLong(sizeIndex)
            }
        }
        return size
    }

    fun getMimeType(context: Context, uri: Uri): String =
        context.contentResolver.getType(uri) ?: "application/octet-stream"

    /**
     * Copy a URI-backed file to the app's files directory.
     * @return local path string, or null on failure
     */
    fun copyToInternalStorage(context: Context, uri: Uri, filename: String): String? {
        return try {
            val destDir = File(context.filesDir, "documents").also { it.mkdirs() }
            val destFile = File(destDir, filename)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy file: ${e.message}")
            null
        }
    }

    /**
     * Extract readable text from a file.
     * Supports: TXT, MD, code files, basic PDF text extraction.
     */
    fun extractText(context: Context, localPath: String, mimeType: String): String? {
        return try {
            val file = File(localPath)
            when {
                mimeType == "application/pdf" -> extractPdfText(file)
                else -> file.readText(Charsets.UTF_8)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract text from $localPath: ${e.message}")
            null
        }
    }

    /**
     * Basic PDF text extraction using built-in Android PDF renderer.
     * For production, consider using iText or Apache PDFBox.
     */
    private fun extractPdfText(file: File): String {
        // Fallback: read raw bytes and attempt to extract ASCII text
        // A proper PDF library would be needed for full support
        return file.readBytes().toString(Charsets.ISO_8859_1)
            .replace(Regex("[^\\x20-\\x7E\\n\\r\\t]"), " ")
            .replace(Regex("\\s{3,}"), "\n\n")
            .trim()
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
    }

    fun estimateRamUsage(fileSizeBytes: Long): String {
        // Rough estimate: model file size × 1.2 for runtime overhead
        val ramBytes = (fileSizeBytes * 1.2).toLong()
        return formatFileSize(ramBytes)
    }
}
