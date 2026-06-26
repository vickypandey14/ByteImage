package com.example.data.dao

import androidx.room.*
import com.example.data.model.ConversionHistory
import com.example.data.model.FavoriteFormat
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversionDao {
    // History Queries
    @Query("SELECT * FROM conversion_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ConversionHistory>>

    @Query("SELECT * FROM conversion_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentHistory(limit: Int): Flow<List<ConversionHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ConversionHistory)

    @Query("DELETE FROM conversion_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)

    @Query("DELETE FROM conversion_history")
    suspend fun clearHistory()

    // Favorite Format Queries
    @Query("SELECT * FROM favorite_formats")
    fun getAllFavorites(): Flow<List<FavoriteFormat>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteFormat)

    @Query("DELETE FROM favorite_formats WHERE sourceFormat = :source AND targetFormat = :target")
    suspend fun deleteFavorite(source: String, target: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_formats WHERE sourceFormat = :source AND targetFormat = :target LIMIT 1)")
    suspend fun isFavorite(source: String, target: String): Boolean
}
