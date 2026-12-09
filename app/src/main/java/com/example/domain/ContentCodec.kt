package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.domain.model.CsvStudentRow

@Immutable
data class ParsedMateriContent(
    val cleanBody: String,
    val slideUrl: String,
    val imageUrl: String,
    val audioUrl: String,
    val isActive: Boolean
)

@Immutable
data class ParsedTaskContent(
    val cleanDesc: String,
    val videoLink: String,
    val isActive: Boolean
)

object ContentCodec {
    private val COURSE_INACTIVE_PREFIX = Regex("^\\[Nonaktif]\\s*", RegexOption.IGNORE_CASE)
    private val MODULE_TEST_PREFIX = Regex("^\\[Tes Modul]\\s*", RegexOption.IGNORE_CASE)
    private val META_SLIDE = Regex("^\\[Slide]\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val META_IMAGE = Regex("^\\[Gambar]\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val META_AUDIO = Regex("^\\[Audio]\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val META_STATUS = Regex("^\\[Status]\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE)

    fun parseCourseName(raw: String): Pair<String, Boolean> {
        val trimmed = raw.trim()
        return if (COURSE_INACTIVE_PREFIX.containsMatchIn(trimmed)) {
            trimmed.replaceFirst(COURSE_INACTIVE_PREFIX, "").trim() to false
        } else {
            trimmed to true
        }
    }

    fun encodeCourseName(name: String, isActive: Boolean): String {
        val clean = name.trim().replaceFirst(COURSE_INACTIVE_PREFIX, "").trim()
        return if (isActive) clean else "[Nonaktif] $clean"
    }

    fun parseExamTitle(raw: String): Pair<String, Boolean> {
        val trimmed = raw.trim()
        return if (MODULE_TEST_PREFIX.containsMatchIn(trimmed)) {
            trimmed.replaceFirst(MODULE_TEST_PREFIX, "").trim() to true
        } else {
            trimmed to false
        }
    }

    fun encodeExamTitle(title: String, isModuleTest: Boolean): String {
        val clean = title.trim().replaceFirst(MODULE_TEST_PREFIX, "").trim()
        return if (isModuleTest) "[Tes Modul] $clean" else clean
    }

    fun parseMateriBody(rawBody: String?): ParsedMateriContent {
        if (rawBody.isNullOrBlank()) {
            return ParsedMateriContent("", "", "", "", true)
        }
        var slideUrl = ""
        var imageUrl = ""
        var audioUrl = ""
        var isActive = true
        val bodyLines = mutableListOf<String>()

        rawBody.replace("\r\n", "\n").split("\n").forEach { line ->
            val trimmed = line.trim()
            val slideMatch = META_SLIDE.matchEntire(trimmed)
            val imageMatch = META_IMAGE.matchEntire(trimmed)
            val audioMatch = META_AUDIO.matchEntire(trimmed)
            val statusMatch = META_STATUS.matchEntire(trimmed)

            when {
                slideMatch != null -> slideUrl = slideMatch.groupValues[1].trim()
                imageMatch != null -> imageUrl = imageMatch.groupValues[1].trim()
                audioMatch != null -> audioUrl = audioMatch.groupValues[1].trim()
                statusMatch != null -> {
                    val v = statusMatch.groupValues[1].trim()
                    isActive = !v.equals("Nonaktif", ignoreCase = true)
                }
                else -> bodyLines.add(line)
            }
        }

        val cleanBody = bodyLines.joinToString("\n").trimEnd()
        return ParsedMateriContent(
            cleanBody = cleanBody,
            slideUrl = slideUrl,
            imageUrl = imageUrl,
            audioUrl = audioUrl,
            isActive = isActive
        )
    }

    fun encodeMateriBody(
        body: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean
    ): String {
        // Strip any pre-existing metadata markers first
        val clean = parseMateriBody(body).cleanBody.trim()
        val meta = buildList {
            slideUrl.trim().takeIf { it.isNotEmpty() }?.let { add("[Slide]: $it") }
            imageUrl.trim().takeIf { it.isNotEmpty() }?.let { add("[Gambar]: $it") }
            audioUrl.trim().takeIf { it.isNotEmpty() }?.let { add("[Audio]: $it") }
            if (!isActive) add("[Status]: Nonaktif")
        }
        return when {
            meta.isEmpty() -> clean
            clean.isEmpty() -> meta.joinToString("\n")
            else -> clean + "\n\n" + meta.joinToString("\n")
        }
    }

    private val TASK_LINK_LINE = Regex("^@link:\\s*(https?://\\S+)$", RegexOption.IGNORE_CASE)

    fun parseTaskContent(rawDesc: String?): ParsedTaskContent {
        if (rawDesc.isNullOrBlank()) return ParsedTaskContent("", "", true)
        var videoLink = ""
        var isActive = true
        val lines = mutableListOf<String>()
        rawDesc.replace("\r\n", "\n").split("\n").forEach { line ->
            val trimmed = line.trim()
            val linkMatch = TASK_LINK_LINE.matchEntire(trimmed)
            val statusMatch = META_STATUS.matchEntire(trimmed)
            when {
                linkMatch != null && videoLink.isEmpty() -> {
                    videoLink = linkMatch.groupValues[1].trim()
                }
                statusMatch != null -> {
                    val v = statusMatch.groupValues[1].trim()
                    isActive = !v.equals("Nonaktif", ignoreCase = true)
                }
                else -> lines.add(line)
            }
        }
        return ParsedTaskContent(
            cleanDesc = lines.joinToString("\n").trim(),
            videoLink = videoLink,
            isActive = isActive
        )
    }

    fun parseTaskDesc(rawDesc: String?): Pair<String, String> {
        val parsed = parseTaskContent(rawDesc)
        return parsed.cleanDesc to parsed.videoLink
    }

    fun encodeTaskDesc(cleanDesc: String, videoLink: String, isActive: Boolean = true): String {
        val clean = parseTaskContent(cleanDesc).cleanDesc.trim()
        val link = videoLink.trim()
            .removePrefix("@link:")
            .trim()
        val meta = buildList {
            if (link.isNotEmpty()) add("@link:$link")
            if (!isActive) add("[Status]: Nonaktif")
        }
        return when {
            meta.isEmpty() -> clean
            clean.isEmpty() -> meta.joinToString("\n")
            else -> clean + "\n\n" + meta.joinToString("\n")
        }
    }

    fun normalizeKelas(raw: String): String {
        val cleaned = raw.trim().uppercase()
            .replace("KELAS", "")
            .trim()
        return when (cleaned) {
            "7", "VII" -> "VII"
            "8", "VIII" -> "VIII"
            "9", "IX" -> "IX"
            else -> ""
        }
    }

    fun parseStudentsCsv(rawCsv: String, existingNis: Set<String>): List<CsvStudentRow> {
        val cleanedText = rawCsv.removePrefix("\uFEFF").trim()
        if (cleanedText.isBlank()) return emptyList()

        val lines = cleanedText.replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()

        // Detect delimiter from header/first line
        val sample = lines.first()
        val delimiter = when {
            sample.count { it == ';' } >= sample.count { it == ',' } && sample.contains(';') -> ';'
            sample.contains('\t') -> '\t'
            else -> ','
        }

        val seenNis = existingNis.map { it.trim().lowercase() }.toMutableSet()
        val out = mutableListOf<CsvStudentRow>()

        lines.forEachIndexed { idx, line ->
            val cols = parseCsvLine(line, delimiter).map { it.trim() }
            val firstCol = cols.getOrNull(0).orEmpty().lowercase()
            val secondCol = cols.getOrNull(1).orEmpty().lowercase()
            // Skip header row
            if (idx == 0 && (firstCol.contains("nama") || firstCol == "name") &&
                (secondCol.contains("nis") || secondCol.contains("induk"))
            ) {
                return@forEachIndexed
            }

            val name = cols.getOrNull(0).orEmpty()
            val nis = cols.getOrNull(1).orEmpty()
            val rawKelas = cols.getOrNull(2).orEmpty().ifBlank { "VIII" }
            val kelas = normalizeKelas(rawKelas)
            val pass = cols.getOrNull(3).orEmpty().ifBlank { "siswa123" }

            val err = when {
                name.isBlank() -> "Nama kosong"
                nis.isBlank() -> "NIS kosong"
                kelas.isBlank() -> "Kelas '$rawKelas' tidak valid (VII/VIII/IX)"
                pass.length < 6 -> "Kata sandi < 6 karakter"
                !seenNis.add(nis.lowercase()) -> "NIS '$nis' duplikat / sudah terdaftar"
                else -> null
            }

            out.add(
                CsvStudentRow(
                    rowNumber = idx + 1,
                    name = name,
                    nis = nis,
                    kelas = kelas.ifBlank { rawKelas },
                    password = pass,
                    error = err
                )
            )
        }
        return out
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    fun sampleStudentCsvTemplate(): String =
        "Nama,NIS,Kelas,Kata Sandi\nAhmad Fauzi,2026101,VII,siswa123\nSiti Aisyah,2026102,VIII,siswa123\nMuhammad Rizki,2026103,IX,siswa123"
}
