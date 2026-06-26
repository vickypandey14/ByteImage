package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConversionHistory
import com.example.data.model.FavoriteFormat
import com.example.data.repository.ConversionRepository
import com.example.util.ImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ConversionViewModel(private val repository: ConversionRepository) : ViewModel() {

    // --- State declarations ---

    // Selected images
    private val _selectedImages = MutableStateFlow<List<Uri>>(emptyList())
    val selectedImages: StateFlow<List<Uri>> = _selectedImages.asStateFlow()

    // Loaded metadata for selected images
    private val _selectedImagesMetadata = MutableStateFlow<Map<Uri, ImageProcessor.ImageMetadata>>(emptyMap())
    val selectedImagesMetadata: StateFlow<Map<Uri, ImageProcessor.ImageMetadata>> = _selectedImagesMetadata.asStateFlow()

    // Conversions configuration
    private val _targetFormat = MutableStateFlow("PNG")
    val targetFormat: StateFlow<String> = _targetFormat.asStateFlow()

    private val _quality = MutableStateFlow(85)
    val quality: StateFlow<Int> = _quality.asStateFlow()

    private val _keepOriginalResolution = MutableStateFlow(true)
    val keepOriginalResolution: StateFlow<Boolean> = _keepOriginalResolution.asStateFlow()

    private val _resizeWidth = MutableStateFlow(1080)
    val resizeWidth: StateFlow<Int> = _resizeWidth.asStateFlow()

    private val _resizeHeight = MutableStateFlow(1080)
    val resizeHeight: StateFlow<Int> = _resizeHeight.asStateFlow()

    private val _customName = MutableStateFlow("")
    val customName: StateFlow<String> = _customName.asStateFlow()

    private val _removeMetadata = MutableStateFlow(true)
    val removeMetadata: StateFlow<Boolean> = _removeMetadata.asStateFlow()

    // Batch status queue
    data class QueueItem(
        val uri: Uri,
        val name: String,
        val size: Long,
        val progress: Float, // 0f to 1f
        val status: Status,
        val resultUri: Uri? = null,
        val resultSize: Long = 0,
        val error: String? = null
    ) {
        enum class Status { QUEUED, PROCESSING, SUCCESS, FAILED }
    }

    private val _conversionQueue = MutableStateFlow<List<QueueItem>>(emptyList())
    val conversionQueue: StateFlow<List<QueueItem>> = _conversionQueue.asStateFlow()

    private val _isConverting = MutableStateFlow(false)
    val isConverting: StateFlow<Boolean> = _isConverting.asStateFlow()

    // --- Database-backed States ---
    val conversionHistory: StateFlow<List<ConversionHistory>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<ConversionHistory>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteFormats: StateFlow<List<FavoriteFormat>> = repository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Language Preference (handled locally as memory/DB, standard UI flow)
    private val _currentLanguage = MutableStateFlow("English")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    // --- Actions & Setters ---

    fun selectImages(context: Context, uris: List<Uri>) {
        _selectedImages.value = uris
        viewModelScope.launch(Dispatchers.IO) {
            val metaMap = mutableMapOf<Uri, ImageProcessor.ImageMetadata>()
            uris.forEach { uri ->
                ImageProcessor.getImageMetadata(context, uri)?.let { meta ->
                    metaMap[uri] = meta
                }
            }
            _selectedImagesMetadata.value = metaMap
        }
    }

    fun addSelectedImage(context: Context, uri: Uri) {
        val currentList = _selectedImages.value.toMutableList()
        if (!currentList.contains(uri)) {
            currentList.add(uri)
            _selectedImages.value = currentList
            viewModelScope.launch(Dispatchers.IO) {
                ImageProcessor.getImageMetadata(context, uri)?.let { meta ->
                    val currentMeta = _selectedImagesMetadata.value.toMutableMap()
                    currentMeta[uri] = meta
                    _selectedImagesMetadata.value = currentMeta
                }
            }
        }
    }

    fun removeSelectedImage(uri: Uri) {
        _selectedImages.value = _selectedImages.value.filter { it != uri }
        val currentMeta = _selectedImagesMetadata.value.toMutableMap()
        currentMeta.remove(uri)
        _selectedImagesMetadata.value = currentMeta
    }

    fun clearSelection() {
        _selectedImages.value = emptyList()
        _selectedImagesMetadata.value = emptyMap()
        _conversionQueue.value = emptyList()
    }

    fun setTargetFormat(format: String) {
        _targetFormat.value = format
    }

    fun setQuality(quality: Int) {
        _quality.value = quality
    }

    fun setKeepOriginalResolution(keep: Boolean) {
        _keepOriginalResolution.value = keep
    }

    fun setResizeDimensions(width: Int, height: Int) {
        _resizeWidth.value = width
        _resizeHeight.value = height
    }

    fun setCustomName(name: String) {
        _customName.value = name
    }

    fun setRemoveMetadata(remove: Boolean) {
        _removeMetadata.value = remove
    }

    fun setLanguage(language: String) {
        _currentLanguage.value = language
    }

    // --- Conversion Executions ---

    fun startBatchConversion(context: Context) {
        if (_isConverting.value) return
        val uris = _selectedImages.value
        if (uris.isEmpty()) return

        _isConverting.value = true
        val metaMap = _selectedImagesMetadata.value

        // Initialize Queue
        val initialQueue = uris.map { uri ->
            val meta = metaMap[uri]
            QueueItem(
                uri = uri,
                name = meta?.name ?: "image_${System.currentTimeMillis()}",
                size = meta?.size ?: 0L,
                progress = 0f,
                status = QueueItem.Status.QUEUED
            )
        }
        _conversionQueue.value = initialQueue

        viewModelScope.launch(Dispatchers.Default) {
            val targetF = _targetFormat.value
            val qual = _quality.value
            val keepRes = _keepOriginalResolution.value
            val width = if (keepRes) null else _resizeWidth.value
            val height = if (keepRes) null else _resizeHeight.value
            val isCustomNameEnabled = _customName.value.isNotBlank()
            val baseCustomName = _customName.value

            for (index in initialQueue.indices) {
                if (!_isConverting.value) break // Handle Cancellation

                // Mark current item as processing
                updateQueueItem(index) { it.copy(status = QueueItem.Status.PROCESSING, progress = 0.3f) }

                val item = _conversionQueue.value[index]
                val customNameWithSuffix = if (isCustomNameEnabled) {
                    if (initialQueue.size > 1) "${baseCustomName}_${index + 1}" else baseCustomName
                } else null

                // Run actual conversion on IO dispatcher
                val result = withContext(Dispatchers.IO) {
                    ImageProcessor.convertImage(
                        context = context,
                        sourceUri = item.uri,
                        targetFormat = targetF,
                        quality = qual,
                        resizeWidth = width,
                        resizeHeight = height,
                        keepOriginalResolution = keepRes,
                        removeMetadata = _removeMetadata.value,
                        customName = customNameWithSuffix
                    )
                }

                // Update queue with success or failure
                if (result.success && result.savedUri != null) {
                    updateQueueItem(index) {
                        it.copy(
                            status = QueueItem.Status.SUCCESS,
                            progress = 1.0f,
                            resultUri = result.savedUri,
                            resultSize = result.convertedSize
                        )
                    }

                    // Save success to Room database
                    val historyItem = ConversionHistory(
                        fileName = item.name,
                        originalSize = result.originalSize,
                        convertedSize = result.convertedSize,
                        sourceFormat = metaMap[item.uri]?.format ?: "UNKNOWN",
                        targetFormat = targetF,
                        originalUri = item.uri.toString(),
                        convertedUri = result.savedUri.toString(),
                        isSuccess = true
                    )
                    withContext(Dispatchers.IO) {
                        repository.insertHistory(historyItem)
                    }
                } else {
                    updateQueueItem(index) {
                        it.copy(
                            status = QueueItem.Status.FAILED,
                            progress = 1.0f,
                            error = result.errorMessage ?: "Failed to process image"
                        )
                    }

                    // Save failure to Room database
                    val historyItem = ConversionHistory(
                        fileName = item.name,
                        originalSize = item.size,
                        convertedSize = 0L,
                        sourceFormat = metaMap[item.uri]?.format ?: "UNKNOWN",
                        targetFormat = targetF,
                        originalUri = item.uri.toString(),
                        convertedUri = "",
                        isSuccess = false,
                        errorMessage = result.errorMessage
                    )
                    withContext(Dispatchers.IO) {
                        repository.insertHistory(historyItem)
                    }
                }
            }
            _isConverting.value = false
        }
    }

    fun cancelConversion() {
        _isConverting.value = false
    }

    private fun updateQueueItem(index: Int, block: (QueueItem) -> QueueItem) {
        val currentList = _conversionQueue.value.toMutableList()
        if (index in currentList.indices) {
            currentList[index] = block(currentList[index])
            _conversionQueue.value = currentList
        }
    }

    // --- Favorites management ---

    fun toggleFavorite(source: String, target: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.isFavorite(source, target)) {
                repository.deleteFavorite(source, target)
            } else {
                repository.insertFavorite(FavoriteFormat(sourceFormat = source, targetFormat = target))
            }
        }
    }

    fun isFavorite(source: String, target: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val fav = repository.isFavorite(source, target)
            withContext(Dispatchers.Main) {
                callback(fav)
            }
        }
    }

    fun deleteHistoryById(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteHistoryById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
        }
    }
}
