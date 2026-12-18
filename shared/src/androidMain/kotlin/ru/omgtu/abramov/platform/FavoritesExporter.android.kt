package ru.omgtu.abramov.platform

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        val context = AndroidStoreContext.value ?: return@withContext ExportResult.NotSupported
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext ExportResult.Failed("")
                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("OutputStream unavailable")
                    val completed = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, completed, null, null)
                    val savedName = resolver.query(
                        uri,
                        arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: fileName
                    ExportResult.SavedTo("${Environment.DIRECTORY_DOWNLOADS}/$savedName")
                } catch (throwable: Throwable) {
                    resolver.delete(uri, null, null)
                    throw throwable
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                dir.mkdirs()
                val targetFile = File(dir, fileName)
                targetFile.writeText(content, Charsets.UTF_8)
                ExportResult.SavedTo(targetFile.absolutePath)
            }
        } catch (throwable: Throwable) {
            ExportResult.Failed(throwable.message ?: "")
        }
    }
