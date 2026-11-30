package com.diu.reader.data

import com.diu.reader.model.BookSourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BookImporterTest {

    @Test
    fun importPlainText_splitsChaptersAndParagraphs() {
        val raw = """
            Chương 1: Khởi đầu

            Đêm đã xuống rất sâu trên con phố nhỏ.

            Ánh đèn vàng tỏa ra dịu nhẹ.

            Chương 2: Yên giấc

            Tiếng mưa rơi đều ngoài hiên nhà.
        """.trimIndent()

        val result = BookImporter.importStream(
            inputStream = ByteArrayInputStream(raw.toByteArray(StandardCharsets.UTF_8)),
            fileName = "Truyen_Dem.txt",
            nowMillis = 1_000L
        )

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(BookSourceType.TXT, success.meta.sourceType)
        assertEquals("Truyen Dem", success.meta.title)
        assertEquals(2, success.content.chapters.size)
        assertEquals("Chương 1: Khởi đầu", success.content.chapters[0].title)
        assertEquals(2, success.content.chapters[0].paragraphs.size)
        assertEquals("Chương 2: Yên giấc", success.content.chapters[1].title)
    }

    @Test
    fun importMarkdown_extractsHeadingsAndStripsInlineSyntax() {
        val md = """
            # Đêm Yên Bình

            Một đoạn **mở đầu** thật *dịu nhẹ*.

            ## Nhịp thở chậm

            > Hít vào bốn nhịp và thở ra sáu nhịp.
        """.trimIndent()

        val result = BookImporter.importMarkdown(md, "fallback.md", nowMillis = 2_000L)
        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals("Đêm Yên Bình", success.meta.title)
        assertEquals(2, success.content.chapters.size)
        assertEquals("Một đoạn mở đầu thật dịu nhẹ.", success.content.chapters[0].paragraphs[0])
        assertEquals("Nhịp thở chậm", success.content.chapters[1].title)
        assertEquals("Hít vào bốn nhịp và thở ra sáu nhịp.", success.content.chapters[1].paragraphs[0])
    }

    @Test
    fun importEpub_readsSpineOrderAndRejectsZipSlip() {
        val epubBytes = buildSampleEpub()
        val result = BookImporter.importStream(
            inputStream = ByteArrayInputStream(epubBytes),
            fileName = "giac_ngu.epub",
            nowMillis = 3_000L
        )

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(BookSourceType.EPUB, success.meta.sourceType)
        assertEquals("Hành Trình Đêm", success.meta.title)
        assertEquals("Minh An", success.meta.author)
        assertEquals(2, success.content.chapters.size)
        assertEquals("Chương Một", success.content.chapters[0].title)
        assertEquals("Đoạn đầu tiên rất êm dịu.", success.content.chapters[0].paragraphs.first())
        assertEquals("Chương Hai", success.content.chapters[1].title)
        assertNull(BookImporter.normalizeZipPath("../../etc/passwd"))
    }

    @Test
    fun importPastedText_emptyInputReturnsFailure() {
        val result = BookImporter.importPastedText("Tiêu đề", "", "   \n  ")
        assertTrue(result is ImportResult.Failure)
    }

    private fun buildSampleEpub(): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            fun add(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
            add(
                "META-INF/container.xml",
                """
                <?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent()
            )
            add(
                "OEBPS/content.opf",
                """
                <?xml version="1.0" encoding="utf-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:title>Hành Trình Đêm</dc:title>
                    <dc:creator>Minh An</dc:creator>
                  </metadata>
                  <manifest>
                    <item id="ch2" href="Text/ch2.xhtml" media-type="application/xhtml+xml"/>
                    <item id="ch1" href="Text/ch1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine>
                    <itemref idref="ch1"/>
                    <itemref idref="ch2"/>
                  </spine>
                </package>
                """.trimIndent()
            )
            add(
                "OEBPS/Text/ch1.xhtml",
                """
                <html><body><h1>Chương Một</h1><script>alert(1)</script><p>Đoạn đầu tiên rất êm dịu.</p></body></html>
                """.trimIndent()
            )
            add(
                "OEBPS/Text/ch2.xhtml",
                """
                <html><body><h1>Chương Hai</h1><p>Đoạn thứ hai khép lại đêm dài.</p></body></html>
                """.trimIndent()
            )
            add("../evil.xhtml", "<html><body><p>Should be ignored</p></body></html>")
        }
        return out.toByteArray()
    }
}
