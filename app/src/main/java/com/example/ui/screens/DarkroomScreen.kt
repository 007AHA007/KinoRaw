package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DateStampMode
import com.example.model.FilmStock
import com.example.model.FrameBorderStyle
import com.example.model.LightLeakStyle
import com.example.ui.components.BrutalistButton
import com.example.ui.components.BrutalistChip
import com.example.ui.components.BrutalistIconButton
import com.example.ui.components.BrutalistSegmentedRow
import com.example.ui.components.brutalistShadow
import com.example.ui.theme.PureInk
import com.example.ui.theme.PurePaper
import com.example.viewmodel.KinoViewModel
import kotlin.math.roundToInt

@Composable
fun DarkroomScreen(
    viewModel: KinoViewModel,
    onBack: () -> Unit,
    onSavedToDetail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = STOCK, 1 = TONE, 2 = ANALOG

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.openUriInDarkroom(uri, onLoaded = {})
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // --- TOP BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, MaterialTheme.colorScheme.outline)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrutalistIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    size = 44.dp,
                    modifier = Modifier.testTag("darkroom_back_button")
                )
                Column {
                    Text(
                        text = stringResource(R.string.darkroom_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = state.darkroomSettings.filmStock.code + " // " +
                            state.darkroomSettings.filmStock.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BrutalistIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.darkroom_reset),
                    onClick = viewModel::resetDarkroomSettings,
                    size = 44.dp,
                    modifier = Modifier.testTag("darkroom_reset_button")
                )
                BrutalistButton(
                    text = if (state.isDarkroomSaving) "SAVING…" else "SAVE",
                    icon = Icons.Filled.Check,
                    onClick = {
                        viewModel.saveDarkroomPrint { saved ->
                            onSavedToDetail(saved.id)
                        }
                    },
                    inverted = true,
                    enabled = state.darkroomSourceBitmap != null && !state.isDarkroomSaving,
                    shadowOffset = 3.dp,
                    modifier = Modifier.testTag("darkroom_save_button")
                )
            }
        }

        // --- PRINT PREVIEW STAGE ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val activeBitmap = if (state.darkroomShowRaw) {
                state.darkroomSourceBitmap
            } else {
                state.darkroomPreviewBitmap ?: state.darkroomSourceBitmap
            }

            if (activeBitmap == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (state.isDarkroomLoading) "LOADING NEGATIVE…" else "NO NEGATIVE LOADED",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    BrutalistButton(
                        text = stringResource(R.string.empty_roll_import_cta),
                        icon = Icons.Outlined.PhotoFilter,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        inverted = true,
                        modifier = Modifier.testTag("darkroom_pick_empty_button")
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .padding(end = 5.dp, bottom = 5.dp)
                        .brutalistShadow(MaterialTheme.colorScheme.outline, 5.dp, 5.dp)
                        .background(PureInk)
                        .border(3.dp, MaterialTheme.colorScheme.outline, RectangleShape)
                ) {
                    Image(
                        bitmap = activeBitmap.asImageBitmap(),
                        contentDescription = "Darkroom retro print preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    // RAW / PRINT Compare Toggle
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrutalistChip(
                            label = if (state.darkroomShowRaw) stringResource(R.string.darkroom_before)
                            else stringResource(R.string.darkroom_after),
                            leadingIcon = Icons.Filled.Compare,
                            selected = state.darkroomShowRaw,
                            onClick = { viewModel.setDarkroomShowRaw(!state.darkroomShowRaw) },
                            minHeight = 36.dp,
                            modifier = Modifier.testTag("darkroom_compare_toggle")
                        )
                        BrutalistChip(
                            label = stringResource(R.string.darkroom_pick_new),
                            selected = false,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            minHeight = 36.dp,
                            modifier = Modifier.testTag("darkroom_import_other_button")
                        )
                    }

                    if (state.isDarkroomSaving) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(PureInk)
                                .border(2.dp, PurePaper)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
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
        }

        // --- CONTROL CONSOLE ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(2.5.dp, MaterialTheme.colorScheme.outline)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrutalistSegmentedRow(
                options = listOf("FILM STOCK", "TONE & GRAIN", "ANALOG FX"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.testTag("darkroom_tab_selector")
            )

            when (selectedTab) {
                0 -> {
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FilmStock.entries, key = { it.code }) { stock ->
                            val selected = stock == state.darkroomSettings.filmStock
                            val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            Box(
                                modifier = Modifier
                                    .padding(end = 3.dp, bottom = 3.dp)
                                    .brutalistShadow(MaterialTheme.colorScheme.outline, 3.dp, 3.dp)
                                    .background(bg)
                                    .border(2.dp, MaterialTheme.colorScheme.outline)
                                    .clickable {
                                        viewModel.updateDarkroomSettings {
                                            it.copy(
                                                filmStock = stock,
                                                grainIntensity = stock.defaultGrain,
                                                vignetteIntensity = stock.defaultVignette,
                                                fadeLift = stock.defaultFade,
                                                halationIntensity = stock.defaultHalation,
                                                chromaticAberration = stock.defaultChromatic,
                                                lightLeak = stock.defaultLightLeak
                                            )
                                        }
                                    }
                                    .testTag("darkroom_stock_${stock.code.lowercase()}")
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    Text(stock.code, style = MaterialTheme.typography.titleSmall, color = fg)
                                    Text(stock.displayName, style = MaterialTheme.typography.labelSmall, color = fg)
                                    Spacer(Modifier.height(2.dp))
                                    Text(stock.toneTag, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BrutalistParamSlider(
                            label = "SILVER GRAIN",
                            valueText = "${(state.darkroomSettings.grainIntensity * 100).roundToInt()}%",
                            value = state.darkroomSettings.grainIntensity,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(grainIntensity = v) } }
                        )
                        BrutalistParamSlider(
                            label = "OPTICAL VIGNETTE",
                            valueText = "${(state.darkroomSettings.vignetteIntensity * 100).roundToInt()}%",
                            value = state.darkroomSettings.vignetteIntensity,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(vignetteIntensity = v) } }
                        )
                        BrutalistParamSlider(
                            label = "MATTE FADE LIFT",
                            valueText = "${(state.darkroomSettings.fadeLift * 100).roundToInt()}%",
                            value = state.darkroomSettings.fadeLift,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(fadeLift = v) } }
                        )
                        BrutalistParamSlider(
                            label = "CONTRAST",
                            valueText = "${(state.darkroomSettings.contrastBoost * 100).roundToInt()}",
                            value = state.darkroomSettings.contrastBoost,
                            valueRange = -0.3f..0.4f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(contrastBoost = v) } }
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("LIGHT LEAK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            BrutalistSegmentedRow(
                                options = LightLeakStyle.entries.map { it.label },
                                selectedIndex = state.darkroomSettings.lightLeak.ordinal,
                                onSelect = { idx ->
                                    viewModel.updateDarkroomSettings { it.copy(lightLeak = LightLeakStyle.entries[idx]) }
                                }
                            )
                        }
                        if (state.darkroomSettings.lightLeak != LightLeakStyle.NONE) {
                            BrutalistParamSlider(
                                label = "LEAK INTENSITY",
                                valueText = "${(state.darkroomSettings.lightLeakIntensity * 100).roundToInt()}%",
                                value = state.darkroomSettings.lightLeakIntensity,
                                valueRange = 0.2f..1f,
                                onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(lightLeakIntensity = v) } }
                            )
                        }
                        BrutalistParamSlider(
                            label = "HALATION BLOOM",
                            valueText = "${(state.darkroomSettings.halationIntensity * 100).roundToInt()}%",
                            value = state.darkroomSettings.halationIntensity,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(halationIntensity = v) } }
                        )
                        BrutalistParamSlider(
                            label = "LENS FRINGING (RGB)",
                            valueText = "${(state.darkroomSettings.chromaticAberration * 100).roundToInt()}%",
                            value = state.darkroomSettings.chromaticAberration,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(chromaticAberration = v) } }
                        )
                        BrutalistParamSlider(
                            label = "DUST & SCRATCHES",
                            valueText = "${(state.darkroomSettings.dustScratches * 100).roundToInt()}%",
                            value = state.darkroomSettings.dustScratches,
                            valueRange = 0f..1f,
                            onValueChange = { v -> viewModel.updateDarkroomSettings { it.copy(dustScratches = v) } }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("QUARTZ DATE STAMP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            BrutalistSegmentedRow(
                                options = DateStampMode.entries.map { it.label },
                                selectedIndex = state.darkroomSettings.dateStamp.ordinal,
                                onSelect = { idx ->
                                    viewModel.updateDarkroomSettings { it.copy(dateStamp = DateStampMode.entries[idx]) }
                                }
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("PRINT BORDER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            BrutalistSegmentedRow(
                                options = FrameBorderStyle.entries.map { it.label },
                                selectedIndex = state.darkroomSettings.frameBorder.ordinal,
                                onSelect = { idx ->
                                    viewModel.updateDarkroomSettings { it.copy(frameBorder = FrameBorderStyle.entries[idx]) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrutalistParamSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
