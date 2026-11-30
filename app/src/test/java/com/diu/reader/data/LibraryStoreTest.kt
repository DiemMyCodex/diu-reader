package com.diu.reader.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

        val reloaded = store.loadLibrary(nowMillis = 20_000L)
        assertEquals(4, reloaded.size)
    }

    @Test
    fun updateProgress_updatesPositionAndSortsMostRecentFirst() = runTest {
        val store = LibraryStore(tempFolder.newFolder("diu_progress"))
        val books = store.loadLibrary(nowMillis = 10_000L)
        val target = books.last()

        val updated = store.updateProgress(
            bookId = target.id,
            chapterIndex = 1,
            paragraphIndex = 2,
            chapterParagraphCount = 4,
            openedAtMillis = 99_000L
        )

        assertEquals(target.id, updated.first().id)
        assertEquals(1, updated.first().currentChapterIndex)
        assertEquals(2, updated.first().currentParagraphIndex)
        assertTrue(updated.first().progressFraction > 0.5f)
    }
}
