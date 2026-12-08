package com.example.fitlog.ui.screens.progress

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.fitlog.R
import com.example.fitlog.data.local.PoseType
import com.example.fitlog.data.local.ProgressPhoto
import com.example.fitlog.data.photo.TimelapseVideoExporter
import com.example.fitlog.ui.components.FitCard
import com.example.fitlog.ui.components.SectionHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class PhysiqueSubMode(@StringRes val labelRes: Int) {
    GALLERY(R.string.physique_subtab_gallery),
    COMPARE(R.string.physique_subtab_compare),
    TIMELAPSE(R.string.physique_subtab_timelapse)
}

@Composable
fun PhysiqueTabContent(
    photos: List<ProgressPhoto>,
    onStartPhotoSession: () -> Unit,
    onLinkGalleryPhoto: (Uri, PoseType) -> Unit,
    onDeletePhoto: (ProgressPhoto) -> Unit
) {
    var subMode by remember { mutableStateOf(PhysiqueSubMode.GALLERY) }
    var selectedPose by remember { mutableStateOf(PoseType.FRONT) }
    var pendingGalleryPose by remember { mutableStateOf(PoseType.FRONT) }
    var showGalleryPosePicker by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onLinkGalleryPhoto(uri, pendingGalleryPose)
        }
    }

    val filteredAsc = remember(photos, selectedPose) {
        photos.filter { it.poseType == selectedPose }.sortedBy { it.dateEpochDay }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStartPhotoSession,
                modifier = Modifier
                    .weight(1.5f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.session_title), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            FilledTonalButton(
                onClick = { showGalleryPosePicker = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.physique_add_from_gallery), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PhysiqueSubMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = subMode == mode,
                    onClick = { subMode = mode },
                    shape = SegmentedButtonDefaults.itemShape(idx, PhysiqueSubMode.entries.size),
                    label = { Text(stringResource(mode.labelRes), maxLines = 1, softWrap = false) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PoseType.entries.forEach { pose ->
                FilterChip(
                    selected = selectedPose == pose,
                    onClick = { selectedPose = pose },
                    label = { Text(stringResource(pose.labelRes)) },
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        when (subMode) {
            PhysiqueSubMode.GALLERY -> {
                if (filteredAsc.isEmpty()) {
                    FitCard {
                        Text(
                            text = stringResource(R.string.physique_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.physique_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.physique_gallery_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    val descending = filteredAsc.reversed()
                    descending.chunked(2).forEach { rowPhotos ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPhotos.forEach { photo ->
                                PhotoTileCard(
                                    photo = photo,
                                    onDelete = { onDeletePhoto(photo) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowPhotos.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            PhysiqueSubMode.COMPARE -> {
                BeforeAfterCompareCard(photosAsc = filteredAsc)
            }

            PhysiqueSubMode.TIMELAPSE -> {
                TimelapsePlayerCard(photosAsc = filteredAsc)
            }
        }
    }

    if (showGalleryPosePicker) {
        AlertDialog(
            onDismissRequest = { showGalleryPosePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.physique_add_from_gallery)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.physique_gallery_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PoseType.entries.forEach { pose ->
                            FilterChip(
                                selected = pendingGalleryPose == pose,
                                onClick = { pendingGalleryPose = pose },
                                label = { Text(stringResource(pose.labelRes)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showGalleryPosePicker = false
                    openDocumentLauncher.launch(arrayOf("image/*"))
                }) {
                    Text(stringResource(R.string.common_choose))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGalleryPosePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
private fun PhotoTileCard(
    photo: ProgressPhoto,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val dateStr = LocalDate.ofEpochDay(photo.dateEpochDay).format(formatter)
    val model: Any = if (photo.isExternalUri) Uri.parse(photo.filePath) else File(photo.filePath)

    FitCard(modifier = modifier, contentPadding = PaddingValues(0.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        ) {
            AsyncImage(
                model = model,
                contentDescription = dateStr,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(dateStr, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                photo.weightAtTimeKg?.let { w ->
                    Text("%.1f kg".format(w), color = Color(0xFF2EE59D), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun BeforeAfterCompareCard(photosAsc: List<ProgressPhoto>) {
    if (photosAsc.size < 2) {
        FitCard {
            Text(
                text = stringResource(R.string.physique_need_two_photos),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var beforeIdx by remember(photosAsc) { mutableIntStateOf(0) }
    var afterIdx by remember(photosAsc) { mutableIntStateOf(photosAsc.lastIndex) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    val before = photosAsc[beforeIdx.coerceIn(0, photosAsc.lastIndex)]
    val after = photosAsc[afterIdx.coerceIn(0, photosAsc.lastIndex)]
    val fmt = remember { DateTimeFormatter.ofPattern("d.MM.yy", Locale.getDefault()) }

    val beforeLabel = stringResource(R.string.physique_before)
    val afterLabel = stringResource(R.string.physique_after)

    val beforeModel: Any = if (before.isExternalUri) Uri.parse(before.filePath) else File(before.filePath)
    val afterModel: Any = if (after.isExternalUri) Uri.parse(after.filePath) else File(after.filePath)

    FitCard {
        val weightDelta = if (before.weightAtTimeKg != null && after.weightAtTimeKg != null) {
            val d = after.weightAtTimeKg - before.weightAtTimeKg
            val sign = if (d > 0f) "+" else ""
            "$sign%.1f kg".format(d)
        } else null

        SectionHeader(
            title = stringResource(R.string.physique_compare_header, beforeLabel, afterLabel),
            action = weightDelta?.let { delta ->
                {
                    Text(
                        text = delta,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    }
                }
        ) {
            AsyncImage(
                model = afterModel,
                contentDescription = afterLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            AsyncImage(
                model = beforeModel,
                contentDescription = beforeLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * splitFraction - 1.5.dp)
                        .fillMaxHeight()
                        .width(3.dp)
                        .background(Color(0xFF2EE59D))
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "$beforeLabel: ${LocalDate.ofEpochDay(before.dateEpochDay).format(fmt)}",
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "$afterLabel: ${LocalDate.ofEpochDay(after.dateEpochDay).format(fmt)}",
                    color = Color(0xFF2EE59D),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.physique_drag_slider),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))
        Text(beforeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(photosAsc.indices.toList()) { idx ->
                val d = LocalDate.ofEpochDay(photosAsc[idx].dateEpochDay).format(fmt)
                FilterChip(
                    selected = idx == beforeIdx,
                    onClick = { beforeIdx = idx },
                    label = { Text(d, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(afterLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(photosAsc.indices.toList()) { idx ->
                val d = LocalDate.ofEpochDay(photosAsc[idx].dateEpochDay).format(fmt)
                FilterChip(
                    selected = idx == afterIdx,
                    onClick = { afterIdx = idx },
                    label = { Text(d, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun TimelapsePlayerCard(photosAsc: List<ProgressPhoto>) {
    if (photosAsc.size < 2) {
        FitCard {
            Text(
                text = stringResource(R.string.physique_need_two_photos),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var currentIndex by remember(photosAsc) { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var delayMs by remember { mutableLongStateOf(450L) }
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exporter = remember { TimelapseVideoExporter(context) }
    var exportProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPlaying, delayMs, photosAsc) {
        while (isPlaying) {
            delay(delayMs)
            currentIndex = (currentIndex + 1) % photosAsc.size
        }
    }

    val activePhoto = photosAsc[currentIndex.coerceIn(0, photosAsc.lastIndex)]
    val model: Any = if (activePhoto.isExternalUri) Uri.parse(activePhoto.filePath) else File(activePhoto.filePath)

    FitCard {
        SectionHeader(
            title = "${stringResource(R.string.physique_subtab_timelapse)} (${currentIndex + 1}/${photosAsc.size})"
        )
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = LocalDate.ofEpochDay(activePhoto.dateEpochDay).format(fmt),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    activePhoto.weightAtTimeKg?.let { w ->
                        Text(
                            text = "%.1f kg".format(w),
                            color = Color(0xFF2EE59D),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Slider(
            value = currentIndex.toFloat(),
            onValueChange = {
                isPlaying = false
                currentIndex = it.toInt().coerceIn(0, photosAsc.lastIndex)
            },
            valueRange = 0f..(photosAsc.lastIndex.toFloat())
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { isPlaying = !isPlaying },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isPlaying) R.string.physique_pause else R.string.physique_play))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(700L to "1×", 450L to "2×", 220L to "4×").forEach { (ms, label) ->
                    FilterChip(
                        selected = delayMs == ms,
                        onClick = { delayMs = ms },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = {
                isPlaying = false
                exportError = null
                scope.launch {
                    val res = exporter.exportToMp4(
                        photosAsc = photosAsc,
                        frameDurationMs = delayMs,
                        onProgress = { cur, tot -> exportProgress = cur to tot }
                    )
                    exportProgress = null
                    res.fold(
                        onSuccess = { mp4File -> exporter.shareVideoFile(mp4File) },
                        onFailure = { err -> exportError = err.message }
                    )
                }
            },
            enabled = exportProgress == null,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = exportProgress?.let { (c, t) ->
                    stringResource(R.string.timelapse_exporting, c, t)
                } ?: stringResource(R.string.timelapse_export_mp4),
                fontWeight = FontWeight.SemiBold
            )
        }
        exportError?.let { err ->
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.timelapse_export_error, err),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}