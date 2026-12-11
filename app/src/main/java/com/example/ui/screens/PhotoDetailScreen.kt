package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.BrutalistButton
import com.example.ui.components.BrutalistCard
import com.example.ui.components.BrutalistHatchStrip
import com.example.ui.components.BrutalistIconButton
import com.example.ui.components.brutalistShadow
import com.example.ui.theme.PureInk
import com.example.viewmodel.KinoViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotoDetailScreen(
    photoId: String,
    viewModel: KinoViewModel,
    onBack: () -> Unit,
    onOpenDarkroom: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val photo = state.roll.firstOrNull { it.id == photoId }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, MaterialTheme.colorScheme.outline)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrutalistIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    size = 44.dp,
                    modifier = Modifier.testTag("detail_back_button")
                )
                Column {
                    Text(
                        text = stringResource(R.string.detail_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (photo != null) {
                        Text(
                            text = String.format(Locale.US, "FRAME %02dA // %s", photo.frameNumber, photo.filmCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (photo != null) {
                BrutalistIconButton(
                    icon = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cd_delete_photo),
                    onClick = { showDeleteConfirm = true },
                    size = 44.dp,
                    modifier = Modifier.testTag("detail_delete_button")
                )
            }
        }

        if (photo == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "FRAME NOT FOUND",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status Toast
            if (state.statusBanner != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .border(2.dp, MaterialTheme.colorScheme.outline)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            // Full Print Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 5.dp, bottom = 5.dp)
                    .brutalistShadow(MaterialTheme.colorScheme.outline, 5.dp, 5.dp)
                    .background(PureInk)
                    .border(3.dp, MaterialTheme.colorScheme.outline, RectangleShape)
            ) {
                AsyncImage(
                    model = File(photo.filePath),
                    contentDescription = "Developed print ${photo.filmName}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Analog Recipe Metadata Spec Sheet
            BrutalistCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LAB SPEC SHEET",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                                .format(Date(photo.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BrutalistHatchStrip(height = 6.dp)
                    SpecRow("FILM STOCK", "${photo.filmName} (${photo.filmCode})")
                    SpecRow("GRAIN / VIGNETTE", "${photo.grainPercent}% // ${photo.vignettePercent}%")
                    SpecRow("LIGHT LEAK", photo.lightLeakName)
                    SpecRow("FRAME / RATIO", "${photo.frameStyleName} // ${photo.aspectRatioLabel}")
                }
            }

            // Action Deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrutalistButton(
                    text = "RE-LAB",
                    icon = Icons.Filled.Tune,
                    onClick = {
                        viewModel.openPhotoInDarkroom(photo, onLoaded = onOpenDarkroom)
                    },
                    inverted = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_redevelop_button")
                )
                BrutalistButton(
                    text = "SAVE",
                    icon = Icons.Filled.Download,
                    onClick = { viewModel.exportPhotoCopy(photo) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_save_gallery_button")
                )
            }

            BrutalistButton(
                text = "SHARE DEVELOPED PRINT",
                icon = Icons.Filled.Share,
                onClick = {
                    val shareUri = viewModel.getShareUri(photo)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Kino Raw Print"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_share_button")
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showDeleteConfirm && photo != null) {
        Dialog(onDismissRequest = { showDeleteConfirm = false }) {
            BrutalistCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.delete_dialog_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.delete_dialog_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrutalistButton(
                            text = stringResource(R.string.delete_cancel),
                            onClick = { showDeleteConfirm = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_cancel_button")
                        )
                        BrutalistButton(
                            text = stringResource(R.string.delete_confirm),
                            onClick = {
                                showDeleteConfirm = false
                                viewModel.deletePhoto(photo, onDeleted = onBack)
                            },
                            inverted = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_confirm_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
