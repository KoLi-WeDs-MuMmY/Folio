package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_templates")
data class CustomTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val baseTemplate: PageTemplate = PageTemplate.RULED,
    val paperColorHex: String = "#FAF8F3",
    val lineColorHex: String = "#CFC8B8",
    val lineOpacity: Float = 0.8f,
    val spacing: Float = 44f,
    val showMargin: Boolean = true,
    val marginColorHex: String = "#B06756",
    val backgroundImagePath: String? = null,
    val advancedConfigJson: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
