package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.HtmlContent
import com.example.ui.theme.YahidaTheme

private fun Color.toCssHex(): String = String.format("#%06X", 0xFFFFFF and this.toArgb())

/**
 * Menampilkan isi materi.
 * - Jika berisi tag HTML -> dirender sebagai HTML (tabel, daftar, tautan, gambar, dsb).
 * - Jika teks biasa -> ditampilkan seperti sebelumnya.
 */
@Composable
fun MateriBodyContent(
    body: String,
    modifier: Modifier = Modifier
) {
    if (HtmlContent.looksLikeHtml(body)) {
        HtmlContentView(html = body, modifier = modifier)
    } else {
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = modifier
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlContentView(
    html: String,
    modifier: Modifier = Modifier
) {
    val yColors = YahidaTheme.colors
    val textHex = MaterialTheme.colorScheme.onSurface.toCssHex()
    val mutedHex = yColors.muted.toCssHex()
    val linkHex = (if (yColors.isDark) yColors.goldLight else yColors.goldInk).toCssHex()
    val lineHex = yColors.line.toCssHex()

    val document = remember(html, textHex, mutedHex, linkHex, lineHex) {
        HtmlContent.buildDocument(
            bodyHtml = html,
            textColor = textHex,
            mutedColor = mutedHex,
            linkColor = linkHex,
            lineColor = lineHex
        )
    }

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                settings.apply {
                    // Isi materi tidak boleh menjalankan skrip apa pun.
                    javaScriptEnabled = false
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    textZoom = 100
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url ?: return true
                        val scheme = target.scheme?.lowercase().orEmpty()
                        if (scheme == "http" || scheme == "https" || scheme == "mailto" || scheme == "tel") {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(target.toString()))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        return true
                    }
                }
            }
        },
        update = { webView ->
            if (webView.tag != document) {
                webView.tag = document
                webView.loadDataWithBaseURL(null, document, "text/html", "utf-8", null)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        }
    )
}
