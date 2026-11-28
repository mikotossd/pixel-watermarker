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

/** A snackbar with an optional follow-up action the UI knows how to dispatch. */
enum class SnackAction { OPEN, SAVE_ANYWAY, UNDO_RESET }

data class Snack(val text: String, val action: SnackAction? = null)

data class EditorUiState(
    val photoUri: Uri? = null,
    val metadata: PhotoMetadata = PhotoMetadata.EMPTY,
    val spec: WatermarkSpec = WatermarkSpec(),
    val preview: Bitmap? = null,
    val previewAspect: Float = 0.75f,
    val loading: Boolean = false,
    val saving: Boolean = false,
    /** True once the user changed anything that would be lost on back. */
    val dirty: Boolean = false,
    val savedUri: Uri? = null,
    val snack: Snack? = null,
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

    /** Identity of the last exported result, so repeat saves can be called out. */
    private var lastSavedKey: String? = null

    /** Snapshot taken by "reset shot details" so it can be undone. */
    private var undoSpec: WatermarkSpec? = null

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
        previewJob?.cancel()
        lastSavedKey = null
        undoSpec = null
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, snack = null, savedUri = null, dirty = false) }
            val loaded = withContext(Dispatchers.IO) {
                val metadata = exifReader.read(uri)
                val bitmap = PhotoBitmaps.decodePreview(getApplication(), uri)
                metadata to bitmap
            }
            val (metadata, bitmap) = loaded
            if (bitmap == null) {
                _state.update {
                    it.copy(
                        loading = false,
                        snack = Snack(getApplication<Application>().getString(R.string.error_decode)),
                    )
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
                    dirty = false,
                    previewAspect = bitmap.width.toFloat() / bitmap.height.toFloat(),
                )
            }
            requestPreview(immediate = true)
        }
    }

    fun setStyle(style: WatermarkStyle) {
        if (_state.value.spec.style == style) return
        settings.style = style
        _state.update { it.copy(spec = it.spec.copy(style = style), dirty = true) }
        requestPreview()
    }

    fun setLogo(logo: LogoVariant) {
        if (_state.value.spec.logo == logo) return
        settings.logo = logo
        _state.update { it.copy(spec = it.spec.copy(logo = logo), dirty = true) }
        requestPreview()
    }

    fun setTextColor(color: Int) {
        if (_state.value.spec.textColor == color) return
        settings.textColorHex = formatHexColor(color)
        _state.update { it.copy(spec = it.spec.copy(textColor = color), dirty = true) }
        requestPreview()
    }

    fun setModel(value: String) {
        _state.update { it.copy(spec = it.spec.copy(model = value), dirty = true) }
        requestPreview()
    }

    fun setSignature(value: String) {
        settings.signature = value
        _state.update { it.copy(spec = it.spec.copy(signature = value), dirty = true) }
        requestPreview()
    }

    fun setLeftTitle(value: String) = updateFooter { it.copy(leftTitle = value) }

    fun setLeftSubtitle(value: String) = updateFooter { it.copy(leftSubtitle = value) }

    fun setRightTitle(value: String) = updateFooter { it.copy(rightTitle = value) }

    fun setRightSubtitle(value: String) = updateFooter { it.copy(rightSubtitle = value) }

    /** Puts the per-photo lines back to what the EXIF says, and offers one undo. */
    fun resetToPhotoData() {
        val metadata = _state.value.metadata
        val previous = _state.value.spec
        val restored = specFor(metadata, previous)
        if (restored == previous) {
            _state.update { it.copy(snack = Snack(getApplication<Application>().getString(R.string.reset_done))) }
            return
        }
        undoSpec = previous
        _state.update {
            it.copy(
                spec = restored,
                dirty = true,
                snack = Snack(
                    getApplication<Application>().getString(R.string.reset_done),
                    SnackAction.UNDO_RESET,
                ),
            )
        }
        requestPreview()
    }

    fun undoReset() {
        val spec = undoSpec ?: return
        undoSpec = null
        _state.update { it.copy(spec = spec, snack = null) }
        requestPreview()
    }

    fun save(force: Boolean = false) {
        val uri = _state.value.photoUri ?: return
        if (_state.value.saving) return
        val spec = _state.value.spec
        val key = contentKey(uri, spec)
        val app = getApplication<Application>()
        if (!force && key == lastSavedKey) {
            _state.update { it.copy(snack = Snack(app.getString(R.string.duplicate_message), SnackAction.SAVE_ANYWAY)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val result = withContext(Dispatchers.Default) {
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
                val saved = ImageExporter.save(
                    context = getApplication(),
                    bitmap = rendered,
                    source = uri,
                    takenAtMillis = _state.value.metadata.takenAtMillis,
                )
                rendered.recycle()
                saved
            }
            if (result == null) {
                _state.update {
                    it.copy(saving = false, snack = Snack(app.getString(R.string.error_save)))
                }
                return@launch
            }
            lastSavedKey = key
            _state.update {
                it.copy(
                    saving = false,
                    savedUri = result.uri,
                    dirty = false,
                    snack = Snack(
                        app.getString(R.string.saved_message, result.fileName, result.sizeLabel),
                        SnackAction.OPEN,
                    ),
                )
            }
        }
    }

    fun closePhoto() {
        loadJob?.cancel()
        previewJob?.cancel()
        previewSource = null
        undoSpec = null
        lastSavedKey = null
        _state.update { EditorUiState(spec = it.spec.copy(signature = settings.signature)) }
    }

    fun consumeSnack() = _state.update { it.copy(snack = null) }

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

    // ---------------------------------------------------------------- internals

    private fun updateFooter(transform: (WatermarkSpec) -> WatermarkSpec) {
        _state.update { it.copy(spec = transform(it.spec), dirty = true) }
        requestPreview()
    }

    /**
     * Per-photo lines always come from this photo's EXIF (never from the previous one);
     * only the user's global defaults (style, G mark, signature, colour) carry over.
     */
    private fun specFor(metadata: PhotoMetadata, current: WatermarkSpec): WatermarkSpec = current.copy(
        model = metadata.modelLine,
        leftTitle = metadata.leftTitleLine,
        leftSubtitle = metadata.takenAt,
        rightTitle = metadata.rightTitleLine,
        rightSubtitle = metadata.coordinates,
        signature = settings.signature,
        style = settings.style,
        logo = settings.logo,
        textColor = parseHexColor(settings.textColorHex) ?: current.textColor,
    )

    private fun contentKey(uri: Uri, spec: WatermarkSpec): String = uri.toString() + "|" + spec.hashCode()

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