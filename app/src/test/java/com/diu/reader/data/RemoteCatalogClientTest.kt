package com.diu.reader.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteCatalogClientTest {

    @Test
    fun parseCatalog_readsBooksAndMetadata() {
        val sample = """
            {
              "version": 1,
              "updatedAt": "2026-11-30T13:20:00Z",
              "books": [
                {
                  "id": "goi_tin_2608",
                  "title": "Gói Tin 2608: Phía Sau Cổng Số 0",
                  "author": "Viết riêng cho Võ Hoàng Minh Nhật",
                  "subtitle": "Tháp 7 tầng OSI và vibe coding",
                  "badge": "Đặc biệt",
                  "contentUrl": "/api/books/goi_tin_2608.json",
                  "chapterCount": 7,
                  "wordCount": 3763,
                  "updatedAtMillis": 1796045400000
                }
              ]
            }
        """.trimIndent()

        val catalog = RemoteCatalogClient.parseCatalog(sample)
        assertEquals(1, catalog.version)
        assertEquals(1, catalog.books.size)
        assertEquals("goi_tin_2608", catalog.books[0].id)
        assertEquals("Đặc biệt", catalog.books[0].badge)
        assertEquals(
            "https://diu-books.vercel.app/api/books/goi_tin_2608.json",
            RemoteCatalogClient.resolveUrl("https://diu-books.vercel.app/", catalog.books[0].contentUrl)
        )
    }

    @Test
    fun parseBookContent_readsChaptersAndParagraphs() {
        val sample = """
            {
              "bookId": "goi_tin_2608",
              "chapters": [
                {
                  "index": 0,
                  "title": "Chương 1",
                  "paragraphs": ["Đoạn một.", "Đoạn hai."]
                }
              ]
            }
        """.trimIndent()

        val content = RemoteCatalogClient.parseBookContent(sample)
        assertEquals("goi_tin_2608", content.bookId)
        assertEquals(1, content.chapters.size)
        assertEquals(2, content.chapters[0].paragraphs.size)
    }
}
