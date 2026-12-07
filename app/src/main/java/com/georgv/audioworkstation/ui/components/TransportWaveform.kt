package com.georgv.audioworkstation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.core.audio.TransportWaveformTrace
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One line for the transport screen.
 * At rest it lies flat. While samples arrive it follows them.
 * Drawn as chunky CRT/LCD pixels on a matching pixelated well.
 * Subclass and override [Line] to change the stroke.
 */
open class TransportWaveform {
    @Composable
    open fun Line(samples: FloatArray, modifier: Modifier = Modifier) {
        check(samples.size == TransportWaveformTrace.PointCount)
        Canvas(modifier = modifier) {
            val cell = PixelCell.toPx()
            val cols = ceil(size.width / cell).toInt()
            val rows = ceil(size.height / cell).toInt()
            val wellLit = VisualizerWellLit
            val wellDim = VisualizerWellDim
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    val fill = if (((col + row) and 1) == 0) wellLit else wellDim
                    drawRect(
                        color = fill,
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell),
                    )
                }
            }

            val inset = LineInset.toPx()
            val mid = size.height / 2f
            val reach = size.height * LineReach
            val span = (size.width - inset * 2f).coerceAtLeast(0f)
            val firstCol = (inset / cell).toInt().coerceIn(0, (cols - 1).coerceAtLeast(0))
            val lastCol = ((inset + span) / cell).toInt().coerceIn(firstCol, (cols - 1).coerceAtLeast(0))
            val sampleLast = samples.lastIndex
            var prevRow: Int? = null
            for (col in firstCol..lastCol) {
                val t = if (lastCol == firstCol) {
                    0f
                } else {
                    (col - firstCol).toFloat() / (lastCol - firstCol).toFloat()
                }
                val samplePos = t * sampleLast
                val left = samplePos.toInt().coerceIn(0, sampleLast)
                val right = (left + 1).coerceAtMost(sampleLast)
                val frac = samplePos - left
                val mixed = samples[left] * (1f - frac) + samples[right] * frac
                val sample = (mixed * Gain).coerceIn(-1f, 1f)
                val y = mid - sample * reach
                val row = (y / cell).roundToInt().coerceIn(0, rows - 1)
                val from = prevRow
                if (from != null) {
                    val top = min(from, row)
                    val bottom = max(from, row)
                    for (bridge in top..bottom) {
                        drawRect(
                            color = VisualizerAccent,
                            topLeft = Offset(col * cell, bridge * cell),
                            size = Size(cell, cell),
                        )
                    }
                } else {
                    drawRect(
                        color = VisualizerAccent,
                        topLeft = Offset(col * cell, row * cell),
                        size = Size(cell, cell),
                    )
                }
                prevRow = row
            }
        }
    }

    private companion object {
        /** Black pixels on the light gray pixel well — distinct from red playhead. */
        val VisualizerAccent = AppColors.Line
        val VisualizerWellLit = AppColors.SurfacePressed
        val VisualizerWellDim = lerp(
            AppColors.SurfacePressed,
            AppColors.Line,
            AppOpacity.disabled,
        )
        val PixelCell = 5.dp
        val LineInset = 8.dp
        const val LineReach = 0.42f
        const val Gain = 3f
    }
}
