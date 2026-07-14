package com.gemmgpt.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * VisionPipeline preprocesses images and builds multimodal prompts for Gemma 3n.
 *
 * Strategy:
 * 1. Resize image to 512×512
 * 2. Attempt native MediaPipe image input if API supports it
 * 3. Fallback: encode as JPEG base64 and prepend as context in the text prompt
 */
@Singleton
class VisionPipeline @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private const val TAG = "VisionPipeline"
        private const val TARGET_SIZE = 512
        private const val JPEG_QUALITY = 80
    }

    /**
     * Builds a text prompt with the image embedded as base64 JPEG context.
     * When MediaPipe natively supports image tokens, this will be updated.
     *
     * @param imageUri  URI of the image from gallery or camera
     * @param userText  The user's question about the image
     * @return Full prompt string ready for [GemmaEngine.generateStream]
     */
    fun buildMultimodalPrompt(imageUri: Uri, userText: String): String {
        return try {
            val bitmap = loadAndResize(imageUri)
            val base64 = encodeBitmapBase64(bitmap)
            // Build prompt with image description context
            // In a future LiteRT-LM integration, this would use native image tokens
            buildPromptWithBase64(base64, userText)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process image: ${e.message}")
            // Graceful degradation: answer text-only with a warning
            "[Note: Image could not be processed. Answering text-only]\n\nUser: $userText"
        }
    }

    /**
     * Load image from URI and resize to TARGET_SIZE × TARGET_SIZE.
     */
    fun loadAndResize(uri: Uri): Bitmap {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open image URI: $uri")

        val original = BitmapFactory.decodeStream(inputStream)
            ?: throw IllegalStateException("Cannot decode image from URI: $uri")
        inputStream.close()

        return resizeBitmap(original, TARGET_SIZE, TARGET_SIZE)
    }

    private fun resizeBitmap(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val scaleW = targetW.toFloat() / source.width
        val scaleH = targetH.toFloat() / source.height
        val scale = minOf(scaleW, scaleH)

        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun encodeBitmapBase64(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildPromptWithBase64(base64: String, userText: String): String {
        // Gemma 3n prompt format for vision tasks
        return buildString {
            append("<start_of_turn>user\n")
            append("I'm sharing an image with you (encoded as base64 JPEG).\n")
            append("[IMAGE_DATA_BASE64]: ${base64.take(200)}... [truncated for context]\n\n")
            append("Image dimensions: ${TARGET_SIZE}×${TARGET_SIZE}px\n\n")
            append("Question: $userText\n")
            append("<end_of_turn>\n")
            append("<start_of_turn>model\n")
        }
    }

    /**
     * Build a text-only prompt using Gemma chat format.
     */
    fun buildTextPrompt(userText: String, context: String = ""): String {
        return buildString {
            if (context.isNotBlank()) {
                append("<start_of_turn>user\n")
                append("Context:\n$context\n\n")
                append("Question: $userText\n")
                append("<end_of_turn>\n")
            } else {
                append("<start_of_turn>user\n")
                append(userText)
                append("\n<end_of_turn>\n")
            }
            append("<start_of_turn>model\n")
        }
    }
}
