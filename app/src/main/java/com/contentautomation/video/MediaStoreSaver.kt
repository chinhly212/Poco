package com.contentautomation.video

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

class MediaStoreSaver(private val context: Context) {

    companion object {
        // Shared by saver instances so simultaneous workers in this process cannot
        // choose the same display name between the existence check and insert.
        private val mediaStoreNameMutex = Mutex()
    }

    suspend fun saveVideoToGallery(sourceFile: File, displayName: String): Uri {
        if (!sourceFile.isFile) throw IOException("Không tìm thấy video cần lưu.")
        if (sourceFile.length() <= 0L) throw IOException("Video tải về bị rỗng.")
        val safeName = normalizeDisplayName(displayName)
        return saveVideoFromStream(FileInputStream(sourceFile), safeName, sourceFile.length())
    }

    /**
     * Saves a network stream straight into the public Movies library. No
     * user-visible intermediate download file is created.
     */
    suspend fun saveVideoFromStream(
        inputStream: InputStream,
        displayName: String,
        expectedBytes: Long? = null,
        onBytesCopied: (Long) -> Unit = {}
    ): Uri = withContext(Dispatchers.IO) {
        val safeName = normalizeDisplayName(displayName)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            saveLegacyFile(inputStream, safeName, expectedBytes, onBytesCopied)
        } else {
            saveMediaStoreStream(inputStream, safeName, expectedBytes, onBytesCopied)
        }
    }

    private fun normalizeDisplayName(displayName: String): String {
        val clean = displayName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("""[/:*?"<>|]"""), "_")
            .trim()
            .take(110)
            .ifBlank { "MuChi_${System.currentTimeMillis()}" }
        return if (clean.endsWith(".mp4", ignoreCase = true)) clean else "$clean.mp4"
    }

    private suspend fun saveLegacyFile(
        inputStream: InputStream,
        safeName: String,
        expectedBytes: Long?,
        onBytesCopied: (Long) -> Unit
    ): Uri {
        if (context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            inputStream.close()
            throw IOException("Android cần quyền lưu trữ để ghi video vào thư mục Movies.")
        }
        val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        if (!moviesDir.exists() && !moviesDir.mkdirs()) {
            inputStream.close()
            throw IOException("Không tạo được thư mục Movies trên điện thoại.")
        }
        val requestedFile = File(moviesDir, safeName)
        val outputFile = reserveUniqueLegacyFile(moviesDir, requestedFile)
        return try {
            val copied = FileOutputStream(outputFile, false).use { output ->
                inputStream.use { source -> copyStreamCancellable(source, output).also { output.flush() } }
            }
            verifyCopiedBytes(copied, expectedBytes)
            onBytesCopied(copied)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outputFile.absolutePath),
                arrayOf("video/mp4"),
                null
            )
            Uri.fromFile(outputFile)
        } catch (error: Exception) {
            inputStream.close()
            outputFile.delete()
            if (error is CancellationException) throw error
            if (error is IOException) throw error
            throw IOException("Không thể lưu video vào thư mục Movies: ${error.message ?: error.javaClass.simpleName}", error)
        }
    }

    /**
     * Atomically reserves a free filename. createNewFile() prevents two workers
     * from both passing an exists() check and then truncating the same file.
     */
    private fun reserveUniqueLegacyFile(directory: File, requested: File): File {
        val base = requested.nameWithoutExtension
        val extension = requested.extension.ifBlank { "mp4" }
        for (index in 0 until 10_000) {
            val suffix = if (index == 0) "" else "_$index"
            val candidate = File(directory, "$base$suffix.$extension")
            try {
                if (candidate.createNewFile()) return candidate
            } catch (error: IOException) {
                throw IOException("Không thể tạo tệp video trong Movies.", error)
            }
        }
        throw IOException("Không tìm được tên tệp video chưa được sử dụng.")
    }

    private suspend fun uniqueMediaStoreDisplayName(requestedName: String): String =
        mediaStoreNameMutex.withLock {
            val resolver = context.contentResolver
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val base = requestedName.substringBeforeLast(".mp4", requestedName)
            val projection = arrayOf(MediaStore.Video.Media.DISPLAY_NAME)
            val selection = "${MediaStore.Video.Media.RELATIVE_PATH}=? AND ${MediaStore.Video.Media.DISPLAY_NAME}=?"
            val relativePath = Environment.DIRECTORY_MOVIES + "/"

            fun exists(name: String): Boolean {
                return resolver.query(
                    collection,
                    projection,
                    selection,
                    arrayOf(relativePath, name),
                    null
                )?.use { it.moveToFirst() } ?: false
            }

            if (!exists(requestedName)) return@withLock requestedName
            for (index in 1 until 10_000) {
                val candidate = "${base}_$index.mp4"
                if (!exists(candidate)) return@withLock candidate
            }
            throw IOException("Không tìm được tên video chưa được sử dụng trong Movies.")
        }

    private suspend fun saveMediaStoreStream(
        inputStream: InputStream,
        safeName: String,
        expectedBytes: Long?,
        onBytesCopied: (Long) -> Unit
    ): Uri {
        val resolver = context.contentResolver
        val uniqueName = uniqueMediaStoreDisplayName(safeName)
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, uniqueName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }

        val targets = mutableListOf<Pair<Uri, ContentValues>>()
        targets += MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to ContentValues(values)
        targets += MediaStore.Video.Media.EXTERNAL_CONTENT_URI to ContentValues(values)
        val genericValues = ContentValues(values).apply {
            put(MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO)
        }
        targets += MediaStore.Files.getContentUri("external") to genericValues

        val insertErrors = mutableListOf<String>()
        var createdUri: Uri? = null
        for ((collection, insertValues) in targets) {
            currentCoroutineContext().ensureActive()
            try {
                createdUri = resolver.insert(collection, insertValues)
                if (createdUri != null) break
                insertErrors += "$collection: MediaStore trả URI rỗng"
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                insertErrors += "$collection: ${error.javaClass.simpleName}: ${error.message ?: "không có thông tin"}"
            }
        }
        val uri = createdUri ?: run {
            inputStream.close()
            throw IOException("Android không tạo được mục video trong thư viện. ${insertErrors.joinToString(" | ")}")
        }

        return try {
            val output = resolver.openOutputStream(uri, "w")
                ?: throw IOException("Android không mở được luồng ghi vào thư viện.")
            val copied = output.use { destination ->
                inputStream.use { source -> copyStreamCancellable(source, destination).also { destination.flush() } }
            }
            verifyCopiedBytes(copied, expectedBytes)
            onBytesCopied(copied)

            val published = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            val updated = resolver.update(uri, published, null, null)
            if (updated <= 0) {
                val visible = resolver.query(
                    uri,
                    arrayOf(MediaStore.Video.Media.IS_PENDING),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    cursor.moveToFirst() &&
                        cursor.getInt(0) == 0
                } ?: false
                if (!visible) throw IOException("Đã chép video nhưng Android chưa xác nhận hiển thị trong thư viện.")
            }
            uri
        } catch (error: Exception) {
            inputStream.close()
            runCatching { resolver.delete(uri, null, null) }
            if (error is CancellationException) throw error
            if (error is IOException) throw error
            throw IOException("Không thể lưu video vào thư viện Movies: ${error.message ?: error.javaClass.simpleName}", error)
        }
    }

    private suspend fun copyStreamCancellable(
        source: InputStream,
        destination: java.io.OutputStream
    ): Long {
        val buffer = ByteArray(64 * 1024)
        var copied = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = source.read(buffer)
            if (count < 0) break
            destination.write(buffer, 0, count)
            copied += count
        }
        currentCoroutineContext().ensureActive()
        return copied
    }

    private fun verifyCopiedBytes(copied: Long, expectedBytes: Long?) {
        if (copied <= 0L) throw IOException("Không nhận được dữ liệu video để lưu.")
        if (expectedBytes != null && expectedBytes > 0L && copied != expectedBytes) {
            throw IOException("Video chưa tải đủ dữ liệu: ${copied}/${expectedBytes} byte.")
        }
    }
}
