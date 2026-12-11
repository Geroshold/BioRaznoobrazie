@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.omgtu.abramov.platform

private fun triggerDownload(fileName: String, content: String): Boolean = js(
    """
    (() => {
        try {
            const blob = new Blob([content], { type: 'text/csv;charset=utf-8' });
            const url = URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = fileName;
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            setTimeout(() => URL.revokeObjectURL(url), 1000);
            return true;
        } catch (e) {
            return false;
        }
    })()
    """
)

actual suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult =
    try {
        if (triggerDownload(fileName, content)) {
            ExportResult.Downloaded
        } else {
            ExportResult.Failed("")
        }
    } catch (throwable: Throwable) {
        ExportResult.Failed(throwable.message ?: "")
    }
