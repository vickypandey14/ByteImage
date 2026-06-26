package com.example.data.repository

import com.example.data.dao.ConversionDao
import com.example.data.model.ConversionHistory
import com.example.data.model.FavoriteFormat
import kotlinx.coroutines.flow.Flow

class ConversionRepository(private val conversionDao: ConversionDao) {
    val allHistory: Flow<List<ConversionHistory>> = conversionDao.getAllHistory()
    val recentHistory: Flow<List<ConversionHistory>> = conversionDao.getRecentHistory(5)
    val allFavorites: Flow<List<FavoriteFormat>> = conversionDao.getAllFavorites()

    suspend fun insertHistory(history: ConversionHistory) {
        conversionDao.insertHistory(history)
    }

    suspend fun deleteHistoryById(id: Int) {
        conversionDao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        conversionDao.clearHistory()
    }

    suspend fun insertFavorite(favorite: FavoriteFormat) {
        conversionDao.insertFavorite(favorite)
    }

    suspend fun deleteFavorite(source: String, target: String) {
        conversionDao.deleteFavorite(source, target)
    }

    suspend fun isFavorite(source: String, target: String): Boolean {
        return conversionDao.isFavorite(source, target)
    }
}
