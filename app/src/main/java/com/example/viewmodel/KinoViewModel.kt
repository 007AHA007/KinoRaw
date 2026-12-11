package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PhotoRepository
import com.example.engine.AnalogPhotoProcessor
import com.example.model.AnalogEffectSettings
import com.example.model.AspectRatioMode
import com.example.model.CapturedPhoto
import com.example.model.DateStampMode
import com.example.model.FilmStock
import com.example.model.FlashOption
import com.example.model.FrameBorderStyle
import com.example.model.GridMode
import com.example.model.LightLeakStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class KinoUiState(
    val cameraSettings: AnalogEffectSettings = AnalogEffectSettings(),
    val flashOption: FlashOption = FlashOption.OFF,
    val gridMode: GridMode = GridMode.THIRDS,
    val useFrontCamera: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val exposureStep: Int = 0,
    val darkroomThemeMode: Boolean = false,
    val isFxDrawerOpen: Boolean = false,
    val isCapturing: Boolean = false,
    val roll: List<CapturedPhoto> = emptyList(),
    val statusBanner: String? = null,
    // Darkroom Editor State
    val darkroomSourceBitmap: Bitmap? = null,
    val darkroomPreviewBitmap: Bitmap? = null,
    val darkroomSettings: AnalogEffectSettings = AnalogEffectSettings(),
    val isDarkroomLoading: Boolean = false,
    val isDarkroomSaving: Boolean = false,
    val darkroomShowRaw: Boolean = false
)

class KinoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PhotoRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(KinoUiState())
    val uiState: StateFlow<KinoUiState> = _uiState.asStateFlow()

    private var previewRenderJob: Job? = null
    private var bannerJob: Job? = null

    init {
        refreshRoll()
    }

    fun refreshRoll() {
        viewModelScope.launch {
            val photos = repository.loadRoll()
            _uiState.update { it.copy(roll = photos) }
        }
    }

    fun toggleThemeMode() {
        _uiState.update { it.copy(darkroomThemeMode = !it.darkroomThemeMode) }
    }

    fun toggleFxDrawer() {
        _uiState.update { it.copy(isFxDrawerOpen = !it.isFxDrawerOpen) }
    }

    fun closeFxDrawer() {
        _uiState.update { it.copy(isFxDrawerOpen = false) }
    }

    fun cycleFlash() {
        _uiState.update { it.copy(flashOption = it.flashOption.next()) }
    }

    fun cycleGrid() {
        _uiState.update { it.copy(gridMode = it.gridMode.next()) }
    }

    fun cycleAspectRatio() {
        _uiState.update {
            it.copy(cameraSettings = it.cameraSettings.copy(aspectRatio = it.cameraSettings.aspectRatio.next()))
        }
    }

    fun flipCamera() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera, zoomRatio = 1.0f) }
    }

    fun setZoomRatio(ratio: Float) {
        _uiState.update { it.copy(zoomRatio = ratio.coerceIn(1.0f, 4.0f)) }
    }

    fun setExposureStep(step: Int) {
        _uiState.update { it.copy(exposureStep = step.coerceIn(-2, 2)) }
    }

    fun selectCameraFilmStock(stock: FilmStock) {
        _uiState.update { state ->
            state.copy(
                cameraSettings = state.cameraSettings.copy(
                    filmStock = stock,
                    grainIntensity = stock.defaultGrain,
                    vignetteIntensity = stock.defaultVignette,
                    fadeLift = stock.defaultFade,
                    halationIntensity = stock.defaultHalation,
                    chromaticAberration = stock.defaultChromatic,
                    lightLeak = stock.defaultLightLeak
                )
            )
        }
    }

    fun setCameraGrain(intensity: Float) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(grainIntensity = intensity)) }
    }

    fun setCameraVignette(intensity: Float) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(vignetteIntensity = intensity)) }
    }

    fun setCameraHalation(intensity: Float) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(halationIntensity = intensity)) }
    }

    fun setCameraChromatic(intensity: Float) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(chromaticAberration = intensity)) }
    }

    fun setCameraLightLeak(style: LightLeakStyle) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(lightLeak = style)) }
    }

    fun setCameraDust(intensity: Float) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(dustScratches = intensity)) }
    }

    fun setCameraDateStamp(mode: DateStampMode) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(dateStamp = mode)) }
    }

    fun setCameraFrameBorder(border: FrameBorderStyle) {
        _uiState.update { it.copy(cameraSettings = it.cameraSettings.copy(frameBorder = border)) }
    }

    fun captureAndDevelopPhoto(rawBitmap: Bitmap) {
        if (_uiState.value.isCapturing) {
            rawBitmap.recycle()
            return
        }
        val settings = _uiState.value.cameraSettings
        val nextFrame = (_uiState.value.roll.maxOfOrNull { it.frameNumber } ?: 0) + 1

        _uiState.update { it.copy(isCapturing = true) }
        viewModelScope.launch {
            try {
                val processed = withContext(Dispatchers.Default) {
                    AnalogPhotoProcessor.processBitmap(
                        source = rawBitmap,
                        settings = settings,
                        frameNumber = nextFrame,
                        maxEdgePx = 1920,
                        seed = System.currentTimeMillis(),
                        applyAspectCrop = true
                    )
                }
                val saved = repository.saveDevelopedPhoto(
                    processedBitmap = processed,
                    rawNegativeBitmap = rawBitmap,
                    settings = settings,
                    frameNumber = nextFrame
                )
                processed.recycle()
                rawBitmap.recycle()

                val updatedRoll = repository.loadRoll()
                _uiState.update { it.copy(isCapturing = false, roll = updatedRoll) }
                showBanner("FRAME %02dA SAVED // %s".format(saved.frameNumber, saved.filmCode))
            } catch (_: Exception) {
                if (!rawBitmap.isRecycled) rawBitmap.recycle()
                _uiState.update { it.copy(isCapturing = false) }
                showBanner("SHUTTER ERROR — TRY AGAIN")
            }
        }
    }

    // --- Darkroom Lab Editor ---

    fun openUriInDarkroom(uri: Uri, onLoaded: () -> Unit) {
        _uiState.update { it.copy(isDarkroomLoading = true, darkroomShowRaw = false) }
        viewModelScope.launch {
            val bitmap = repository.loadBitmapFromUri(uri, maxEdge = 1920)
            if (bitmap != null) {
                val initialSettings = _uiState.value.cameraSettings.copy(
                    aspectRatio = AspectRatioMode.RATIO_4_3
                )
                _uiState.update {
                    it.copy(
                        darkroomSourceBitmap = bitmap,
                        darkroomSettings = initialSettings,
                        isDarkroomLoading = false
                    )
                }
                renderDarkroomPreview(immediate = true)
                onLoaded()
            } else {
                _uiState.update { it.copy(isDarkroomLoading = false) }
                showBanner("UNABLE TO LOAD IMAGE")
            }
        }
    }

    fun openPhotoInDarkroom(photo: CapturedPhoto, onLoaded: () -> Unit) {
        _uiState.update { it.copy(isDarkroomLoading = true, darkroomShowRaw = false) }
        viewModelScope.launch {
            val sourcePath = photo.rawFilePath ?: photo.filePath
            val bitmap = repository.loadBitmapFromFile(sourcePath, maxEdge = 1920)
            if (bitmap != null) {
                val stock = FilmStock.fromCode(photo.filmCode)
                val initialSettings = AnalogEffectSettings(
                    filmStock = stock,
                    grainIntensity = photo.grainPercent / 100f,
                    vignetteIntensity = photo.vignettePercent / 100f,
                    fadeLift = 0.12f,
                    contrastBoost = 0.05f,
                    lightLeak = LightLeakStyle.entries.firstOrNull { it.label == photo.lightLeakName }
                        ?: LightLeakStyle.NONE,
                    dustScratches = 0.25f,
                    dateStamp = DateStampMode.RETRO_94,
                    frameBorder = FrameBorderStyle.entries.firstOrNull { it.label == photo.frameStyleName }
                        ?: FrameBorderStyle.NONE,
                    aspectRatio = AspectRatioMode.entries.firstOrNull { it.label == photo.aspectRatioLabel }
                        ?: AspectRatioMode.RATIO_4_3
                )
                _uiState.update {
                    it.copy(
                        darkroomSourceBitmap = bitmap,
                        darkroomSettings = initialSettings,
                        isDarkroomLoading = false
                    )
                }
                renderDarkroomPreview(immediate = true)
                onLoaded()
            } else {
                _uiState.update { it.copy(isDarkroomLoading = false) }
                showBanner("NEGATIVE FILE MISSING")
            }
        }
    }

    fun updateDarkroomSettings(transform: (AnalogEffectSettings) -> AnalogEffectSettings) {
        _uiState.update { it.copy(darkroomSettings = transform(it.darkroomSettings)) }
        renderDarkroomPreview(immediate = false)
    }

    fun resetDarkroomSettings() {
        _uiState.update { it.copy(darkroomSettings = AnalogEffectSettings()) }
        renderDarkroomPreview(immediate = true)
    }

    fun setDarkroomShowRaw(showRaw: Boolean) {
        _uiState.update { it.copy(darkroomShowRaw = showRaw) }
    }

    private fun renderDarkroomPreview(immediate: Boolean) {
        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            if (!immediate) delay(45L)
            val source = _uiState.value.darkroomSourceBitmap ?: return@launch
            if (source.isRecycled) return@launch
            val settings = _uiState.value.darkroomSettings
            val nextFrame = (_uiState.value.roll.maxOfOrNull { it.frameNumber } ?: 0) + 1
            val rendered = withContext(Dispatchers.Default) {
                AnalogPhotoProcessor.processBitmap(
                    source = source,
                    settings = settings,
                    frameNumber = nextFrame,
                    maxEdgePx = 780,
                    seed = 19940717L,
                    applyAspectCrop = false
                )
            }
            _uiState.update { it.copy(darkroomPreviewBitmap = rendered) }
        }
    }

    fun saveDarkroomPrint(onSaved: (CapturedPhoto) -> Unit) {
        val source = _uiState.value.darkroomSourceBitmap ?: return
        if (source.isRecycled || _uiState.value.isDarkroomSaving) return

        val settings = _uiState.value.darkroomSettings
        val nextFrame = (_uiState.value.roll.maxOfOrNull { it.frameNumber } ?: 0) + 1
        _uiState.update { it.copy(isDarkroomSaving = true) }

        viewModelScope.launch {
            try {
                val processed = withContext(Dispatchers.Default) {
                    AnalogPhotoProcessor.processBitmap(
                        source = source,
                        settings = settings,
                        frameNumber = nextFrame,
                        maxEdgePx = 1920,
                        seed = System.currentTimeMillis(),
                        applyAspectCrop = false
                    )
                }
                val saved = repository.saveDevelopedPhoto(
                    processedBitmap = processed,
                    rawNegativeBitmap = source,
                    settings = settings,
                    frameNumber = nextFrame
                )
                processed.recycle()
                val updatedRoll = repository.loadRoll()
                _uiState.update { it.copy(isDarkroomSaving = false, roll = updatedRoll) }
                showBanner("PRINT %02dA DEVELOPED".format(saved.frameNumber))
                onSaved(saved)
            } catch (_: Exception) {
                _uiState.update { it.copy(isDarkroomSaving = false) }
                showBanner("DEVELOP ERROR — TRY AGAIN")
            }
        }
    }

    fun deletePhoto(photo: CapturedPhoto, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val remaining = repository.deletePhoto(photo)
            _uiState.update { it.copy(roll = remaining) }
            showBanner("NEGATIVE REMOVED")
            onDeleted()
        }
    }

    fun exportPhotoCopy(photo: CapturedPhoto) {
        viewModelScope.launch {
            val ok = repository.exportExistingToGallery(photo)
            showBanner(if (ok) "PRINT SAVED TO GALLERY" else "GALLERY EXPORT FAILED")
        }
    }

    fun getShareUri(photo: CapturedPhoto): Uri = repository.getShareUri(photo)

    fun getPhotoById(id: String): CapturedPhoto? = _uiState.value.roll.firstOrNull { it.id == id }

    fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }
}
