package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.AnalogEffectSettings
import com.example.model.CapturedPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class PhotoRepository(private val context: Context) {

    private val rollDir: File by lazy {
        File(context.filesDir, "roll").apply { if (!exists()) mkdirs() }
    }

    private val indexFile: File by lazy { File(rollDir, "roll_index.json") }

    suspend fun loadRoll(): List<CapturedPhoto> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        runCatching {
            val raw = indexFile.readText()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val path = obj.getString("filePath")
                    if (File(path).exists()) {
                        add(
                            CapturedPhoto(
                                id = obj.getString("id"),
                                frameNumber = obj.optInt("frameNumber", i + 1),
                                filePath = path,
                                rawFilePath = obj.optString("rawFilePath", "").ifEmpty { null },
                                mediaStoreUri = obj.optString("mediaStoreUri", "").ifEmpty { null },
                                filmCode = obj.optString("filmCode", "BM-800"),
                                filmName = obj.optString("filmName", "BRUTAL MONO"),
                                timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                                grainPercent = obj.optInt("grainPercent", 50),
                                vignettePercent = obj.optInt("vignettePercent", 40),
                                lightLeakName = obj.optString("lightLeakName", "OFF"),
                                frameStyleName = obj.optString("frameStyleName", "FULL"),
                                aspectRatioLabel = obj.optString("aspectRatioLabel", "4:3")
                            )
                        )
                    }
                }
            }.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    suspend fun saveDevelopedPhoto(
        processedBitmap: Bitmap,
        rawNegativeBitmap: Bitmap?,
        settings: AnalogEffectSettings,
        frameNumber: Int
    ): CapturedPhoto = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString().take(8)
        val timestamp = System.currentTimeMillis()
        val printFile = File(rollDir, "print_${timestamp}_$id.jpg")
        FileOutputStream(printFile).use { out ->
            processedBitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
        }

        val rawPath = if (rawNegativeBitmap != null) {
            val rawFile = File(rollDir, "raw_${timestamp}_$id.jpg")
            FileOutputStream(rawFile).use { out ->
                rawNegativeBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            rawFile.absolutePath
        } else {
            null
        }

        val mediaUri = exportToDeviceGallery(processedBitmap, settings.filmStock.code, timestamp)

        val record = CapturedPhoto(
            id = id,
            frameNumber = frameNumber,
            filePath = printFile.absolutePath,
            rawFilePath = rawPath,
            mediaStoreUri = mediaUri?.toString(),
            filmCode = settings.filmStock.code,
            filmName = settings.filmStock.displayName,
            timestampMillis = timestamp,
            grainPercent = (settings.grainIntensity * 100f).roundToInt(),
            vignettePercent = (settings.vignetteIntensity * 100f).roundToInt(),
            lightLeakName = settings.lightLeak.label,
            frameStyleName = settings.frameBorder.label,
            aspectRatioLabel = settings.aspectRatio.label
        )

        val updated = listOf(record) + loadRoll()
        persistIndex(updated)
        record
    }

    suspend fun exportExistingToGallery(photo: CapturedPhoto): Boolean = withContext(Dispatchers.IO) {
        val bitmap = BitmapFactory.decodeFile(photo.filePath) ?: return@withContext false
        val uri = exportToDeviceGallery(bitmap, photo.filmCode, System.currentTimeMillis())
        bitmap.recycle()
        uri != null
    }

    suspend fun deletePhoto(photo: CapturedPhoto): List<CapturedPhoto> = withContext(Dispatchers.IO) {
        File(photo.filePath).delete()
        photo.rawFilePath?.let { File(it).delete() }
        val remaining = loadRoll().filterNot { it.id == photo.id }
        persistIndex(remaining)
        remaining
    }

    suspend fun loadBitmapFromUri(uri: Uri, maxEdge: Int = 1920): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxEdge * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val rotation = readExifRotation(uri)
            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    decoded, 0, 0, decoded.width, decoded.height, matrix, true
                )
                if (rotated !== decoded) decoded.recycle()
                rotated
            } else {
                decoded
            }
        }.getOrNull()
    }

    suspend fun loadBitmapFromFile(path: String, maxEdge: Int = 1920): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxEdge * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()
    }

    fun getShareUri(photo: CapturedPhoto): Uri {
        val file = File(photo.filePath)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun readExifRotation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    private fun exportToDeviceGallery(bitmap: Bitmap, filmCode: String, timestamp: Long): Uri? {
        return runCatching {
            val fileName = "KINO_${filmCode}_$timestamp.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KinoRaw")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    private fun persistIndex(items: List<CapturedPhoto>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("frameNumber", item.frameNumber)
                    put("filePath", item.filePath)
                    put("rawFilePath", item.rawFilePath ?: "")
                    put("mediaStoreUri", item.mediaStoreUri ?: "")
                    put("filmCode", item.filmCode)
                    put("filmName", item.filmName)
                    put("timestampMillis", item.timestampMillis)
                    put("grainPercent", item.grainPercent)
                    put("vignettePercent", item.vignettePercent)
                    put("lightLeakName", item.lightLeakName)
                    put("frameStyleName", item.frameStyleName)
                    put("aspectRatioLabel", item.aspectRatioLabel)
                }
            )
        }
        indexFile.writeText(array.toString())
    }
}
