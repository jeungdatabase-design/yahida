package com.example.domain

/**
 * Utilitas untuk teks materi yang boleh berisi HTML.
 *
 * - [looksLikeHtml] mendeteksi apakah isi materi memakai tag HTML. Materi lama (teks biasa)
 *   tetap ditampilkan seperti semula.
 * - [sanitize] membuang tag/atribut berbahaya (script, iframe, event handler, javascript:).
 *   WebView penampil juga dimatikan JavaScript-nya, jadi ini lapisan pengaman tambahan.
 * - [buildDocument] membungkus isi menjadi dokumen HTML lengkap dengan warna sesuai tema aplikasi.
 */
object HtmlContent {

    private val KNOWN_TAG = Regex(
        "<\\s*/?\\s*(p|br|b|i|u|s|strong|em|h[1-6]|ul|ol|li|div|span|a|img|table|thead|tbody|tr|td|th|" +
            "blockquote|hr|font|sub|sup|pre|code|mark|small|center)\\b[^>]*>",
        RegexOption.IGNORE_CASE
    )

    private val BLOCK_LEVEL = Regex(
        "<\\s*(br|p|div|li|ul|ol|table|tr|h[1-6]|blockquote|pre|hr)\\b",
        RegexOption.IGNORE_CASE
    )

    private val DANGEROUS_BLOCKS = Regex(
        "<\\s*(script|iframe|object|embed|form|style|applet)\\b[^>]*>.*?<\\s*/\\s*\\1\\s*>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val DANGEROUS_SINGLE = Regex(
        "<\\s*/?\\s*(script|iframe|object|embed|form|style|applet|meta|link|base|input|button|textarea|select)\\b[^>]*>",
        RegexOption.IGNORE_CASE
    )

    private val EVENT_ATTR = Regex(
        "\\son[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)",
        RegexOption.IGNORE_CASE
    )

    private val JS_URL = Regex(
        "(href|src|xlink:href|action|formaction)\\s*=\\s*([\"']?)\\s*(javascript|vbscript|data:text/html)[^\"'>\\s]*\\2",
        RegexOption.IGNORE_CASE
    )

    fun looksLikeHtml(text: String): Boolean = KNOWN_TAG.containsMatchIn(text)

    fun sanitize(html: String): String {
        var out = html
        out = DANGEROUS_BLOCKS.replace(out, "")
        out = DANGEROUS_SINGLE.replace(out, "")
        out = EVENT_ATTR.replace(out, "")
        out = JS_URL.replace(out, "\$1=\"#\"")
        return out
    }

    /** Warna dalam format "#RRGGBB". */
    fun buildDocument(
        bodyHtml: String,
        textColor: String,
        mutedColor: String,
        linkColor: String,
        lineColor: String
    ): String {
        var safe = sanitize(bodyHtml.replace("\r\n", "\n"))
        // Jika tidak ada tag blok sama sekali, pertahankan baris baru yang diketik guru.
        if (!BLOCK_LEVEL.containsMatchIn(safe)) {
            safe = safe.replace("\n", "<br>")
        }
        return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
html, body { margin: 0; padding: 0; background: transparent; }
body {
  color: $textColor;
  font-family: sans-serif;
  font-size: 16px;
  line-height: 1.65;
  overflow-wrap: anywhere;
  word-wrap: break-word;
}
p { margin: 0 0 12px 0; }
h1, h2, h3, h4, h5, h6 { line-height: 1.3; margin: 18px 0 8px 0; }
h1 { font-size: 1.5em; } h2 { font-size: 1.35em; } h3 { font-size: 1.2em; }
ul, ol { margin: 0 0 12px 0; padding-left: 22px; }
li { margin-bottom: 4px; }
a { color: $linkColor; }
img, video { max-width: 100%; height: auto; border-radius: 8px; }
table { border-collapse: collapse; max-width: 100%; display: block; overflow-x: auto; margin: 8px 0 14px 0; }
th, td { border: 1px solid $lineColor; padding: 6px 10px; text-align: left; }
th { font-weight: 700; }
blockquote { border-left: 3px solid $linkColor; margin: 8px 0; padding: 2px 12px; color: $mutedColor; }
pre, code { background: rgba(127,127,127,0.16); border-radius: 6px; padding: 2px 6px; white-space: pre-wrap; }
hr { border: 0; border-top: 1px solid $lineColor; margin: 14px 0; }
</style>
</head>
<body>$safe</body>
</html>
""".trimIndent()
    }
}
