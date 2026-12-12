package ru.omgtu.abramov.platform

sealed interface ExportResult {
    data class SavedTo(val path: String) : ExportResult
    data object Downloaded : ExportResult
    data object NotSupported : ExportResult
    data class Failed(val reason: String) : ExportResult
}

expect suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult
