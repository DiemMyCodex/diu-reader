package com.diu.reader.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class BookSourceType(val badgeLabel: String) {
    BUILT_IN("Có sẵn"),
    CLOUD("Kho Dịu")
}

@Immutable
@Serializable
data class BookChapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>
)

@Immutable
@Serializable
data class BookContent(
    val bookId: String,
    val chapters: List<BookChapter>
)

@Immutable
@Serializable
data class BookMeta(
    val id: String,
    val title: String,
    val author: String,
    val subtitle: String = "",
    val badge: String = "",
    val sourceType: BookSourceType,
    val chapterCount: Int,
    val wordCount: Int,
    val currentChapterIndex: Int = 0,
    val currentParagraphIndex: Int = 0,
    val progressFraction: Float = 0f,
    val addedAtMillis: Long,
    val lastOpenedAtMillis: Long = 0L,
    val remoteUpdatedAtMillis: Long = 0L,
    val isNew: Boolean = false
) {
    val estimatedMinutes: Int
        get() = ((wordCount + 179) / 180).coerceAtLeast(1)

    val displayBadge: String
        get() = badge.ifBlank { sourceType.badgeLabel }
}

@Immutable
@Serializable
data class LibraryIndex(
    val seeded: Boolean = false,
    val books: List<BookMeta> = emptyList(),
    val deletedBookIds: List<String> = emptyList()
)
