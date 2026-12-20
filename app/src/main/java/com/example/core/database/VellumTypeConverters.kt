package com.example.core.database

import androidx.room.TypeConverter

enum class DocumentType {
    NOTE,
    PDF,
    DOCX,
    VOICE
}

enum class PageTemplate {
    BLANK,
    RULED,
    NARROW_RULED,
    DOTTED,
    GRID,
    CORNELL,
    CHECKLIST,
    ISOMETRIC
}

class VellumTypeConverters {
    @TypeConverter
    fun fromDocumentType(value: DocumentType): String = value.name

    @TypeConverter
    fun toDocumentType(value: String): DocumentType =
        DocumentType.entries.find { it.name == value } ?: DocumentType.NOTE

    @TypeConverter
    fun fromPageTemplate(value: PageTemplate): String = value.name

    @TypeConverter
    fun toPageTemplate(value: String): PageTemplate =
        PageTemplate.entries.find { it.name == value } ?: PageTemplate.BLANK
}
