package com.example.aktivfit.ui.components

import android.content.res.Configuration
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
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.theme.AktivFitNumericStyles
import com.example.aktivfit.ui.theme.AktivFitTheme

enum class MetricAccentTone {
    TEAL,
    ROSE,
    SLEEP,
    POSITIVE,
    WARNING,
    INFO
}

/**
 * Kartu metrik ringkas di dalam GlassCard yang menampilkan ikon, judul,
 * nilai utama berformat tabular, dan badge status/subjudul untuk metrik wellness
 * seperti Kualitas Tidur, Durasi Yoga, dan Skor Pemulihan.
 */
@Composable
fun MetricStatCard(
    title: String,
    value: String,
    statusBadge: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accentTone: MetricAccentTone = MetricAccentTone.TEAL,
    onClick: (() -> Unit)? = null
) {
    val extendedColors = AktivFitTheme.colors
    val (accentColor, containerColor) = resolveToneColors(accentTone)

    GlassCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = containerColor,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        color = containerColor,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusBadge,
                    style = AktivFitNumericStyles.badgeLabel,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = extendedColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = value,
            style = AktivFitNumericStyles.metricMedium,
            color = extendedColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun resolveToneColors(tone: MetricAccentTone): Pair<Color, Color> {
    val colors = AktivFitTheme.colors
    return when (tone) {
        MetricAccentTone.TEAL -> colors.accentTeal to colors.accentTealContainer
        MetricAccentTone.ROSE -> colors.heartRateRose to colors.heartRateRoseContainer
        MetricAccentTone.SLEEP -> colors.statusSleep to colors.statusSleepContainer
        MetricAccentTone.POSITIVE -> colors.statusPositive to colors.statusPositiveContainer
        MetricAccentTone.WARNING -> colors.statusWarning to colors.statusWarningContainer
        MetricAccentTone.INFO -> colors.statusInfo to colors.statusInfoContainer
    }
}

@Preview(
    name = "MetricStatCard - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun MetricStatCardLightPreview() {
    AktivFitTheme(darkTheme = false) {
        MetricStatCardPreviewGrid()
    }
}

@Preview(
    name = "MetricStatCard - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun MetricStatCardDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        MetricStatCardPreviewGrid()
    }
}

@Composable
private fun MetricStatCardPreviewGrid() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Kualitas Tidur",
                    value = "7j 45m",
                    statusBadge = "Baik",
                    subtitle = "Target 8 jam",
                    icon = Icons.Rounded.Bedtime,
                    accentTone = MetricAccentTone.SLEEP,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = "Durasi Yoga",
                    value = "35 mnt",
                    statusBadge = "Tercapai",
                    subtitle = "Mindfulness pagi",
                    icon = Icons.Rounded.SelfImprovement,
                    accentTone = MetricAccentTone.TEAL,
                    modifier = Modifier.weight(1f)
                )
            }
            MetricStatCard(
                title = "Skor Pemulihan",
                value = "82%",
                statusBadge = "Sangat Siap",
                subtitle = "Kondisi tubuh optimal untuk latihan intensitas sedang–tinggi",
                icon = Icons.Rounded.Bolt,
                accentTone = MetricAccentTone.POSITIVE,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
