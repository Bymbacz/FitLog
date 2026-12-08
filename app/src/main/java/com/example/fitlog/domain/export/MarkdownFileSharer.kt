package com.example.fitlog.domain.export

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate

object MarkdownFileSharer {

    fun copyToClipboard(context: Context, markdown: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Raport FitLogMD", markdown))
    }

    fun shareMarkdownFile(context: Context, markdown: String, rangeLabel: String) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeRange = rangeLabel.lowercase().replace(" ", "_")
        val file = File(exportDir, "fitlog_raport_${LocalDate.now()}_$safeRange.md")
        file.writeText(markdown, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Raport FitLogMD ($rangeLabel)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Udostępnij raport Markdown"))
    }
}