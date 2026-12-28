package com.paladin.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.TextSecondary

/**
 * Dezenter Fantasy-Verschiebe-Indikator: drei kleine, übereinanderliegende Rauten (◆).
 */
@Composable
fun FantasyDragGrip(
    isDragging: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = if (isDragging) PaladinGold else TextSecondary.copy(alpha = 0.7f)
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Gedrückt halten zum Verschieben" }
    ) {
        val centerX = this.size.width / 2f
        val diamondRadius = this.size.width * 0.13f
        val spacing = this.size.height * 0.27f
        val centerY = this.size.height / 2f

        val positionsY = listOf(
            centerY - spacing,
            centerY,
            centerY + spacing
        )

        positionsY.forEach { y ->
            val path = Path().apply {
                moveTo(centerX, y - diamondRadius)
                lineTo(centerX + diamondRadius, y)
                lineTo(centerX, y + diamondRadius)
                lineTo(centerX - diamondRadius, y)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}
