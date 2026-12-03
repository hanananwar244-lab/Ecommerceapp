package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses zero-permission Android Photo Picker selections into compact JPEG data URIs
 * so customer review images render reliably without broad storage permissions or external uploads.
 */
object ReviewPhotoEncoder {
    private const val MAX_DIMENSION_PX = 420
    private const val MAX_PHOTO_CHARS = 100_000
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    suspend fun encodePickerUris(
        context: Context,
        uris: List<Uri>,
        maxCount: Int = 2,
    ): List<String> = withContext(Dispatchers.IO) {
        uris.take(maxCount).mapNotNull { uri ->
            encodeSingleUri(context, uri)
        }
    }

    private fun encodeSingleUri(context: Context, uri: Uri): String? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val scaleRatio = max(decoded.width, decoded.height).toFloat() / MAX_DIMENSION_PX.toFloat()
            val scaled = if (scaleRatio > 1f) {
                val targetW = (decoded.width / scaleRatio).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height / scaleRatio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            try {
                var quality = 72
                var encodedDataUri: String? = null
                while (quality >= 35) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "$DATA_URI_PREFIX$base64"
                    if (candidate.length <= MAX_PHOTO_CHARS) {
                        encodedDataUri = candidate
                        break
                    }
                    quality -= 12
                }
                encodedDataUri
            } finally {
                scaled.recycle()
            }
        }.getOrNull()
    }

    /**
     * Converts either a remote URL or a compact data:image/...;base64 string into a Coil-compatible model.
     */
    fun toCoilModel(source: String): Any {
        if (!source.startsWith("data:image", ignoreCase = true)) return source
        val commaIdx = source.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= source.lastIndex) return source
        return runCatching {
            Base64.decode(source.substring(commaIdx + 1), Base64.DEFAULT)
        }.getOrElse { source }
    }
}
