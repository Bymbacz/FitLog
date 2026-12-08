package com.example.fitlog.ui.screens.progress

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fitlog.R
import com.example.fitlog.data.repository.ActivityInsights
import com.example.fitlog.di.AppContainer
import com.example.fitlog.domain.export.MonthlySummaryCardGenerator
import com.example.fitlog.domain.export.ShareCardFormat
import com.example.fitlog.domain.export.ShareCardTheme
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.core.graphics.toColorInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlySummaryShareScreen(
    appContainer: AppContainer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val generator = remember { MonthlySummaryCardGenerator(context) }

    val allWorkouts by appContainer.workoutRepository.observeAllWorkouts().collectAsState(initial = emptyList())
    val allMeasurements by appContainer.progressRepository.observeAllMeasurements().collectAsState(initial = emptyList())
    val allPhotos by appContainer.photoRepository.observeAllPhotos().collectAsState(initial = emptyList())
    val insights by appContainer.activityInsightsRepository.observeInsights().collectAsState(initial = ActivityInsights())

    val currentYm = remember { YearMonth.now() }
    val monthOptions = remember { listOf(currentYm, currentYm.minusMonths(1), currentYm.minusMonths(2)) }
    val monthFmt = remember { DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl", "PL")) }

    var selectedYm by remember { mutableStateOf(currentYm) }
    var selectedFormat by remember { mutableStateOf(ShareCardFormat.STORIES_9_16) }
    var selectedTheme by remember { mutableStateOf(ShareCardTheme.GRAPHITE_MINT) }
    var includePhotos by remember { mutableStateOf(false) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Automatyczne przerysowywanie podglądu przy każdej zmianie opcji lub załadowaniu danych
    LaunchedEffect(
        selectedYm,
        selectedFormat,
        selectedTheme,
        includePhotos,
        allWorkouts,
        allMeasurements,
        allPhotos,
        insights
    ) {
        statusBanner = null
        val rendered = generator.renderBitmap(
            yearMonth = selectedYm,
            format = selectedFormat,
            theme = selectedTheme,
            allWorkouts = allWorkouts,
            allMeasurements = allMeasurements,
            allPhotos = allPhotos,
            insights = insights,
            includePhotos = includePhotos && allPhotos.size >= 2
        )
        previewBitmap = rendered
    }

    val savedGalleryText = stringResource(R.string.share_monthly_saved_gallery)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Text(
                        text = stringResource(R.string.share_monthly_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Pasek wyboru miesiąca
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(monthOptions) { ym ->
                    val lbl = ym.atDay(1).format(monthFmt).replaceFirstChar { it.uppercase() }
                    FilterChip(
                        selected = selectedYm == ym,
                        onClick = { selectedYm = ym },
                        label = { Text(lbl) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            // 2. ŚRODKOWA STREFA: ŻYWY PODGLĄD KARTY PNG (bez migającego spinnera przy zmianie stylu)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val aspect = previewBitmap?.let { it.width.toFloat() / it.height.toFloat() }
                    ?: (selectedFormat.widthPx.toFloat() / selectedFormat.heightPx.toFloat())

                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.share_monthly_title),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                        }
                    }
                }
            }

            // 3. PANEL PERSONALIZACJI: Styl tła + Format (9:16 / 4:5)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.share_monthly_theme),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShareCardTheme.entries.forEach { theme ->
                                ThemeSwatchDot(
                                    theme = theme,
                                    selected = selectedTheme == theme,
                                    onClick = { selectedTheme = theme }
                                )
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val formats = listOf(
                            ShareCardFormat.STORIES_9_16 to stringResource(R.string.share_monthly_stories),
                            ShareCardFormat.POST_4_5 to stringResource(R.string.share_monthly_post)
                        )
                        formats.forEachIndexed { idx, (fmt, label) ->
                            SegmentedButton(
                                selected = selectedFormat == fmt,
                                onClick = { selectedFormat = fmt },
                                shape = SegmentedButtonDefaults.itemShape(idx, formats.size),
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    if (allPhotos.size >= 2) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { includePhotos = !includePhotos }
                        ) {
                            Checkbox(
                                checked = includePhotos,
                                onCheckedChange = { includePhotos = it },
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.share_monthly_include_photos),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            statusBanner?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // 4. DOLNY PASEK AKCJI: Zapisz do Galerii + Udostępnij
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val bmp = previewBitmap ?: return@OutlinedButton
                        isExporting = true
                        scope.launch {
                            val res = generator.saveBitmapToGallery(bmp, selectedYm, selectedFormat)
                            isExporting = false
                            statusBanner = res.fold(
                                onSuccess = { savedGalleryText },
                                onFailure = { it.message ?: "Błąd zapisu" }
                            )
                        }
                    },
                    enabled = previewBitmap != null && !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.share_monthly_save_gallery), fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val bmp = previewBitmap ?: return@Button
                        isExporting = true
                        scope.launch {
                            val res = generator.saveBitmapToCachePng(bmp, selectedYm, selectedFormat)
                            isExporting = false
                            res.onSuccess { file -> generator.sharePngFile(file) }
                        }
                    },
                    enabled = previewBitmap != null && !isExporting,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.share_monthly_share_now), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchDot(
    theme: ShareCardTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = remember(theme) { Color(theme.bgMidHex.toColorInt()) }
    val accentColor = remember(theme) { Color(theme.accentHex.toColorInt()) }

    Surface(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.5.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = theme.label,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}