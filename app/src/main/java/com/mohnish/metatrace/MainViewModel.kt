package com.mohnish.metatrace

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohnish.metatrace.data.MetadataScanner
import com.mohnish.metatrace.data.ScanReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val scanner = MetadataScanner(app)
    private val _state = MutableStateFlow(MetaUiState())
    val state = _state.asStateFlow()
    private var scanJob: Job? = null
    private var scanGeneration = 0L

    fun scan(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        scanJob?.cancel()
        val generation = ++scanGeneration
        _state.value = MetaUiState(status = ScanStatus.SCANNING, selectedUri = uri)

        scanJob = viewModelScope.launch {
            try {
                val preview = withContext(Dispatchers.IO) { decodePreview(uri) }
                val report = withContext(Dispatchers.IO) { scanner.scan(uri) }
                if (generation == scanGeneration) {
                    _state.value = _state.value.copy(
                        status = ScanStatus.COMPLETE,
                        preview = preview,
                        report = report,
                        error = null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                if (generation == scanGeneration) {
                    _state.value = _state.value.copy(
                        status = ScanStatus.ERROR,
                        error = t.message ?: t::class.java.simpleName
                    )
                }
            }
        }
    }

    fun clear() {
        scanJob?.cancel()
        scanJob = null
        scanGeneration++
        _state.value = MetaUiState()
    }

    private fun decodePreview(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}

enum class ScanStatus { IDLE, SCANNING, COMPLETE, ERROR }

data class MetaUiState(
    val status: ScanStatus = ScanStatus.IDLE,
    val selectedUri: Uri? = null,
    val preview: Bitmap? = null,
    val report: ScanReport? = null,
    val error: String? = null
)
