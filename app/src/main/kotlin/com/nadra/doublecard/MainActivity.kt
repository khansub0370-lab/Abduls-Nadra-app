package com.nadra.doublecard

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")
        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun saveAndSharePdf(title: String, body: String) {
            runOnUiThread {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                val titlePaint = Paint().apply {
                    textSize = 18f
                    isFakeBoldText = true
                    textAlign = Paint.Align.RIGHT
                }
                val textPaint = Paint().apply {
                    textSize = 13f
                    textAlign = Paint.Align.RIGHT
                }

                canvas.drawText("تیمور پرنٹرز — حویلی لکھا", 555f, 55f, titlePaint)
                canvas.drawText(title, 555f, 85f, textPaint)

                var y = 125f
                for (paragraph in body.split("\n")) {
                    var line = ""
                    for (word in paragraph.split(" ")) {
                        val candidate = if (line.isEmpty()) word else "$line $word"
                        if (textPaint.measureText(candidate) > 510f) {
                            canvas.drawText(line, 555f, y, textPaint)
                            y += 24f
                            line = word
                        } else {
                            line = candidate
                        }
                    }
                    if (line.isNotEmpty()) {
                        canvas.drawText(line, 555f, y, textPaint)
                        y += 26f
                    }
                }

                pdfDocument.finishPage(page)

                val outDir = File(cacheDir, "pdfs").apply { mkdirs() }
                val pdfFile = File(outDir, "Taimoor_Printers_Doc.pdf")
                FileOutputStream(pdfFile).use { pdfDocument.writeTo(it) }
                pdfDocument.close()

                val uri = FileProvider.getUriForFile(
                    this@MainActivity,
                    "${applicationContext.packageName}.fileprovider",
                    pdfFile
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "PDF شیئر یا ڈرائیو میں محفوظ کریں"))
            }
        }

        @JavascriptInterface
        fun shareText(text: String) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(intent, "شیئر کریں"))
        }
    }
}
