package com.example.aktivfit.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Cincin progres target harian berbasis Compose Canvas dengan animasi halus,
 * aksen Teal (#0D9488 / #2DD4BF), efek glow lembut pada Dark Mode, serta
 * tampilan angka utama, target, dan persentase di bagian tengah.
 */
@Composable
fun DailyTargetProgressRing(
    currentValue: Int,
    targetValue: Int,
    modifier: Modifier = Modifier,
    title: String = "Target Harian",
    unitLabel: String = "langkah",
    ringSize: Dp = 224.dp,
    strokeWidth: Dp = 18.dp,
    animateOnStart: Boolean = true
) {
    val extendedColors = AktivFitTheme.colors
    val safeCurrent = currentValue.coerceAtLeast(0)
    val safeTarget = targetValue.coerceAtLeast(1)
    val rawRatio = safeCurrent.toFloat() / safeTarget.toFloat()
    val clampedProgress = rawRatio.coerceIn(0f, 1f)
    val percentage = (rawRatio * 100f).roundToInt().coerceAtLeast(0)

    var targetProgress by remember(animateOnStart) {
        mutableFloatStateOf(if (animateOnStart) 0f else clampedProgress)
    }

    LaunchedEffect(clampedProgress) {
        targetProgress = clampedProgress
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = 900,
            easing = FastOutSlowInEasing
        ),
        label = "daily_target_progress_ring"
    )

    val numberFormatter = remember {
        NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
    }
    val formattedCurrent = remember(safeCurrent) { numberFormatter.format(safeCurrent) }
    val formattedTarget = remember(safeTarget) { numberFormatter.format(safeTarget) }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 1.1f
            val arcSize = Size(
                width = (size.width - inset * 2f).coerceAtLeast(0f),
                height = (size.height - inset * 2f).coerceAtLeast(0f)
            )
            val topLeft = Offset(inset, inset)
            val sweepAngle = 360f * animatedProgress

            // Lintasan latar cincin progres
            drawArc(
                color = extendedColors.progressTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Efek glow lembut berlapis khusus Mode Gelap
            if (extendedColors.isDark && sweepAngle > 0f) {
                drawArc(
                    color = extendedColors.accentTeal.copy(alpha = 0.09f),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.0f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = extendedColors.accentTeal.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.55f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = extendedColors.accentTeal.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.25f, cap = StrokeCap.Round)
                )
            }

            // Busur progres utama beraksen Teal
            if (sweepAngle > 0f) {
                drawArc(
                    color = extendedColors.accentTeal,
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = strokeWidth + 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = extendedColors.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formattedCurrent,
                style = AktivFitNumericStyles.metricHero,
                color = extendedColors.textPrimary
            )
            Text(
                text = "dari $formattedTarget $unitLabel",
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .background(
                        color = extendedColors.accentTealContainer,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$percentage% tercapai",
                    style = AktivFitNumericStyles.badgeLabel,
                    color = extendedColors.accentTeal
                )
            }
        }
    }
}

@Preview(
    name = "DailyTargetProgressRing - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun DailyTargetProgressRingLightPreview() {
    AktivFitTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                DailyTargetProgressRing(
                    currentValue = 10452,
                    targetValue = 12000,
                    animateOnStart = false
                )
            }
        }
    }
}

@Preview(
    name = "DailyTargetProgressRing - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DailyTargetProgressRingDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                DailyTargetProgressRing(
                    currentValue = 10452,
                    targetValue = 12000,
                    animateOnStart = false
                )
            }
        }
    }
}
