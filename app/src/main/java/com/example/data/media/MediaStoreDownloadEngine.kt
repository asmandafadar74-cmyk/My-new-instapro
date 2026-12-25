package com.example.data.media

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.example.data.local.SavedMediaType
import com.example.data.security.UrlValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

data class DeviceGalleryItem(
    val mediaStoreId: Long,
    val contentUri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val durationMs: Long,
    val mediaType: SavedMediaType
)

data class SavedMediaResult(
    val contentUri: Uri,
    val fileName: String,
    val mimeType: String,
    val mediaType: SavedMediaType,
    val sizeBytes: Long
)

/**
 * Streams authorized HTTPS photos and videos directly into Android MediaStore
 * (Pictures/InstaSavePro and Movies/InstaSavePro) with byte-accurate progress,
 * cancellation, MIME verification, and gallery scanning.
 */
class MediaStoreDownloadEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {

    fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun downloadToGallery(
        url: String,
        preferredName: String,
        hintType: SavedMediaType?,
        onProgress: suspend (progress: Float, bytesRead: Long, totalBytes: Long) -> Unit
    ): SavedMediaResult = withContext(Dispatchers.IO) {
        val validation = UrlValidator.validateDownloadUrl(url)
        if (validation is UrlValidator.ValidationResult.Invalid) {
            throw IOException(validation.reason)
        }

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "InstaSavePro/1.0 (Android)")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}")
            }

            // Re-validate final URL after any redirects
            val finalUrl = response.request.url.toString()
            val finalValidation = UrlValidator.validateDownloadUrl(finalUrl)
            if (finalValidation is UrlValidator.ValidationResult.Invalid) {
                throw IOException("Redirect target blocked: ${finalValidation.reason}")
            }

            val body = response.body ?: throw IOException("Empty response received.")
            val contentLength = body.contentLength()
            if (contentLength > MAX_DOWNLOAD_BYTES) {
                throw IOException("File exceeds maximum allowed size of 200 MB.")
            }

            val headerMime = response.header("Content-Type")
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase(Locale.US)
                .orEmpty()

            val resolvedType = resolveMediaType(headerMime, finalUrl, hintType)
                ?: throw IOException("URL did not return a supported photo or video file.")

            val finalMime = resolveMimeType(headerMime, finalUrl, resolvedType)
            val ext = resolveExtension(finalMime, finalUrl, resolvedType)
            val fileName = UrlValidator.sanitizeFileName(
                rawName = preferredName.ifBlank { finalUrl },
                fallbackPrefix = if (resolvedType == SavedMediaType.VIDEO) "instasave_video" else "instasave_photo",
                extension = ext
            )

            val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                writeScopedMediaStore(
                    fileName = fileName,
                    mimeType = finalMime,
                    mediaType = resolvedType,
                    contentLength = contentLength,
                    inputStream = body.byteStream(),
                    onProgress = onProgress
                )
            } else {
                writeLegacyExternalStorage(
                    fileName = fileName,
                    mimeType = finalMime,
                    mediaType = resolvedType,
                    contentLength = contentLength,
                    inputStream = body.byteStream(),
                    onProgress = onProgress
                )
            }

            SavedMediaResult(
                contentUri = savedUri.first,
                fileName = fileName,
                mimeType = finalMime,
                mediaType = resolvedType,
                sizeBytes = savedUri.second
            )
        }
    }

    private suspend fun writeScopedMediaStore(
        fileName: String,
        mimeType: String,
        mediaType: SavedMediaType,
        contentLength: Long,
        inputStream: java.io.InputStream,
        onProgress: suspend (progress: Float, bytesRead: Long, totalBytes: Long) -> Unit
    ): Pair<Uri, Long> {
        val resolver = context.contentResolver
        val collection = if (mediaType == SavedMediaType.VIDEO) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativeDir = if (mediaType == SavedMediaType.VIDEO) VIDEO_RELATIVE_PATH else IMAGE_RELATIVE_PATH

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collection, values)
            ?: throw IOException("Could not create Gallery entry via MediaStore.")

        var totalRead = 0L
        try {
            resolver.openOutputStream(itemUri)?.use { out ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var lastEmit = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > MAX_DOWNLOAD_BYTES) {
                        throw IOException("File exceeded maximum allowed size of 200 MB.")
                    }
                    out.write(buffer, 0, read)
                    val now = System.currentTimeMillis()
                    if (now - lastEmit > 120L || read == 0) {
                        val progress = if (contentLength > 0) {
                            (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                        } else 0f
                        onProgress(progress, totalRead, contentLength)
                        lastEmit = now
                    }
                }
                out.flush()
            } ?: throw IOException("Unable to open output stream for Gallery file.")

            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)
            onProgress(1f, totalRead, totalRead)
            return itemUri to totalRead
        } catch (ce: CancellationException) {
            runCatching { resolver.delete(itemUri, null, null) }
            throw ce
        } catch (e: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun writeLegacyExternalStorage(
        fileName: String,
        mimeType: String,
        mediaType: SavedMediaType,
        contentLength: Long,
        inputStream: java.io.InputStream,
        onProgress: suspend (progress: Float, bytesRead: Long, totalBytes: Long) -> Unit
    ): Pair<Uri, Long> {
        val baseDir = if (mediaType == SavedMediaType.VIDEO) {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        } else {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        }
        val targetDir = File(baseDir, ALBUM_FOLDER).apply { mkdirs() }
        var targetFile = File(targetDir, fileName)
        if (targetFile.exists()) {
            val base = fileName.substringBeforeLast('.')
            val ext = fileName.substringAfterLast('.', "jpg")
            targetFile = File(targetDir, "${base}_${System.currentTimeMillis()}.$ext")
        }

        var totalRead = 0L
        try {
            FileOutputStream(targetFile).use { out ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var lastEmit = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > MAX_DOWNLOAD_BYTES) {
                        throw IOException("File exceeded maximum allowed size of 200 MB.")
                    }
                    out.write(buffer, 0, read)
                    val now = System.currentTimeMillis()
                    if (now - lastEmit > 120L) {
                        val progress = if (contentLength > 0) {
                            (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                        } else 0f
                        onProgress(progress, totalRead, contentLength)
                        lastEmit = now
                    }
                }
                out.flush()
            }

            MediaScannerConnection.scanFile(
                context,
                arrayOf(targetFile.absolutePath),
                arrayOf(mimeType),
                null
            )
            onProgress(1f, totalRead, totalRead)
            return Uri.fromFile(targetFile) to totalRead
        } catch (ce: CancellationException) {
            runCatching { targetFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { targetFile.delete() }
            throw e
        }
    }

    suspend fun scanSavedGallery(): List<DeviceGalleryItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<DeviceGalleryItem>()
        items += queryMediaCollection(
            collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            mediaType = SavedMediaType.PHOTO,
            relativePathFilter = IMAGE_RELATIVE_PATH
        )
        items += queryMediaCollection(
            collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            mediaType = SavedMediaType.VIDEO,
            relativePathFilter = VIDEO_RELATIVE_PATH
        )
        items.sortedByDescending { it.dateAddedSeconds }
    }

    private fun queryMediaCollection(
        collection: Uri,
        mediaType: SavedMediaType,
        relativePathFilter: String
    ): List<DeviceGalleryItem> {
        val result = mutableListOf<DeviceGalleryItem>()
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            if (mediaType == SavedMediaType.VIDEO) {
                add(MediaStore.Video.VideoColumns.DURATION)
            }
        }.toTypedArray()

        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            selectionArgs = arrayOf("$relativePathFilter%")
        } else {
            @Suppress("DEPRECATION")
            selection = "${MediaStore.MediaColumns.DATA} LIKE ?"
            selectionArgs = arrayOf("%/$ALBUM_FOLDER/%")
        }

        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        runCatching {
            context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                val durCol = if (mediaType == SavedMediaType.VIDEO) {
                    cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val name = cursor.getString(nameCol) ?: "media_$id"
                    val mime = cursor.getString(mimeCol)
                        ?: if (mediaType == SavedMediaType.VIDEO) "video/mp4" else "image/jpeg"
                    val size = cursor.getLong(sizeCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val duration = if (durCol >= 0) cursor.getLong(durCol) else 0L
                    result += DeviceGalleryItem(
                        mediaStoreId = id,
                        contentUri = contentUri,
                        displayName = name,
                        mimeType = mime,
                        sizeBytes = size,
                        dateAddedSeconds = dateAdded,
                        durationMs = duration,
                        mediaType = mediaType
                    )
                }
            }
        }
        return result
    }

    fun deleteMedia(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return true
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                File(uri.path.orEmpty()).delete()
            } else {
                context.contentResolver.delete(uri, null, null) >= 0
            }
        }.getOrDefault(false)
    }

    fun shareMedia(uriString: String, mimeType: String, title: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openMedia(uriString: String, mimeType: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    suspend fun getVideoDurationMs(uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        }.getOrDefault(0L).also {
            runCatching { retriever.release() }
        }
    }

    private fun resolveMediaType(
        headerMime: String,
        url: String,
        hintType: SavedMediaType?
    ): SavedMediaType? {
        if (headerMime.startsWith("video/")) return SavedMediaType.VIDEO
        if (headerMime.startsWith("image/")) return SavedMediaType.PHOTO
        val lower = url.substringBefore('?').lowercase(Locale.US)
        return when {
            lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".mkv") ->
                SavedMediaType.VIDEO
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".heic") ->
                SavedMediaType.PHOTO
            else -> hintType
        }
    }

    private fun resolveMimeType(headerMime: String, url: String, mediaType: SavedMediaType): String {
        if (headerMime.startsWith("image/") || headerMime.startsWith("video/")) return headerMime
        val ext = MimeTypeMap.getFileExtensionFromUrl(url)
        val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext?.lowercase(Locale.US))
        if (!guessed.isNullOrBlank()) return guessed
        return if (mediaType == SavedMediaType.VIDEO) "video/mp4" else "image/jpeg"
    }

    private fun resolveExtension(mimeType: String, url: String, mediaType: SavedMediaType): String {
        MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.let {
            return if (it == "jpeg") "jpg" else it
        }
        val fromUrl = url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.US)
        if (fromUrl in setOf("jpg", "jpeg", "png", "webp", "heic", "mp4", "mov", "webm")) {
            return if (fromUrl == "jpeg") "jpg" else fromUrl
        }
        return if (mediaType == SavedMediaType.VIDEO) "mp4" else "jpg"
    }

    companion object {
        const val ALBUM_FOLDER = "InstaSavePro"
        const val IMAGE_RELATIVE_PATH = "Pictures/InstaSavePro"
        const val VIDEO_RELATIVE_PATH = "Movies/InstaSavePro"
        private const val MAX_DOWNLOAD_BYTES = 200L * 1024L * 1024L
        private const val DEFAULT_BUFFER_SIZE = 16 * 1024
    }
}
