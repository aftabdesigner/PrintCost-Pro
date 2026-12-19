package com.printcostpro.core.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri

object QuoteShareHelper {
    fun sharePdf(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share quote PDF"))
    }
}
