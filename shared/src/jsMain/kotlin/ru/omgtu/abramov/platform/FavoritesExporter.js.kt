package ru.omgtu.abramov.platform

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

actual suspend fun exportFavoritesFile(fileName: String, content: String): ExportResult =
    try {
        val blob = Blob(arrayOf(content), BlobPropertyBag(type = "text/csv;charset=utf-8"))
        val url = URL.createObjectURL(blob)
        val anchor = document.createElement("a") as HTMLAnchorElement
        anchor.href = url
        anchor.download = fileName
        document.body?.appendChild(anchor)
        anchor.click()
        document.body?.removeChild(anchor)
        window.setTimeout({ URL.revokeObjectURL(url) }, 1000)
        ExportResult.Downloaded
    } catch (throwable: Throwable) {
        ExportResult.Failed(throwable.message ?: "")
    }
