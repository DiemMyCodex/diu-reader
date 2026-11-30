package com.diu.reader.data

import com.diu.reader.model.BookContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

@Serializable
data class RemoteBookEntry(
    val id: String,
    val title: String,
    val author: String,
    val subtitle: String = "",
    val badge: String = "Kho Dịu",
    val contentUrl: String,
    val chapterCount: Int = 0,
    val wordCount: Int = 0,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class RemoteCatalog(
    val version: Int = 1,
    val updatedAt: String = "",
    val books: List<RemoteBookEntry> = emptyList()
)

object RemoteCatalogClient {
    const val DEFAULT_BASE_URL = "https://diu-books.vercel.app"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_RESPONSE_BYTES = 10 * 1024 * 1024

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun resolveUrl(baseUrl: String, pathOrUrl: String): String {
        val trimmed = pathOrUrl.trim()
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed
        }
        val cleanBase = baseUrl.trimEnd('/')
        val cleanPath = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return "$cleanBase$cleanPath"
    }

    fun parseCatalog(jsonText: String): RemoteCatalog =
        json.decodeFromString<RemoteCatalog>(jsonText)

    fun parseBookContent(jsonText: String): BookContent =
        json.decodeFromString<BookContent>(jsonText)

    suspend fun fetchCatalog(baseUrl: String = DEFAULT_BASE_URL): Result<RemoteCatalog> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = resolveUrl(baseUrl, "/api/catalog.json")
                val body = httpGetText(url)
                parseCatalog(body)
            }
        }

    suspend fun fetchBookContent(
        contentUrl: String,
        baseUrl: String = DEFAULT_BASE_URL
    ): Result<BookContent> = withContext(Dispatchers.IO) {
        runCatching {
            val url = resolveUrl(baseUrl, contentUrl)
            val body = httpGetText(url)
            parseBookContent(body)
        }
    }

    private fun httpGetText(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "DiuReader/1.1 (Android)")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Máy chủ trả mã lỗi HTTP $code")
            }
            connection.inputStream.use { stream ->
                return readBoundedUtf8(stream)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun readBoundedUtf8(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > MAX_RESPONSE_BYTES) {
                throw IllegalStateException("Dữ liệu vượt quá giới hạn an toàn 10 MB")
            }
            out.write(buf, 0, read)
        }
        return String(out.toByteArray(), StandardCharsets.UTF_8)
    }
}
