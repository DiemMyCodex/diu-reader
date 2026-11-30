package com.diu.reader.data

import com.diu.reader.model.BookContent
import com.diu.reader.model.BookMeta
import com.diu.reader.model.LibraryIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class LibraryStore(
    private val rootDir: File
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val mutex = Mutex()
    private val indexFile: File get() = File(rootDir, "index.json")
    private val booksDir: File get() = File(rootDir, "books")

    suspend fun loadLibrary(nowMillis: Long = System.currentTimeMillis()): List<BookMeta> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                ensureDirs()
                var index = readIndexLocked()
                if (!index.seeded) {
                    val seeds = BuiltInStories.all(nowMillis)
                    for (seed in seeds) {
                        writeAtomic(bookFile(seed.meta.id), json.encodeToString(seed.content))
                    }
                    index = LibraryIndex(
                        seeded = true,
                        books = seeds.map { it.meta }
                    )
                    writeAtomic(indexFile, json.encodeToString(index))
                }
                sortBooks(index.books)
            }
        }

    suspend fun saveImportedBook(meta: BookMeta, content: BookContent): List<BookMeta> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                ensureDirs()
                writeAtomic(bookFile(meta.id), json.encodeToString(content))
                val index = readIndexLocked()
                val updated = listOf(meta) + index.books.filterNot { it.id == meta.id }
                val nextIndex = index.copy(seeded = true, books = updated)
                writeAtomic(indexFile, json.encodeToString(nextIndex))
                sortBooks(updated)
            }
        }

    suspend fun loadBookContent(bookId: String): BookContent? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = bookFile(bookId)
                if (!file.exists()) return@withLock null
                runCatching {
                    json.decodeFromString<BookContent>(file.readText())
                }.getOrNull()
            }
        }

    suspend fun updateProgress(
        bookId: String,
        chapterIndex: Int,
        paragraphIndex: Int,
        chapterParagraphCount: Int,
        openedAtMillis: Long = System.currentTimeMillis()
    ): List<BookMeta> = withContext(Dispatchers.IO) {
        mutex.withLock {
            ensureDirs()
            val index = readIndexLocked()
            val updated = index.books.map { book ->
                if (book.id != bookId) {
                    book
                } else {
                    val safeChapter = chapterIndex.coerceIn(0, (book.chapterCount - 1).coerceAtLeast(0))
                    val safePara = paragraphIndex.coerceAtLeast(0)
                    val progress = computeProgressFraction(
                        chapterIndex = safeChapter,
                        chapterCount = book.chapterCount,
                        paragraphIndex = safePara,
                        chapterParagraphCount = chapterParagraphCount
                    )
                    book.copy(
                        currentChapterIndex = safeChapter,
                        currentParagraphIndex = safePara,
                        progressFraction = progress,
                        lastOpenedAtMillis = openedAtMillis
                    )
                }
            }
            writeAtomic(indexFile, json.encodeToString(index.copy(books = updated)))
            sortBooks(updated)
        }
    }

    suspend fun deleteBook(bookId: String): List<BookMeta> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                ensureDirs()
                bookFile(bookId).delete()
                val index = readIndexLocked()
                val updated = index.books.filterNot { it.id == bookId }
                writeAtomic(indexFile, json.encodeToString(index.copy(books = updated)))
                sortBooks(updated)
            }
        }

    private fun ensureDirs() {
        if (!rootDir.exists()) rootDir.mkdirs()
        if (!booksDir.exists()) booksDir.mkdirs()
    }

    private fun bookFile(bookId: String): File = File(booksDir, "$bookId.json")

    private fun readIndexLocked(): LibraryIndex {
        if (!indexFile.exists()) return LibraryIndex()
        return runCatching {
            json.decodeFromString<LibraryIndex>(indexFile.readText())
        }.getOrDefault(LibraryIndex())
    }

    private fun writeAtomic(target: File, content: String) {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeText(content)
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    companion object {
        fun computeProgressFraction(
            chapterIndex: Int,
            chapterCount: Int,
            paragraphIndex: Int,
            chapterParagraphCount: Int
        ): Float {
            if (chapterCount <= 0) return 0f
            val withinChapter = if (chapterParagraphCount <= 1) {
                1f
            } else {
                paragraphIndex.toFloat() / (chapterParagraphCount - 1).toFloat()
            }.coerceIn(0f, 1f)
            return ((chapterIndex.toFloat() + withinChapter) / chapterCount.toFloat()).coerceIn(0f, 1f)
        }

        private fun sortBooks(books: List<BookMeta>): List<BookMeta> =
            books.sortedWith(
                compareByDescending<BookMeta> { it.lastOpenedAtMillis }
                    .thenByDescending { it.addedAtMillis }
            )
    }
}
