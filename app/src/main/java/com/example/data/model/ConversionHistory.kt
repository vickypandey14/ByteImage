package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_history")
data class ConversionHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fileName: String,
    val originalSize: Long,
    val convertedSize: Long,
    val sourceFormat: String,
    val targetFormat: String,
    val originalUri: String,
    val convertedUri: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSuccess: Boolean,
    val errorMessage: String? = null
)
