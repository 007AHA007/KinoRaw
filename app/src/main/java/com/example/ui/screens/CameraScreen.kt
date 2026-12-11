package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AnalogEffectSettings
import com.example.model.DateStampMode
import com.example.model.FilmStock
import com.example.model.FlashOption
import com.example.model.FrameBorderStyle
import com.example.model.GridMode
import com.example.model.LightLeakStyle
import com.example.ui.components.BrutalistButton
import com.example.ui.components.BrutalistCard
import com.example.ui.components.BrutalistChip
import com.example.ui.components.BrutalistIconButton
import com.example.ui.components.BrutalistSegmentedRow
import com.example.ui.components.FilmSprocketBar
import com.example.ui.components.LiveAnalogViewfinderOverlay
import com.example.ui.components.brutalistShadow
import com.example.ui.theme.PureInk
import com.example.ui.theme.PurePaper
import com.example.viewmodel.KinoViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: KinoViewModel,
    onOpenContactSheet: () -> Unit,
    onOpenDarkroom: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.openUriInDarkroom(uri, onLoaded = onOpenDarkroom)
        }
    }

    var shutterFlashActive by remember { mutableStateOf(false) }
    val shutterFlashAlpha by animateFloatAsState(
        targetValue = if (shutterFlashActive) 0.92f else 0f,
        label = "shutter_flash"
    )
    LaunchedEffect(shutterFlashActive) {
        if (shutterFlashActive) {
            delay(130L)
            shutterFlashActive = false
        }
    }

    // CameraX controller references
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { captureExecutor.shutdown() }
    }

    // Sync Flash, Zoom, Exposure to active camera
    LaunchedEffect(state.flashOption, imageCapture) {
        imageCapture?.flashMode = when (state.flashOption) {
            FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashOption.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    LaunchedEffect(state.zoomRatio, activeCamera) {
        activeCamera?.let { cam ->
            val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
            cam.cameraControl.setZoomRatio(state.zoomRatio.coerceIn(1f, maxZoom))
        }
    }

    LaunchedEffect(state.exposureStep, activeCamera) {
        activeCamera?.let { cam ->
            val range = cam.cameraInfo.exposureState.exposureCompensationRange
            if (range.upper > range.lower) {
                val scaled = (state.exposureStep * (range.upper / 2)).coerceIn(range.lower, range.upper)
                cam.cameraControl.setExposureCompensationIndex(scaled)
            }
        }
    }

    val triggerShutter: () -> Unit = {
        val capture = imageCapture
        if (capture != null && !state.isCapturing) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shutterFlashActive = true
            capture.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val bitmap = imageProxyToOrientedBitmap(image, mirror = state.useFrontCamera)
                        image.close()
                        if (bitmap != null) {
                            viewModel.captureAndDevelopPhoto(bitmap)
                        } else {
                            viewModel.showBanner("SHUTTER ERROR — TRY AGAIN")
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        viewModel.showBanner("SHUTTER ERROR — TRY AGAIN")
                    }
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // --- TOP NEO-BRUTALIST TELEMETRY BAR ---
        CameraTopBar(
            frameCount = state.roll.size,
            flashOption = state.flashOption,
            gridMode = state.gridMode,
            aspectRatioLabel = state.cameraSettings.aspectRatio.label,
            darkroomTheme = state.darkroomThemeMode,
            onCycleFlash = viewModel::cycleFlash,
            onCycleGrid = viewModel::cycleGrid,
            onCycleRatio = viewModel::cycleAspectRatio,
            onToggleTheme = viewModel::toggleThemeMode
        )

        // --- VIEWFINDER STAGE ---
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!hasCameraPermission) {
                CameraPermissionBrutalistCard(
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onImportFromGallery = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                val targetRatio = state.cameraSettings.aspectRatio.widthRatio /
                    state.cameraSettings.aspectRatio.heightRatio

                Box(
                    modifier = Modifier
                        .aspectRatio(targetRatio, matchHeightConstraintsFirst = maxHeight < maxWidth / targetRatio)
                        .padding(end = 5.dp, bottom = 5.dp)
                        .brutalistShadow(
                            shadowColor = MaterialTheme.colorScheme.outline,
                            offsetX = 5.dp,
                            offsetY = 5.dp
                        )
                        .background(PureInk)
                        .border(3.dp, MaterialTheme.colorScheme.outline, RectangleShape)
                        .clipToBounds()
                ) {
                    LiveCameraFeed(
                        useFrontCamera = state.useFrontCamera,
                        settings = state.cameraSettings,
                        gridMode = state.gridMode,
                        onCameraBound = { cam, cap ->
                            activeCamera = cam
                            imageCapture = cap
                        }
                    )

                    // Top-left live stock badge inside optical viewfinder
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .background(PureInk.copy(alpha = 0.88f))
                            .border(1.5.dp, PurePaper)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(PurePaper)
                        )
                        Text(
                            text = "${state.cameraSettings.filmStock.code} // ISO ${state.cameraSettings.filmStock.iso}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PurePaper
                        )
                    }

                    // Bottom-left quick Zoom & EV telemetry controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val zoomLevels = listOf(1.0f, 1.5f, 2.0f)
                        val nextZoom = zoomLevels[(zoomLevels.indexOfFirst {
                            kotlin.math.abs(it - state.zoomRatio) < 0.1f
                        }.coerceAtLeast(0) + 1) % zoomLevels.size]
                        ViewfinderMiniBadge(
                            label = String.format(Locale.US, "%.1fX", state.zoomRatio),
                            onClick = { viewModel.setZoomRatio(nextZoom) },
                            modifier = Modifier.testTag("zoom_cycle_badge")
                        )
                        val nextEv = if (state.exposureStep >= 2) -2 else state.exposureStep + 1
                        val evSign = if (state.exposureStep > 0) "+${state.exposureStep}" else "${state.exposureStep}"
                        ViewfinderMiniBadge(
                            label = "EV $evSign",
                            onClick = { viewModel.setExposureStep(nextEv) },
                            modifier = Modifier.testTag("ev_cycle_badge")
                        )
                    }

                    // Mechanical Shutter Curtain Flash
                    if (shutterFlashAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(PurePaper.copy(alpha = shutterFlashAlpha))
                        )
                    }

                    // Developing overlay badge
                    if (state.isCapturing) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(PureInk)
                                .border(2.dp, PurePaper)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.developing_frame),
                                style = MaterialTheme.typography.labelMedium,
                                color = PurePaper
                            )
                        }
                    }
                }
            }

            // Status toast banner
            androidx.compose.animation.AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .brutalistShadow(MaterialTheme.colorScheme.outline, 3.dp, 3.dp)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(2.dp, MaterialTheme.colorScheme.outline)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // --- COLLAPSIBLE ANALOG FX DRAWER ---
        AnimatedVisibility(
            visible = state.isFxDrawerOpen,
            enter = expandVertically(animationSpec = spring(stiffness = 500f)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(stiffness = 500f)) + fadeOut()
        ) {
            CameraAnalogFxDrawer(
                settings = state.cameraSettings,
                onGrainChange = viewModel::setCameraGrain,
                onVignetteChange = viewModel::setCameraVignette,
                onHalationChange = viewModel::setCameraHalation,
                onChromaticChange = viewModel::setCameraChromatic,
                onLightLeakChange = viewModel::setCameraLightLeak,
                onDustChange = viewModel::setCameraDust,
                onDateStampChange = viewModel::setCameraDateStamp,
                onBorderChange = viewModel::setCameraFrameBorder
            )
        }

        // --- VINTAGE FILM STOCK CAROUSEL ---
        FilmStockStrip(
            selectedStock = state.cameraSettings.filmStock,
            onSelectStock = { stock ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectCameraFilmStock(stock)
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        // --- BOTTOM MECHANICAL SHUTTER DECK ---
        CameraShutterDeck(
            lastPhotoPath = state.roll.firstOrNull()?.filePath,
            rollCount = state.roll.size,
            isCapturing = state.isCapturing,
            cameraReady = hasCameraPermission && imageCapture != null,
            fxDrawerOpen = state.isFxDrawerOpen,
            hasActiveFx = state.cameraSettings.lightLeak != LightLeakStyle.NONE ||
                state.cameraSettings.frameBorder != FrameBorderStyle.NONE,
            onOpenRoll = onOpenContactSheet,
            onImportPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onShutterClick = triggerShutter,
            onToggleFx = viewModel::toggleFxDrawer,
            onFlipCamera = viewModel::flipCamera
        )
    }
}

@Composable
private fun CameraTopBar(
    frameCount: Int,
    flashOption: FlashOption,
    gridMode: GridMode,
    aspectRatioLabel: String,
    darkroomTheme: Boolean,
    onCycleFlash: () -> Unit,
    onCycleGrid: () -> Unit,
    onCycleRatio: () -> Unit,
    onToggleTheme: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 2.dp, color = MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brand Stamp + Exposure Counter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text(
                    text = String.format(Locale.US, "EXP %02d", frameCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Telemetry Hardware Switches
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalistChip(
                    label = aspectRatioLabel,
                    selected = false,
                    onClick = onCycleRatio,
                    minHeight = 36.dp,
                    modifier = Modifier.testTag("aspect_ratio_button")
                )
                val flashIcon = when (flashOption) {
                    FlashOption.OFF -> Icons.Filled.FlashOff
                    FlashOption.AUTO -> Icons.Filled.FlashAuto
                    FlashOption.ON -> Icons.Filled.FlashOn
                }
                BrutalistChip(
                    label = flashOption.label,
                    leadingIcon = flashIcon,
                    selected = flashOption != FlashOption.OFF,
                    onClick = onCycleFlash,
                    minHeight = 36.dp,
                    modifier = Modifier.testTag("flash_toggle_button")
                )
                val gridIcon = when (gridMode) {
                    GridMode.OFF -> Icons.Filled.GridOff
                    GridMode.THIRDS -> Icons.Filled.Grid3x3
                    GridMode.CROSSHAIR -> Icons.Outlined.CenterFocusStrong
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (gridMode != GridMode.OFF) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(2.dp, MaterialTheme.colorScheme.outline)
                        .clickable(onClick = onCycleGrid)
                        .testTag("grid_toggle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = gridIcon,
                        contentDescription = stringResource(R.string.cd_toggle_grid),
                        tint = if (gridMode != GridMode.OFF) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (darkroomTheme) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(2.dp, MaterialTheme.colorScheme.outline)
                        .clickable(onClick = onToggleTheme)
                        .testTag("theme_invert_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Contrast,
                        contentDescription = "Invert black and white theme",
                        tint = if (darkroomTheme) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCameraFeed(
    useFrontCamera: Boolean,
    settings: AnalogEffectSettings,
    gridMode: GridMode,
    onCameraBound: (Camera, ImageCapture) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    var liveFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850L)
            focusTapOffset = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    val colorFilter = remember(
        settings.filmStock,
        settings.contrastBoost,
        settings.fadeLift
    ) {
        ColorFilter.colorMatrix(
            settings.filmStock.toComposeColorMatrix(
                contrastBoost = settings.contrastBoost,
                fadeLift = settings.fadeLift
            )
        )
    }

    // Bind CameraX whenever lens changes or previewView becomes available
    LaunchedEffect(useFrontCamera, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                val cameraProvider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val analysisResSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(480, 640),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(analysisResSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                analysis.setAnalyzer(analysisExecutor) { proxy ->
                    val bmp = imageProxyToOrientedBitmap(proxy, mirror = useFrontCamera)
                    proxy.close()
                    if (bmp != null) {
                        liveFrame = bmp.asImageBitmap()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    val cam = try {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis, capture)
                    } catch (_: Exception) {
                        // Fallback for LEGACY hardware supporting 2 simultaneous streams
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, analysis, capture)
                    }
                    boundCamera = cam
                    onCameraBound(cam, capture)
                } catch (_: Exception) {
                    // Camera unavailable on device
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(boundCamera) {
                detectTapGestures { offset ->
                    focusTapOffset = offset
                    val cam = boundCamera ?: return@detectTapGestures
                    val factory = SurfaceOrientedMeteringPointFactory(
                        size.width.toFloat(),
                        size.height.toFloat()
                    )
                    val point = factory.createPoint(offset.x, offset.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                }
            }
    ) {
        // Underlying CameraX PreviewView ensures rapid sensor warm-up
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Real-time GPU color-matrix graded live analog frame
        val frame = liveFrame
        if (frame != null) {
            Image(
                bitmap = frame,
                contentDescription = "Live vintage analog viewfinder preview",
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Live Grain, Vignette, Light Leaks, Grid, Border, Quartz Stamp
        LiveAnalogViewfinderOverlay(
            settings = settings,
            gridMode = gridMode
        )

        // Tap-to-focus mechanical brutalist reticle
        val tapPos = focusTapOffset
        if (tapPos != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boxSize = 54.dp.toPx()
                val half = boxSize / 2f
                drawRect(
                    color = PurePaper,
                    topLeft = Offset(tapPos.x - half, tapPos.y - half),
                    size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawLine(
                    color = PurePaper,
                    start = Offset(tapPos.x - 10.dp.toPx(), tapPos.y),
                    end = Offset(tapPos.x + 10.dp.toPx(), tapPos.y),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = PurePaper,
                    start = Offset(tapPos.x, tapPos.y - 10.dp.toPx()),
                    end = Offset(tapPos.x, tapPos.y + 10.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun ViewfinderMiniBadge(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(PureInk.copy(alpha = 0.88f))
            .border(1.5.dp, PurePaper)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PurePaper
        )
    }
}

@Composable
private fun FilmStockStrip(
    selectedStock: FilmStock,
    onSelectStock: (FilmStock) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FilmStock.entries, key = { it.code }) { stock ->
                val selected = stock == selectedStock
                val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                val border = MaterialTheme.colorScheme.outline

                Box(
                    modifier = Modifier
                        .padding(end = 3.dp, bottom = 3.dp)
                        .brutalistShadow(
                            shadowColor = if (selected) border else border.copy(alpha = 0.7f),
                            offsetX = if (selected) 3.dp else 2.dp,
                            offsetY = if (selected) 3.dp else 2.dp
                        )
                        .background(bg, RectangleShape)
                        .border(if (selected) 2.5.dp else 2.dp, border, RectangleShape)
                        .clickable { onSelectStock(stock) }
                        .testTag("film_stock_${stock.code.lowercase()}")
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stock.code,
                                style = MaterialTheme.typography.titleSmall,
                                color = fg
                            )
                            Text(
                                text = "${stock.iso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg.copy(alpha = 0.75f)
                            )
                        }
                        Text(
                            text = stock.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = fg.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraAnalogFxDrawer(
    settings: AnalogEffectSettings,
    onGrainChange: (Float) -> Unit,
    onVignetteChange: (Float) -> Unit,
    onHalationChange: (Float) -> Unit,
    onChromaticChange: (Float) -> Unit,
    onLightLeakChange: (LightLeakStyle) -> Unit,
    onDustChange: (Float) -> Unit,
    onDateStampChange: (DateStampMode) -> Unit,
    onBorderChange: (FrameBorderStyle) -> Unit
) {
    val grainSteps = listOf(0f, 0.40f, 0.72f, 1.0f)
    val grainIdx = grainSteps.indices.minByOrNull { kotlin.math.abs(grainSteps[it] - settings.grainIntensity) } ?: 2

    val vigSteps = listOf(0f, 0.45f, 0.75f, 1.0f)
    val vigIdx = vigSteps.indices.minByOrNull { kotlin.math.abs(vigSteps[it] - settings.vignetteIntensity) } ?: 1

    val haloSteps = listOf(0f, 0.50f, 0.90f)
    val haloIdx = haloSteps.indices.minByOrNull { kotlin.math.abs(haloSteps[it] - settings.halationIntensity) } ?: 1

    val chromaSteps = listOf(0f, 0.45f, 0.85f)
    val chromaIdx = chromaSteps.indices.minByOrNull { kotlin.math.abs(chromaSteps[it] - settings.chromaticAberration) } ?: 1

    val dustSteps = listOf(0f, 0.42f, 0.85f)
    val dustIdx = dustSteps.indices.minByOrNull { kotlin.math.abs(dustSteps[it] - settings.dustScratches) } ?: 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.5.dp, MaterialTheme.colorScheme.outline)
            .heightIn(max = 240.dp)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FxDrawerRow(label = "GRAIN ${(settings.grainIntensity * 100).roundToInt()}%") {
            BrutalistSegmentedRow(
                options = listOf("0%", "40%", "72%", "MAX"),
                selectedIndex = grainIdx,
                onSelect = { onGrainChange(grainSteps[it]) }
            )
        }
        FxDrawerRow(label = "VIGNETTE") {
            BrutalistSegmentedRow(
                options = listOf("OFF", "SOFT", "DEEP", "RAW"),
                selectedIndex = vigIdx,
                onSelect = { onVignetteChange(vigSteps[it]) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("HALATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                BrutalistSegmentedRow(
                    options = listOf("OFF", "GLOW", "CINE"),
                    selectedIndex = haloIdx,
                    onSelect = { onHalationChange(haloSteps[it]) }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("LENS FRINGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                BrutalistSegmentedRow(
                    options = listOf("OFF", "MID", "LO-FI"),
                    selectedIndex = chromaIdx,
                    onSelect = { onChromaticChange(chromaSteps[it]) }
                )
            }
        }
        FxDrawerRow(label = "LIGHT LEAK") {
            BrutalistSegmentedRow(
                options = LightLeakStyle.entries.map { it.label },
                selectedIndex = settings.lightLeak.ordinal,
                onSelect = { onLightLeakChange(LightLeakStyle.entries[it]) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("DUST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                BrutalistSegmentedRow(
                    options = listOf("OFF", "LOW", "HI"),
                    selectedIndex = dustIdx,
                    onSelect = { onDustChange(dustSteps[it]) }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("DATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                BrutalistSegmentedRow(
                    options = DateStampMode.entries.map { it.label },
                    selectedIndex = settings.dateStamp.ordinal,
                    onSelect = { onDateStampChange(DateStampMode.entries[it]) }
                )
            }
        }
        FxDrawerRow(label = "FILM BORDER") {
            BrutalistSegmentedRow(
                options = FrameBorderStyle.entries.map { it.label },
                selectedIndex = settings.frameBorder.ordinal,
                onSelect = { onBorderChange(FrameBorderStyle.entries[it]) }
            )
        }
    }
}

@Composable
private fun FxDrawerRow(
    label: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

@Composable
private fun CameraShutterDeck(
    lastPhotoPath: String?,
    rollCount: Int,
    isCapturing: Boolean,
    cameraReady: Boolean,
    fxDrawerOpen: Boolean,
    hasActiveFx: Boolean,
    onOpenRoll: () -> Unit,
    onImportPhoto: () -> Unit,
    onShutterClick: () -> Unit,
    onToggleFx: () -> Unit,
    onFlipCamera: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(2.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        FilmSprocketBar()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Contact Sheet Roll Thumbnail
            Box(
                modifier = Modifier
                    .padding(end = 3.dp, bottom = 3.dp)
                    .size(52.dp)
                    .brutalistShadow(MaterialTheme.colorScheme.outline, 3.dp, 3.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(2.dp, MaterialTheme.colorScheme.outline)
                    .clickable(onClick = onOpenRoll)
                    .testTag("open_roll_button"),
                contentAlignment = Alignment.Center
            ) {
                if (lastPhotoPath != null && File(lastPhotoPath).exists()) {
                    AsyncImage(
                        model = File(lastPhotoPath),
                        contentDescription = stringResource(R.string.cd_open_roll),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_open_roll),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (rollCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "$rollCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // 2. Import to Darkroom Lab
            BrutalistIconButton(
                icon = Icons.Outlined.PhotoFilter,
                contentDescription = stringResource(R.string.cd_import_photo),
                onClick = onImportPhoto,
                size = 48.dp,
                modifier = Modifier.testTag("import_darkroom_button")
            )

            // 3. Heavy Mechanical Neo-Brutalist Shutter Trigger
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val shift by animateDpAsState(
                targetValue = if (pressed) 4.dp else 0.dp,
                animationSpec = spring(stiffness = 1000f),
                label = "shutter_depress"
            )
            Box(
                modifier = Modifier
                    .padding(end = 4.dp, bottom = 4.dp)
                    .size(width = 86.dp, height = 64.dp)
                    .brutalistShadow(MaterialTheme.colorScheme.outline, 4.dp, 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = shift, y = shift)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(3.dp, MaterialTheme.colorScheme.outline)
                        .clickable(
                            enabled = cameraReady && !isCapturing,
                            interactionSource = interaction,
                            indication = null,
                            onClick = onShutterClick
                        )
                        .testTag("shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 38.dp)
                            .background(MaterialTheme.colorScheme.onPrimary)
                            .border(2.5.dp, MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // 4. Analog FX Drawer Toggle
            Box {
                BrutalistIconButton(
                    icon = Icons.Filled.Tune,
                    contentDescription = stringResource(R.string.cd_open_fx),
                    onClick = onToggleFx,
                    selected = fxDrawerOpen,
                    size = 48.dp,
                    modifier = Modifier.testTag("fx_drawer_button")
                )
                if (hasActiveFx && !fxDrawerOpen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 6.dp)
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.dp, MaterialTheme.colorScheme.onPrimary)
                    )
                }
            }

            // 5. Switch Camera Lens
            BrutalistIconButton(
                icon = Icons.Filled.Cameraswitch,
                contentDescription = stringResource(R.string.cd_switch_camera),
                onClick = onFlipCamera,
                size = 48.dp,
                modifier = Modifier.testTag("flip_camera_button")
            )
        }
    }
}

@Composable
private fun CameraPermissionBrutalistCard(
    onRequestPermission: () -> Unit,
    onImportFromGallery: () -> Unit
) {
    BrutalistCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "KINO // SENSOR GATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.camera_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            BrutalistButton(
                text = stringResource(R.string.camera_permission_cta),
                onClick = onRequestPermission,
                inverted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enable_camera_button")
            )
            BrutalistButton(
                text = stringResource(R.string.camera_permission_import_cta),
                icon = Icons.Outlined.PhotoFilter,
                onClick = onImportFromGallery,
                inverted = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("permission_import_lab_button")
            )
        }
    }
}

private fun imageProxyToOrientedBitmap(proxy: ImageProxy, mirror: Boolean): Bitmap? {
    return runCatching {
        val raw = proxy.toBitmap()
        val rotation = proxy.imageInfo.rotationDegrees
        if (rotation == 0 && !mirror) return@runCatching raw

        val matrix = Matrix()
        if (rotation != 0) {
            matrix.postRotate(rotation.toFloat())
        }
        if (mirror) {
            matrix.postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) raw.recycle()
        transformed
    }.getOrNull()
}
