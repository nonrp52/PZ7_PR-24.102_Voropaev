package ru.voropaev.pz7.presentation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PrivacyPdf(context: Context) {
    var failed by remember { mutableStateOf(false) }
    val page by produceState<Bitmap?>(null, context) {
        try {
            value = withContext(Dispatchers.IO) {
                val file = File.createTempFile("privacy", ".pdf", context.cacheDir)
                try {
                    context.assets.open("privacy.pdf").use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    PdfRenderer(fd).use { renderer ->
                        renderer.openPage(0).use { pdfPage ->
                            Bitmap.createBitmap(pdfPage.width * 2, pdfPage.height * 2, Bitmap.Config.ARGB_8888)
                                .apply {
                                    eraseColor(Color.WHITE)
                                    pdfPage.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                }
                        }
                    }
                } finally {
                    file.delete()
                }
            }
        } catch (_: java.io.IOException) {
            failed = true
        }
    }
    page?.let { Image(it.asImageBitmap(), "PDF: политика конфиденциальности", Modifier.fillMaxWidth()) }
    if (failed) Text("Не удалось открыть PDF.")
}
