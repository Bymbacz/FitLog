package com.example.fitlog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChartPoint(
    val label: String,
    val value: Float
)

@Composable
fun AnimatedLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        EmptyChartPlaceholder("Dodaj pomiary, aby zobaczyć wykres trendu", modifier)
        return
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(points, lineColor) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val rawMin = points.minOf { it.value }
    val rawMax = points.maxOf { it.value }
    val range = (rawMax - rawMin).let { if (it < 0.1f) 2f else it }
    val minVal = rawMin - range * 0.15f
    val maxVal = rawMax + range * 0.15f
    val midVal = (minVal + maxVal) / 2f

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            // Oś Y (3 przejrzyste punkty odniesienia)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(44.dp)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatAxisValue(maxVal), fontSize = 10.sp, color = labelColor)
                Text(formatAxisValue(midVal), fontSize = 10.sp, color = labelColor)
                Text(formatAxisValue(minVal), fontSize = 10.sp, color = labelColor)
            }

            // Obszar wykresu
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 6.dp)
            ) {
                val width = size.width
                val height = size.height
                val span = (maxVal - minVal).coerceAtLeast(0.01f)

                // Subtelne poziome linie siatki
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { ratio ->
                    val y = height * ratio
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                // Współrzędne punktów
                val edgeInset = 8.dp.toPx()
                val usableWidth = (width - edgeInset * 2).coerceAtLeast(1f)

                val coords = points.mapIndexed { index, pt ->
                    val x = if (points.size == 1) {
                        width / 2f
                    } else {
                        edgeInset + (index.toFloat() / (points.size - 1)) * usableWidth
                    }
                    val normalizedY = (pt.value - minVal) / span
                    val y = height - (normalizedY * height)
                    Offset(x, y)
                }

                // Płynne odsłanianie od lewej do prawej
                clipRect(right = width * animProgress.value) {
                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 0 until coords.lastIndex) {
                                val p0 = coords[i]
                                val p1 = coords[i + 1]
                                val controlX = (p0.x + p1.x) / 2f
                                cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                            }
                        }

                        // Gradient pod linią
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, height)
                            lineTo(coords.first().x, height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = height
                            )
                        )

                        // Główna krzywa
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Punkty na wykresie
                    coords.forEachIndexed { idx, offset ->
                        val isLast = idx == coords.lastIndex
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isLast) 6.dp.toPx() else 4.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isLast) 4.dp.toPx() else 2.5.dp.toPx(),
                            center = offset
                        )
                    }
                }
            }
        }

        // Oś X (pierwsza, środkowa i ostatnia etykieta, żeby nie nakładały się na siebie)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, fontSize = 10.sp, color = labelColor)
            if (points.size >= 3) {
                Text(points[points.size / 2].label, fontSize = 10.sp, color = labelColor)
            }
            if (points.size >= 2) {
                Text(points.last().label, fontSize = 10.sp, color = labelColor)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Ostatni punkt: ${formatAxisValue(points.last().value)} $unit (${points.last().label})",
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.padding(start = 44.dp)
        )
    }
}

@Composable
fun AnimatedBarChart(
    points: List<ChartPoint>,
    barColor: Color,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty() || points.all { it.value <= 0f }) {
        EmptyChartPlaceholder("Brak danych treningowych w tym okresie", modifier)
        return
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(points, barColor) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    val maxVal = points.maxOf { it.value }.coerceAtLeast(1f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Column(modifier = modifier.fillMaxWidth()) {
        // Wartości nad słupkami
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            points.forEach { pt ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (pt.value > 0f) formatCompactBarValue(pt.value) else "",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = barColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Słupki na Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
        ) {
            val count = points.size
            val gap = 8.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6.dp.toPx())
            val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val left = idx * (barWidth + gap)

                // Subtelne tło toru słupka
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = corner
                )

                val ratio = (pt.value / maxVal).coerceIn(0f, 1f) * animProgress.value
                val barHeight = (size.height * ratio).coerceAtLeast(if (pt.value > 0f) 4.dp.toPx() else 0f)
                if (barHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(barColor, barColor.copy(alpha = 0.55f)),
                            startY = size.height - barHeight,
                            endY = size.height
                        ),
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Etykiety osi X
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            points.forEach { pt ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.label,
                        fontSize = 10.sp,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Maksimum w okresie: ${formatAxisValue(maxVal)} $unit",
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
    }
}

@Composable
private fun EmptyChartPlaceholder(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatAxisValue(value: Float): String =
    if (value % 1f == 0f || value >= 100f) value.toInt().toString() else "%.1f".format(value)

private fun formatCompactBarValue(value: Float): String = when {
    value >= 10000f -> "%.1fk".format(value / 1000f)
    value >= 1000f -> "%.1fk".format(value / 1000f)
    value % 1f == 0f -> value.toInt().toString()
    else -> "%.1f".format(value)
}