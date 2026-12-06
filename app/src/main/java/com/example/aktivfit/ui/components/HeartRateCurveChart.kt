package com.example.aktivfit.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme

@Immutable
data class HeartRatePoint(
    val label: String,
    val bpm: Int
)

/**
 * Grafik kurva detak jantung halus menggunakan Compose Canvas (cubic bezier)
 * dengan gradient fill lembut di bawah kurva berwarna Rose (#E11D48 / #FB7185).
 */
@Composable
fun HeartRateCurveChart(
    points: List<HeartRatePoint>,
    modifier: Modifier = Modifier,
    title: String = "Detak Jantung",
    chartHeight: Dp = 148.dp
) {
    val extendedColors = AktivFitTheme.colors
    val surfaceColor = MaterialTheme.colorScheme.surface
    val latestBpm = points.lastOrNull()?.bpm
    val minBpm = points.minOfOrNull { it.bpm }
    val maxBpm = points.maxOfOrNull { it.bpm }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        // Header metrik detak jantung
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            color = extendedColors.heartRateRoseContainer,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = title,
                        tint = extendedColors.heartRateRose,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.textPrimary
                    )
                    Text(
                        text = if (minBpm != null && maxBpm != null) {
                            "Min $minBpm • Maks $maxBpm BPM"
                        } else {
                            "Belum ada catatan BPM"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.textSecondary
                    )
                }
            }

            if (latestBpm != null) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = latestBpm.toString(),
                        style = AktivFitNumericStyles.metricLarge,
                        color = extendedColors.textPrimary
                    )
                    Text(
                        text = "BPM",
                        style = AktivFitNumericStyles.metricUnit,
                        color = extendedColors.heartRateRose,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Data detak jantung harian belum tersedia",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.textSecondary
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
            ) {
                val horizontalPadding = 8.dp.toPx()
                val topPadding = 12.dp.toPx()
                val bottomPadding = 12.dp.toPx()
                val usableWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(1f)
                val usableHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)

                // Garis bantu horizontal tipis
                val guideCount = 3
                val gridStrokePx = 1.dp.toPx()
                for (i in 0 until guideCount) {
                    val y = topPadding + (usableHeight / (guideCount - 1)) * i
                    drawLine(
                        color = extendedColors.chartGridLine,
                        start = Offset(horizontalPadding, y),
                        end = Offset(size.width - horizontalPadding, y),
                        strokeWidth = gridStrokePx
                    )
                }

                val dataMin = (minBpm ?: 60) - 6
                val dataMax = (maxBpm ?: 100) + 6
                val valueSpan = (dataMax - dataMin).coerceAtLeast(1).toFloat()

                val coordinates = points.mapIndexed { index, point ->
                    val x = if (points.size == 1) {
                        horizontalPadding + usableWidth / 2f
                    } else {
                        horizontalPadding + (usableWidth * index / (points.size - 1).toFloat())
                    }
                    val normalized = ((point.bpm - dataMin) / valueSpan).coerceIn(0f, 1f)
                    val y = topPadding + usableHeight * (1f - normalized)
                    Offset(x, y)
                }

                if (coordinates.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(coordinates.first().x, coordinates.first().y)
                        for (i in 0 until coordinates.lastIndex) {
                            val current = coordinates[i]
                            val next = coordinates[i + 1]
                            val controlX = (current.x + next.x) / 2f
                            cubicTo(
                                x1 = controlX,
                                y1 = current.y,
                                x2 = controlX,
                                y2 = next.y,
                                x3 = next.x,
                                y3 = next.y
                            )
                        }
                    }

                    val baselineY = size.height - bottomPadding
                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coordinates.last().x, baselineY)
                        lineTo(coordinates.first().x, baselineY)
                        close()
                    }

                    // Gradient fill lembut di bawah kurva
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                extendedColors.heartRateGradientStart,
                                extendedColors.heartRateGradientEnd
                            ),
                            startY = topPadding,
                            endY = baselineY
                        )
                    )

                    // Efek glow tipis pada Mode Gelap
                    if (extendedColors.isDark) {
                        drawPath(
                            path = strokePath,
                            color = extendedColors.heartRateRose.copy(alpha = 0.24f),
                            style = Stroke(
                                width = 7.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Garis kurva utama berwarna Rose
                    drawPath(
                        path = strokePath,
                        color = extendedColors.heartRateRose,
                        style = Stroke(
                            width = 2.75.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Titik sorot pada nilai detak jantung terbaru
                val lastPoint = coordinates.last()
                drawCircle(
                    color = extendedColors.heartRateRose.copy(alpha = 0.22f),
                    radius = 10.dp.toPx(),
                    center = lastPoint
                )
                drawCircle(
                    color = extendedColors.heartRateRose,
                    radius = 5.dp.toPx(),
                    center = lastPoint
                )
                drawCircle(
                    color = surfaceColor,
                    radius = 2.2.dp.toPx(),
                    center = lastPoint
                )
            }

            // Label sumbu X (waktu)
            val labeledPoints = points.filter { it.label.isNotBlank() }
            if (labeledPoints.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val displayedLabels = if (labeledPoints.size <= 5) {
                        labeledPoints
                    } else {
                        val step = (labeledPoints.lastIndex) / 4f
                        (0..4).map { idx ->
                            labeledPoints[(idx * step).toInt().coerceIn(0, labeledPoints.lastIndex)]
                        }
                    }
                    displayedLabels.forEach { point ->
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

private val SampleHeartRatePoints = listOf(
    HeartRatePoint(label = "06:00", bpm = 62),
    HeartRatePoint(label = "08:30", bpm = 78),
    HeartRatePoint(label = "10:00", bpm = 114),
    HeartRatePoint(label = "12:30", bpm = 86),
    HeartRatePoint(label = "15:00", bpm = 74),
    HeartRatePoint(label = "18:00", bpm = 98),
    HeartRatePoint(label = "21:00", bpm = 70)
)

@Preview(
    name = "HeartRateCurveChart - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun HeartRateCurveChartLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HeartRateCurveChart(
                points = SampleHeartRatePoints,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Preview(
    name = "HeartRateCurveChart - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HeartRateCurveChartDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HeartRateCurveChart(
                points = SampleHeartRatePoints,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
