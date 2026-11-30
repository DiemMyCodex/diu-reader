package com.diu.reader.data

import com.diu.reader.model.BookChapter
import com.diu.reader.model.BookContent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LibraryStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun loadLibrary_seedsFiveStoriesOnceAndPersistsDeletions() = runTest {
        val store = LibraryStore(tempFolder.newFolder("diu_lib"))

        val initial = store.loadLibrary(nowMillis = 10_000L)
        assertEquals(5, initial.size)
        val firstId = initial.first().id
        val content = store.loadBookContent(firstId)
        assertNotNull(content)
        assertTrue(content!!.chapters.isNotEmpty())

        val afterDelete = store.deleteBook(firstId)
        assertEquals(4, afterDelete.size)
        assertNull(store.loadBookContent(firstId))
        assertTrue(firstId in store.getDeletedBookIds())

        val reloaded = store.loadLibrary(nowMillis = 20_000L)
        assertEquals(4, reloaded.size)
    }

    @Test
    fun upsertSyncedBook_addsNewBookAndPreservesProgressOnUpdate() = runTest {
        val store = LibraryStore(tempFolder.newFolder("diu_sync"))
        store.loadLibrary(nowMillis = 10_000L)

        val entry = RemoteBookEntry(
            id = "goi_tin_2608",
            title = "Gói Tin 2608",
            author = "Nhật",
            subtitle = "QTMMT",
            badge = "Đặc biệt",
            contentUrl = "/api/books/goi_tin_2608.json",
            chapterCount = 2,
            wordCount = 200,
            updatedAtMillis = 50_000L
        )
        val content = BookContent(
            bookId = "goi_tin_2608",
            chapters = listOf(
                BookChapter(0, "Chương 1", listOf("Đoạn 1", "Đoạn 2")),
                BookChapter(1, "Chương 2", listOf("Đoạn 3", "Đoạn 4"))
            )
        )

        val added = store.upsertSyncedBook(entry, content, nowMillis = 50_000L)
        assertTrue(added.wasNew)
        assertEquals("goi_tin_2608", added.books.first().id)
        assertTrue(added.books.first().isNew)

        val progressed = store.updateProgress(
            bookId = "goi_tin_2608",
            chapterIndex = 1,
            paragraphIndex = 1,
            chapterParagraphCount = 2,
            openedAtMillis = 60_000L
        )
        assertFalse(progressed.first { it.id == "goi_tin_2608" }.isNew)

        val updated = store.upsertSyncedBook(
            entry.copy(title = "Gói Tin 2608 (Bản mới)", updatedAtMillis = 70_000L),
            content,
            nowMillis = 70_000L
        )
        assertFalse(updated.wasNew)
        val merged = updated.books.first { it.id == "goi_tin_2608" }
        assertEquals("Gói Tin 2608 (Bản mới)", merged.title)
        assertEquals(1, merged.currentChapterIndex)
        assertEquals(1, merged.currentParagraphIndex)
    }
}
