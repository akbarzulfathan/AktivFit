package com.example.aktivfit.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.aktivfit.ui.theme.AktivFitTheme

/**
 * Kartu minimalis bergaya glassmorphism halus yang adaptif terhadap Mode Terang dan Mode Gelap.
 * Menggunakan latar semi-transparan dengan sorotan gradien lembut serta border tipis 1.dp.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extendedColors = AktivFitTheme.colors
    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            extendedColors.glassSurfaceHighlight,
            extendedColors.glassSurface
        )
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = glassBrush, shape = shape)
            .border(
                width = borderWidth,
                color = extendedColors.glassBorder,
                shape = shape
            )
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Preview(
    name = "GlassCard - Light",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun GlassCardLightPreview() {
    AktivFitTheme(darkTheme = false) {
        GlassCardPreviewContent()
    }
}

@Preview(
    name = "GlassCard - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun GlassCardDarkPreview() {
    AktivFitTheme(darkTheme = true) {
        GlassCardPreviewContent()
    }
}

@Composable
private fun GlassCardPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ringkasan Kebugaran",
                    style = MaterialTheme.typography.titleMedium,
                    color = AktivFitTheme.colors.textPrimary
                )
                Text(
                    text = "Kartu bergaya glassmorphism halus dengan border tipis 1.dp adaptif.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AktivFitTheme.colors.textSecondary
                )
            }
        }
    }
}
