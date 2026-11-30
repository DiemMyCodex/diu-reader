package com.diu.reader.data

import com.diu.reader.model.BookChapter
import com.diu.reader.model.BookContent
import com.diu.reader.model.BookMeta
import com.diu.reader.model.BookSourceType
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

sealed interface ImportResult {
    data class Success(val meta: BookMeta, val content: BookContent) : ImportResult
    data class Failure(val reason: String) : ImportResult
}

object BookImporter {
    private const val MAX_UNCOMPRESSED_BYTES = 25 * 1024 * 1024
    private const val MAX_SINGLE_ENTRY_BYTES = 6 * 1024 * 1024
    private const val CHUNK_CHAR_LIMIT = 5_500

    private val chapterHeadingRegex = Regex(
        pattern = "^(?:chương|chuong|phần|phan|hồi|hoi|chapter|part|book|act)\\s+[\\dIVXLCDM]+(?:[\\s:·.\\-–—].*)?$",
        option = RegexOption.IGNORE_CASE
    )

    fun importStream(
        inputStream: InputStream,
        fileName: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ImportResult {
        val cleanName = fileName.trim().ifBlank { "Sách chưa đặt tên.txt" }
        val ext = cleanName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "epub" -> importEpub(inputStream, cleanName, nowMillis)
            "md", "markdown" -> {
                val raw = readLimitedText(inputStream)
                    ?: return ImportResult.Failure("File quá lớn (giới hạn 25 MB).")
                importMarkdown(raw, stripExtension(cleanName), nowMillis)
            }
            "txt", "text", "" -> {
                val raw = readLimitedText(inputStream)
                    ?: return ImportResult.Failure("File quá lớn (giới hạn 25 MB).")
                importPlainText(raw, stripExtension(cleanName), BookSourceType.TXT, nowMillis)
            }
            else -> {
                val raw = readLimitedText(inputStream)
                    ?: return ImportResult.Failure("File quá lớn (giới hạn 25 MB).")
                importPlainText(raw, stripExtension(cleanName), BookSourceType.TXT, nowMillis)
            }
        }
    }

    fun importPastedText(
        title: String,
        author: String,
        rawText: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ImportResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ImportResult.Failure("Nội dung đang trống, hãy dán ít nhất một đoạn văn.")
        }
        val safeTitle = title.trim().ifBlank {
            trimmed.lineSequence().firstOrNull { it.isNotBlank() }?.take(48)?.trim()
                ?: "Ghi chú ban đêm"
        }
        val safeAuthor = author.trim().ifBlank { "Tự nhập" }
        return importPlainText(
            raw = trimmed,
            title = safeTitle,
            sourceType = BookSourceType.PASTED,
            nowMillis = nowMillis,
            authorOverride = safeAuthor
        )
    }

    fun importMarkdown(
        raw: String,
        title: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ImportResult {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines()
        val sections = mutableListOf<Pair<String, MutableList<String>>>()
        var currentTitle = title.ifBlank { "Nội dung" }
        var currentLines = mutableListOf<String>()
        var extractedBookTitle = title

        fun flushSection() {
            val paragraphs = buildParagraphs(currentLines.joinToString("\n"))
                .map { cleanMarkdownInline(it) }
                .filter { it.isNotBlank() }
            if (paragraphs.isNotEmpty()) {
                sections.add(currentTitle to paragraphs.toMutableList())
            }
            currentLines = mutableListOf()
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("# ") && sections.isEmpty() && currentLines.isEmpty()) {
                val h1 = cleanMarkdownInline(trimmed.removePrefix("# ").trim())
                if (h1.isNotBlank()) {
                    extractedBookTitle = h1
                    currentTitle = h1
                }
            } else if (trimmed.startsWith("# ") || trimmed.startsWith("## ")) {
                flushSection()
                currentTitle = cleanMarkdownInline(trimmed.trimStart('#').trim())
                    .ifBlank { "Phần ${sections.size + 1}" }
            } else if (trimmed == "---" || trimmed == "***") {
                currentLines.add("")
            } else {
                currentLines.add(line.removePrefix("> "))
            }
        }
        flushSection()

        val chapters = normalizeChapters(sections.map { it.first to it.second.toList() }, extractedBookTitle)
        if (chapters.isEmpty()) {
            return ImportResult.Failure("Không tìm thấy nội dung chữ trong file Markdown.")
        }
        return finalizeBook(
            title = extractedBookTitle.ifBlank { "Sách Markdown" },
            author = "Tệp Markdown",
            sourceType = BookSourceType.MARKDOWN,
            chapters = chapters,
            nowMillis = nowMillis
        )
    }

    fun importPlainText(
        raw: String,
        title: String,
        sourceType: BookSourceType = BookSourceType.TXT,
        nowMillis: Long = System.currentTimeMillis(),
        authorOverride: String? = null
    ): ImportResult {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) {
            return ImportResult.Failure("File văn bản đang trống.")
        }

        val rawParagraphs = buildParagraphs(normalized)
        if (rawParagraphs.isEmpty()) {
            return ImportResult.Failure("Không tìm thấy đoạn văn hợp lệ.")
        }

        val sections = mutableListOf<Pair<String, MutableList<String>>>()
        var currentHeading = "Phần 1"
        var currentParagraphs = mutableListOf<String>()
        var detectedHeadingCount = 0

        for (para in rawParagraphs) {
            val singleLine = para.replace('\n', ' ').trim()
            if (singleLine.length <= 90 && chapterHeadingRegex.matches(singleLine)) {
                if (currentParagraphs.isNotEmpty()) {
                    sections.add(currentHeading to currentParagraphs)
                    currentParagraphs = mutableListOf()
                }
                currentHeading = singleLine
                detectedHeadingCount++
            } else {
                currentParagraphs.add(para)
            }
        }
        if (currentParagraphs.isNotEmpty()) {
            sections.add(
                (if (detectedHeadingCount == 0 && sections.isEmpty()) title.ifBlank { "Nội dung" } else currentHeading) to currentParagraphs
            )
        }

        val chapters = normalizeChapters(sections.map { it.first to it.second.toList() }, title)
        val author = authorOverride ?: when (sourceType) {
            BookSourceType.TXT -> "Tệp TXT"
            BookSourceType.PASTED -> "Tự nhập"
            else -> "Tệp cá nhân"
        }
        return finalizeBook(
            title = title.ifBlank { "Sách mới" },
            author = author,
            sourceType = sourceType,
            chapters = chapters,
            nowMillis = nowMillis
        )
    }

    private fun importEpub(
        inputStream: InputStream,
        fileName: String,
        nowMillis: Long
    ): ImportResult {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0

        try {
            ZipInputStream(inputStream).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val normalizedName = normalizeZipPath(entry.name)
                    if (normalizedName == null || entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val lower = normalizedName.lowercase(Locale.ROOT)
                    val isUseful = lower == "meta-inf/container.xml" ||
                        lower.endsWith(".opf") ||
                        lower.endsWith(".ncx") ||
                        lower.endsWith(".xhtml") ||
                        lower.endsWith(".html") ||
                        lower.endsWith(".htm")
                    if (!isUseful) {
                        zis.closeEntry()
                        continue
                    }
                    val data = readZipEntryBounded(zis, MAX_SINGLE_ENTRY_BYTES)
                        ?: return ImportResult.Failure("File EPUB chứa mục vượt quá giới hạn an toàn.")
                    totalBytes += data.size
                    if (totalBytes > MAX_UNCOMPRESSED_BYTES) {
                        return ImportResult.Failure("File EPUB quá lớn (giới hạn 25 MB nội dung chữ).")
                    }
                    entries[normalizedName] = data
                    zis.closeEntry()
                }
            }
        } catch (e: Exception) {
            return ImportResult.Failure("Không thể giải nén file EPUB: ${e.message ?: "định dạng lỗi"}")
        }

        if (entries.isEmpty()) {
            return ImportResult.Failure("File EPUB không chứa dữ liệu sách hợp lệ.")
        }

        val fallbackTitle = stripExtension(fileName)
        var bookTitle = fallbackTitle
        var bookAuthor = "Sách EPUB"

        val opfPath = findOpfPath(entries)
        val orderedContentPaths = mutableListOf<String>()

        if (opfPath != null && entries.containsKey(opfPath)) {
            val opfBytes = entries.getValue(opfPath)
            val opfDoc = Jsoup.parse(
                String(opfBytes, StandardCharsets.UTF_8),
                "",
                Parser.xmlParser()
            )
            opfDoc.allElements.firstOrNull { el ->
                val tag = el.tagName().lowercase(Locale.ROOT)
                tag == "title" || tag.endsWith(":title")
            }?.text()?.trim()?.takeIf { it.isNotBlank() }?.let {
                bookTitle = it
            }
            opfDoc.allElements.firstOrNull { el ->
                val tag = el.tagName().lowercase(Locale.ROOT)
                tag == "creator" || tag.endsWith(":creator")
            }?.text()?.trim()?.takeIf { it.isNotBlank() }?.let {
                bookAuthor = it
            }

            val opfDir = opfPath.substringBeforeLast('/', "")
            val manifestById = linkedMapOf<String, String>()
            for (item in opfDoc.select("manifest > item")) {
                val id = item.attr("id").trim()
                val href = item.attr("href").trim()
                val mediaType = item.attr("media-type").lowercase(Locale.ROOT)
                val looksLikeDoc = mediaType.contains("html") ||
                    href.endsWith(".xhtml", ignoreCase = true) ||
                    href.endsWith(".html", ignoreCase = true) ||
                    href.endsWith(".htm", ignoreCase = true)
                if (id.isNotBlank() && href.isNotBlank() && looksLikeDoc) {
                    resolveRelativePath(opfDir, href)?.let { resolved ->
                        manifestById[id] = resolved
                    }
                }
            }

            for (itemRef in opfDoc.select("spine > itemref")) {
                val idRef = itemRef.attr("idref").trim()
                val resolved = manifestById[idRef] ?: continue
                if (entries.containsKey(resolved) && resolved !in orderedContentPaths) {
                    orderedContentPaths.add(resolved)
                }
            }
        }

        if (orderedContentPaths.isEmpty()) {
            entries.keys
                .filter { key ->
                    val l = key.lowercase(Locale.ROOT)
                    l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")
                }
                .sorted()
                .forEach { orderedContentPaths.add(it) }
        }

        val rawSections = mutableListOf<Pair<String, List<String>>>()
        for ((idx, path) in orderedContentPaths.withIndex()) {
            val bytes = entries[path] ?: continue
            val html = String(bytes, StandardCharsets.UTF_8)
            val doc = Jsoup.parse(html)
            val extracted = extractHtmlChapter(doc, defaultTitle = "Chương ${idx + 1}")
            if (extracted.second.isNotEmpty()) {
                rawSections.add(extracted)
            }
        }

        val chapters = normalizeChapters(rawSections, bookTitle)
        if (chapters.isEmpty()) {
            return ImportResult.Failure("Không trích xuất được đoạn chữ nào từ file EPUB.")
        }

        return finalizeBook(
            title = bookTitle.ifBlank { fallbackTitle },
            author = bookAuthor.ifBlank { "Sách EPUB" },
            sourceType = BookSourceType.EPUB,
            chapters = chapters,
            nowMillis = nowMillis
        )
    }

    private fun findOpfPath(entries: Map<String, ByteArray>): String? {
        val containerBytes = entries.entries.firstOrNull {
            it.key.equals("META-INF/container.xml", ignoreCase = true)
        }?.value
        if (containerBytes != null) {
            val doc = Jsoup.parse(
                String(containerBytes, StandardCharsets.UTF_8),
                "",
                Parser.xmlParser()
            )
            val fullPath = doc.selectFirst("rootfile")?.attr("full-path")?.trim()
            if (!fullPath.isNullOrBlank()) {
                val normalized = normalizeZipPath(fullPath)
                if (normalized != null && entries.containsKey(normalized)) {
                    return normalized
                }
            }
        }
        return entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
    }

    private fun extractHtmlChapter(doc: Document, defaultTitle: String): Pair<String, List<String>> {
        doc.select("script, style, noscript, svg, nav").remove()
        val heading = doc.selectFirst("h1, h2, h3")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?: doc.title().trim().takeIf { it.isNotBlank() }
            ?: defaultTitle

        val paragraphs = mutableListOf<String>()
        val body = doc.body() ?: return heading to emptyList()
        val blocks = body.select("h1, h2, h3, h4, p, blockquote, li")
        for (el in blocks) {
            if (el.select("p, blockquote, li").size > 1) continue
            val text = cleanWhitespace(el.text())
            if (text.isBlank()) continue
            if (paragraphs.isEmpty() && text.equals(heading, ignoreCase = true)) continue
            paragraphs.add(text)
        }

        if (paragraphs.isEmpty()) {
            val fallback = buildParagraphs(body.wholeText())
            paragraphs.addAll(fallback)
        }
        return heading to paragraphs
    }

    private fun normalizeChapters(
        sections: List<Pair<String, List<String>>>,
        fallbackTitle: String
    ): List<BookChapter> {
        val result = mutableListOf<BookChapter>()
        for ((sectionTitle, paras) in sections) {
            val cleaned = paras.map { cleanWhitespace(it) }.filter { it.isNotBlank() }
            if (cleaned.isEmpty()) continue

            val totalChars = cleaned.sumOf { it.length }
            if (totalChars <= CHUNK_CHAR_LIMIT) {
                result.add(
                    BookChapter(
                        index = result.size,
                        title = sectionTitle.ifBlank { fallbackTitle.ifBlank { "Phần ${result.size + 1}" } },
                        paragraphs = cleaned
                    )
                )
            } else {
                var part = 1
                var bucket = mutableListOf<String>()
                var bucketChars = 0
                for (p in cleaned) {
                    if (bucket.isNotEmpty() && bucketChars + p.length > CHUNK_CHAR_LIMIT) {
                        result.add(
                            BookChapter(
                                index = result.size,
                                title = "$sectionTitle (Phần $part)",
                                paragraphs = bucket
                            )
                        )
                        part++
                        bucket = mutableListOf()
                        bucketChars = 0
                    }
                    bucket.add(p)
                    bucketChars += p.length
                }
                if (bucket.isNotEmpty()) {
                    val label = if (part == 1) sectionTitle else "$sectionTitle (Phần $part)"
                    result.add(
                        BookChapter(
                            index = result.size,
                            title = label,
                            paragraphs = bucket
                        )
                    )
                }
            }
        }
        return result
    }

    private fun finalizeBook(
        title: String,
        author: String,
        sourceType: BookSourceType,
        chapters: List<BookChapter>,
        nowMillis: Long
    ): ImportResult.Success {
        val id = "book_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val words = chapters.sumOf { ch ->
            ch.paragraphs.sumOf { p ->
                p.split(Regex("\\s+")).count { it.isNotBlank() }
            }
        }
        val subtitle = chapters.firstOrNull()?.paragraphs?.firstOrNull()?.take(96).orEmpty()
        val meta = BookMeta(
            id = id,
            title = title.trim(),
            author = author.trim(),
            subtitle = subtitle,
            sourceType = sourceType,
            chapterCount = chapters.size,
            wordCount = words,
            addedAtMillis = nowMillis,
            lastOpenedAtMillis = nowMillis
        )
        return ImportResult.Success(
            meta = meta,
            content = BookContent(bookId = id, chapters = chapters)
        )
    }

    private fun buildParagraphs(raw: String): List<String> {
        val blocks = raw.split(Regex("\\n\\s*\\n+"))
        val out = mutableListOf<String>()
        for (block in blocks) {
            val cleaned = block.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
                .let { cleanWhitespace(it) }
            if (cleaned.isNotBlank()) {
                out.add(cleaned)
            }
        }
        if (out.size <= 1 && raw.count { it == '\n' } >= 4) {
            val byLine = raw.lines()
                .map { cleanWhitespace(it) }
                .filter { it.isNotBlank() }
            if (byLine.size > out.size) {
                return byLine
            }
        }
        return out
    }

    private fun cleanMarkdownInline(text: String): String {
        return text
            .replace(Regex("!\\[([^\\]]*)]\\([^)]*\\)"), "$1")
            .replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("__([^_]+)__"), "$1")
            .replace(Regex("(?<!\\w)\\*([^*]+)\\*(?!\\w)"), "$1")
            .replace(Regex("(?<!\\w)_([^_]+)_(?!\\w)"), "$1")
            .let { cleanWhitespace(it) }
    }

    private fun cleanWhitespace(text: String): String =
        text.replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()

    private fun stripExtension(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringBeforeLast('.')
        return base.replace('_', ' ').replace('-', ' ').trim().ifBlank { "Sách mới" }
    }

    internal fun normalizeZipPath(rawPath: String): String? {
        val decoded = try {
            URLDecoder.decode(rawPath.substringBefore('#'), StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            rawPath.substringBefore('#')
        }
        val parts = decoded.replace('\\', '/').split('/')
        val stack = ArrayDeque<String>()
        for (part in parts) {
            when {
                part.isEmpty() || part == "." -> continue
                part == ".." -> {
                    if (stack.isEmpty()) return null
                    stack.removeLast()
                }
                else -> stack.addLast(part)
            }
        }
        if (stack.isEmpty()) return null
        return stack.joinToString("/")
    }

    private fun resolveRelativePath(baseDir: String, href: String): String? {
        val combined = if (baseDir.isBlank()) href else "$baseDir/$href"
        return normalizeZipPath(combined)
    }

    private fun readLimitedText(inputStream: InputStream): String? {
        val bytes = readZipEntryBounded(inputStream, MAX_UNCOMPRESSED_BYTES) ?: return null
        val text = String(bytes, StandardCharsets.UTF_8)
        return text.removePrefix("\uFEFF")
    }

    private fun readZipEntryBounded(inputStream: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
