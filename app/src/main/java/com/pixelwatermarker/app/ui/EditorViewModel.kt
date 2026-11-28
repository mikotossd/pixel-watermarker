package com.pixelwatermarker.app.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.data.ExifReader
import com.pixelwatermarker.app.data.ImageExporter
import com.pixelwatermarker.app.data.PhotoBitmaps
import com.pixelwatermarker.app.data.SettingsRepository
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.PhotoMetadata
import com.pixelwatermarker.app.model.WatermarkSpec
import com.pixelwatermarker.app.model.WatermarkStyle
import com.pixelwatermarker.app.watermark.WatermarkRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorUiState(
    val photoUri: Uri? = null,
    val metadata: PhotoMetadata = PhotoMetadata.EMPTY,
    val spec: WatermarkSpec = WatermarkSpec(),
    val preview: Bitmap? = null,
    val previewAspect: Float = 0.75f,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val savedUri: Uri? = null,
) {
    val hasPhoto: Boolean get() = photoUri != null
}

/**
 * MVVM state holder for the single screen flow: pick a photo, adjust two or three
 * things, save. Everything the UI shows comes from [state]; every user action is a
 * named function here.
 */
class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = SettingsRepository(application)
    private val exifReader = ExifReader(application)
    private val renderer = WatermarkRenderer(application)

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    /** Down-sampled bitmap used only for the live preview (kept between edits). */
    private var previewSource: Bitmap? = null
    private var previewJob: Job? = null
    private var loadJob: Job? = null

    init {
        _state.update {
            it.copy(
                spec = it.spec.copy(
                    style = settings.style,
                    logo = settings.logo,
                    signature = settings.signature,
                    textColor = parseHexColor(settings.textColorHex) ?: 0xFFFFFFFF.toInt(),
                ),
            )
        }
    }

    fun openPhoto(uri: Uri) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null, savedUri = null) }
            val loaded = withContext(Dispatchers.IO) {
                val metadata = exifReader.read(uri)
                val bitmap = PhotoBitmaps.decodePreview(getApplication(), uri)
                metadata to bitmap
            }
            val (metadata, bitmap) = loaded
            if (bitmap == null) {
                _state.update {
                    it.copy(loading = false, message = getApplication<Application>().getString(R.string.error_decode))
                }
                return@launch
            }
            previewSource = bitmap
            _state.update { current ->
                current.copy(
                    photoUri = uri,
                    metadata = metadata,
                    spec = specFor(metadata, current.spec),
                    loading = false,
                    preview = null,
                    previewAspect = bitmap.width.toFloat() / bitmap.height.toFloat(),
                )
            }
            requestPreview(immediate = true)
        }
    }

    fun setStyle(style: WatermarkStyle) {
        if (_state.value.spec.style == style) return
        settings.style = style
        _state.update { it.copy(spec = it.spec.copy(style = style)) }
        requestPreview()
    }

    fun setLogo(logo: LogoVariant) {
        if (_state.value.spec.logo == logo) return
        settings.logo = logo
        _state.update { it.copy(spec = it.spec.copy(logo = logo)) }
        requestPreview()
    }

    fun setTextColor(color: Int) {
        if (_state.value.spec.textColor == color) return
        settings.textColorHex = formatHexColor(color)
        _state.update { it.copy(spec = it.spec.copy(textColor = color)) }
        requestPreview()
    }

    fun setModel(value: String) {
        _state.update { it.copy(spec = it.spec.copy(model = value)) }
        requestPreview()
    }

    fun setSignature(value: String) {
        settings.signature = value
        _state.update { it.copy(spec = it.spec.copy(signature = value)) }
        requestPreview()
    }

    fun setLeftTitle(value: String) = updateFooter { it.copy(leftTitle = value) }

    fun setLeftSubtitle(value: String) = updateFooter { it.copy(leftSubtitle = value) }

    fun setRightTitle(value: String) = updateFooter { it.copy(rightTitle = value) }

    fun setRightSubtitle(value: String) = updateFooter { it.copy(rightSubtitle = value) }

    /** Puts every text line back to what the photo's EXIF says. */
    fun resetToPhotoData() {
        val metadata = _state.value.metadata
        _state.update { it.copy(spec = specFor(metadata, it.spec)) }
        requestPreview()
    }

    fun save() {
        val uri = _state.value.photoUri ?: return
        if (_state.value.saving) return
        val spec = _state.value.spec
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val saved = withContext(Dispatchers.Default) {
                val source = try {
                    PhotoBitmaps.decodeForExport(getApplication(), uri)
                } catch (e: OutOfMemoryError) {
                    null
                } ?: return@withContext null
                val rendered = try {
                    renderer.render(source, spec)
                } catch (e: OutOfMemoryError) {
                    source.recycle()
                    null
                } ?: return@withContext null
                source.recycle()
                val result = ImageExporter.save(getApplication(), rendered, uri)
                rendered.recycle()
                result
            }
            _state.update {
                it.copy(
                    saving = false,
                    savedUri = saved,
                    message = if (saved == null) {
                        getApplication<Application>().getString(R.string.error_save)
                    } else {
                        null
                    },
                )
            }
        }
    }

    /**
     * Re-reads EXIF after ACCESS_MEDIA_LOCATION is granted. Only fills lines the user has
     * not touched (empty values), so it never overwrites an edit.
     */
    fun refreshMetadata() {
        val uri = _state.value.photoUri ?: return
        viewModelScope.launch {
            val metadata = withContext(Dispatchers.IO) { exifReader.read(uri) }
            _state.update { current ->
                current.copy(
                    metadata = metadata,
                    spec = current.spec.copy(
                        leftTitle = current.spec.leftTitle.ifBlank { metadata.leftTitleLine },
                        leftSubtitle = current.spec.leftSubtitle.ifBlank { metadata.takenAt },
                        rightTitle = current.spec.rightTitle.ifBlank { metadata.rightTitleLine },
                        rightSubtitle = current.spec.rightSubtitle.ifBlank { metadata.coordinates },
                        model = current.spec.model.ifBlank { metadata.modelLine },
                    ),
                )
            }
            requestPreview()
        }
    }

    fun closePhoto() {
        loadJob?.cancel()
        previewJob?.cancel()
        previewSource = null
        _state.update { EditorUiState(spec = it.spec.copy(signature = settings.signature)) }
    }

    fun consumeSaved() = _state.update { it.copy(savedUri = null) }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // ---------------------------------------------------------------- internals

    private fun updateFooter(transform: (WatermarkSpec) -> WatermarkSpec) {
        _state.update { it.copy(spec = transform(it.spec)) }
        requestPreview()
    }

    private fun specFor(metadata: PhotoMetadata, current: WatermarkSpec): WatermarkSpec = current.copy(
        model = metadata.modelLine.ifBlank { current.model },
        leftTitle = metadata.leftTitleLine.ifBlank { current.leftTitle },
        leftSubtitle = metadata.takenAt.ifBlank { current.leftSubtitle },
        rightTitle = metadata.rightTitleLine.ifBlank { current.rightTitle },
        rightSubtitle = metadata.coordinates.ifBlank { current.rightSubtitle },
        signature = settings.signature,
    )

    /**
     * Renders the preview off the main thread. Calls are debounced and the previous
     * job is cancelled so fast typing never queues a backlog of renders.
     */
    private fun requestPreview(immediate: Boolean = false) {
        val source = previewSource ?: return
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (!immediate) delay(70)
            val spec = _state.value.spec
            val rendered = withContext(Dispatchers.Default) {
                try {
                    renderer.render(source, spec)
                } catch (e: OutOfMemoryError) {
                    null
                }
            } ?: return@launch
            _state.update {
                it.copy(
                    preview = rendered,
                    previewAspect = rendered.width.toFloat() / rendered.height.toFloat(),
                    loading = false,
                )
            }
        }
    }
}
