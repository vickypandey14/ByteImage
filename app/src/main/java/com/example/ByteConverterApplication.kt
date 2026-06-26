package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.repository.ConversionRepository

class ByteConverterApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: ConversionRepository by lazy { ConversionRepository(database.conversionDao()) }

    override fun onCreate() {
        super.onCreate()
    }
}
