package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_formats")
data class FavoriteFormat(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sourceFormat: String,
    val targetFormat: String
)
