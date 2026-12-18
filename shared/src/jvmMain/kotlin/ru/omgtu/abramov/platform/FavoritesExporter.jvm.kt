package ru.omgtu.abramov.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        try {
            val homeDir = File(System.getProperty("user.home"))
            val targetFile = File(homeDir, fileName)
            targetFile.writeText(content, Charsets.UTF_8)
            ExportResult.SavedTo(targetFile.absolutePath)
        } catch (throwable: Throwable) {
            ExportResult.Failed(throwable.message ?: "")
        }
    }
