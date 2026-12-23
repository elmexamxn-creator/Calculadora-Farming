package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Crisp crossed-swords vector matching the Lucide Swords icon used on "Delantero %". */
val CrossedSwordsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CrossedSwords",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Sword 1 blade
            moveTo(14.5f, 17.5f)
            lineTo(3f, 6f)
            verticalLineTo(3f)
            horizontalLineTo(6f)
            lineTo(17.5f, 14.5f)
            // Sword 1 guard & hilt
            moveTo(13f, 19f)
            lineTo(19f, 13f)
            moveTo(16f, 16f)
            lineTo(20f, 20f)
            moveTo(19f, 21f)
            lineTo(21f, 19f)
            // Sword 2 blade
            moveTo(14.5f, 6.5f)
            lineTo(18f, 3f)
            horizontalLineTo(21f)
            verticalLineTo(6f)
            lineTo(17.5f, 9.5f)
            // Sword 2 guard & hilt
            moveTo(5f, 14f)
            lineTo(9f, 18f)
            moveTo(7f, 17f)
            lineTo(4f, 20f)
            moveTo(3f, 19f)
            lineTo(5f, 21f)
        }
    }.build()
}
