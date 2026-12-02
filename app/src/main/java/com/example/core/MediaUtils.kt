package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.max

object MediaUtils {

    /**
     * Decodes a gallery/camera image URI into a software-backed Bitmap bounded to [maxDimPx]
     * on the longest edge, avoiding OOM crashes and hardware-bitmap compression failures on real phones.
     */
    suspend fun decodeSampledSoftwareBitmap(
        context: Context,
        uri: Uri,
        maxDimPx: Int = 1280
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDimPx || h > maxDimPx) {
                        val scale = maxDimPx.toFloat() / max(w, h).toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: error("Unable to open image stream.")

                var sampleSize = 1
                val longest = max(bounds.outWidth, bounds.outHeight)
                if (longest > maxDimPx) {
                    while (longest / (sampleSize * 2) >= maxDimPx) {
                        sampleSize *= 2
                    }
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: error("Unable to decode image bitmap.")
            }
        }
    }

    /**
     * Reads UTF-8 text from a document URI with a strict character limit to avoid memory exhaustion.
     */
    suspend fun readBoundedTextFromUri(
        context: Context,
        uri: Uri,
        maxChars: Int = 120_000
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected document.")
            stream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    val buffer = CharArray(4096)
                    while (sb.length < maxChars) {
                        val toRead = minOf(buffer.size, maxChars - sb.length)
                        val count = reader.read(buffer, 0, toRead)
                        if (count <= 0) break
                        sb.append(buffer, 0, count)
                    }
                    sb.toString()
                }
            }
        }
    }

    fun isHttpOrHttpsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        return scheme == "https" || scheme == "http"
    }
}
