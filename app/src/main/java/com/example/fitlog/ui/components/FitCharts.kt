package com.example.fitlog.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

data class ChartPoint(
    val label: String,
    val value: Float
)

@Composable
fun AnimatedLineChart(
    points: List<ChartPoint>,
    lineColor: Color,
    unit: String,
    modifier: Modifier = Modifier,
    allowNegative: Boolean = false,
    trendValues: List<Float>? = null
) {
    if (points.isEmpty()) {
        EmptyChartPlaceholder(modifier)
        return
    }

    val animProgress = remember(points, lineColor) { Animatable(0f) }
    LaunchedEffect(points, lineColor) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val allValues = buildList {
        points.forEach { add(it.value) }
        trendValues?.forEach { add(it) }
    }
    val rawMin = allValues.minOrNull() ?: 0f
    val rawMax = allValues.maxOrNull() ?: 1f
    val rawRange = (rawMax - rawMin).takeIf { it > 0.001f } ?: (abs(rawMax) * 0.1f).coerceAtLeast(1f)
    val pad = rawRange * 0.15f

    val minVal = if (allowNegative) rawMin - pad else (rawMin - pad).coerceAtLeast(0f)
    val maxVal = (rawMax + pad).coerceAtLeast(minVal + 0.5f)
    val span = (maxVal - minVal).coerceAtLeast(0.01f)
    val midVal = (minVal + maxVal) / 2f

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val trendColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
    val showAllDots = points.size <= 15

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 38.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatAxisValue(maxVal), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAxisValue(midVal), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatAxisValue(minVal), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val width = size.width
                val height = size.height
                val edgeInset = 8.dp.toPx()
                val usableWidth = (width - edgeInset * 2).coerceAtLeast(1f)
                val topBottomInset = 8.dp.toPx()
                val usableHeight = (height - topBottomInset * 2).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(topBottomInset, height / 2f, height - topBottomInset).forEach { y ->
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                fun toOffset(index: Int, total: Int, value: Float): Offset {
                    val x = if (total == 1) {
                        width / 2f
                    } else {
                        edgeInset + (index.toFloat() / (total - 1)) * usableWidth
                    }
                    val normalizedY = ((value - minVal) / span).coerceIn(0f, 1f)
                    val y = (height - topBottomInset) - (normalizedY * usableHeight)
                    return Offset(x, y)
                }

                val coords = points.mapIndexed { idx, pt -> toOffset(idx, points.size, pt.value) }

                clipRect(right = width * animProgress.value) {
                    if (coords.size >= 2) {
                        val linePath = buildSmoothPath(coords)
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, height - topBottomInset)
                            lineTo(coords.first().x, height - topBottomInset)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                startY = 0f,
                                endY = height
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Wygładzona linia trendu (np. 7-dniowa średnia krocząca dla wagi)
                    if (!trendValues.isNullOrEmpty() && trendValues.size == points.size && trendValues.size >= 3) {
                        val trendCoords = trendValues.mapIndexed { idx, v -> toOffset(idx, trendValues.size, v) }
                        val trendPath = buildSmoothPath(trendCoords)
                        drawPath(
                            path = trendPath,
                            color = trendColor,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        )
                    }

                    val dotsToDraw = if (showAllDots) coords else listOf(coords.last())
                    dotsToDraw.forEach { pt ->
                        drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Etykiety osi X (pierwsza, środkowa, ostatnia)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (points.size >= 3) {
                Text(points[points.size / 2].label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (points.size >= 2) {
                Text(points.last().label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(6.dp))

        val lastPt = points.last()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ostatni punkt: ${formatAxisValue(lastPt.value)} $unit (${lastPt.label})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!trendValues.isNullOrEmpty() && trendValues.size >= 3) {
                Text(
                    text = "--- trend",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = trendColor
                )
            }
        }
    }
}

@Composable
fun AnimatedBarChart(
    points: List<ChartPoint>,
    barColor: Color,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        EmptyChartPlaceholder(modifier)
        return
    }

    val animProgress = remember(points, barColor) { Animatable(0f) }
    LaunchedEffect(points, barColor) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val barAreaHeight = 148.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (points.size > 8) 4.dp else 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { pt ->
                val targetFraction = (pt.value / maxVal).coerceIn(0f, 1f) * animProgress.value
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Stała, nigdy nieucinana strefa na wartość nad słupkiem
                    Text(
                        text = if (pt.value > 0f) formatCompactNumber(pt.value) else "",
                        fontSize = if (points.size > 8) 9.sp else 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = barColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.height(18.dp)
                    )

                    Spacer(Modifier.height(4.dp))

                    // Tor + wypełniony słupek
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barAreaHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(trackColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (targetFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(targetFraction.coerceAtLeast(0.04f))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(barColor, barColor.copy(alpha = 0.65f))
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = pt.label,
                        fontSize = if (points.size > 8) 9.sp else 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Maksimum w okresie: ${formatAxisValue(points.maxOf { it.value })} $unit",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyChartPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Brak danych w wybranym okresie",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    return Path().apply {
        moveTo(coords.first().x, coords.first().y)
        for (i in 0 until coords.lastIndex) {
            val p0 = coords[i]
            val p1 = coords[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }
}

private fun formatAxisValue(value: Float): String {
    return if (abs(value - value.toInt()) < 0.05f || abs(value) >= 100f) {
        value.toInt().toString()
    } else {
        "%.1f".format(value)
    }
}

private fun formatCompactNumber(value: Float): String {
    return when {
        value >= 1000f -> "%.1fk".format(value / 1000f)
        abs(value - value.toInt()) < 0.05f -> value.toInt().toString()
        else -> "%.1f".format(value)
    }
}