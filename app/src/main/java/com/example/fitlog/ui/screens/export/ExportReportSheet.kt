package com.example.fitlog.ui.screens.export

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fitlog.domain.export.ExportRange
import com.example.fitlog.domain.export.MarkdownFileSharer
import com.example.fitlog.domain.export.MarkdownReportGenerator
import com.example.fitlog.ui.components.FitCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    generator: MarkdownReportGenerator,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedRange by remember { mutableStateOf(ExportRange.LAST_7_DAYS) }
    var markdownText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(selectedRange) {
        isLoading = true
        copiedFeedback = false
        markdownText = generator.generateReport(selectedRange)
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Eksport raportu Markdown",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            // Wybór zakresu
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExportRange.entries.forEachIndexed { idx, range ->
                    SegmentedButton(
                        selected = selectedRange == range,
                        onClick = { selectedRange = range },
                        shape = SegmentedButtonDefaults.itemShape(idx, ExportRange.entries.size),
                        label = { Text(range.label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            // Podgląd wygenerowanego tekstu Markdown
            FitCard(
                modifier = Modifier.heightIn(min = 180.dp, max = 300.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else {
                    Text(
                        text = markdownText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            }

            // Akcje: Kopiuj (1 klik) oraz Udostępnij plik .md
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        MarkdownFileSharer.copyToClipboard(context, markdownText)
                        copiedFeedback = true
                    },
                    enabled = !isLoading && markdownText.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (copiedFeedback) "Skopiowano!" else "Kopiuj tekst",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        MarkdownFileSharer.shareMarkdownFile(context, markdownText, selectedRange.label)
                    },
                    enabled = !isLoading && markdownText.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Plik .md", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}