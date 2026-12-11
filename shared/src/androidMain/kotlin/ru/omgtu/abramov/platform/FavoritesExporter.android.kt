package ru.omgtu.abramov.platform

actual suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult =
    ExportResult.NotSupported
