package com.georgv.audioworkstation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.core.audio.TransportWaveformTrace
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One line for the transport screen.
 * At rest it lies flat. While samples arrive it follows them.
 * Dark neon oscilloscope: jagged cyan pixel trace, magenta peak tips.
 * Subclass and override [Line] to change the stroke.
 */
open class TransportWaveform {
    @Composable
    open fun Line(samples: FloatArray, modifier: Modifier = Modifier) {
        check(samples.size == TransportWaveformTrace.PointCount)
        Canvas(modifier = modifier) {
            val cell = PixelCell.toPx()
            val cols = ceil(size.width / cell).toInt().coerceAtLeast(1)
            val rows = ceil(size.height / cell).toInt().coerceAtLeast(1)
            drawRect(
                color = WellFill,
                topLeft = Offset.Zero,
                size = Size(cols * cell, rows * cell),
            )
            val scan = Scanline.toPx()
            var scanY = 0f
            while (scanY < size.height) {
                drawRect(
                    color = ScanlineInk,
                    topLeft = Offset(0f, scanY),
                    size = Size(size.width, 1f),
                )
                scanY += scan
            }

            val inset = LineInset.toPx()
            val mid = size.height / 2f
            val reach = size.height * LineReach
            val span = (size.width - inset * 2f).coerceAtLeast(0f)
            val firstCol = (inset / cell).toInt().coerceIn(0, cols - 1)
            val lastCol = ((inset + span) / cell).toInt().coerceIn(firstCol, cols - 1)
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
                val row = ((mid - sample * reach) / cell).roundToInt().coerceIn(0, rows - 1)
                val from = prevRow ?: row
                val top = min(from, row)
                val bottom = max(from, row)
                val peak = abs(sample) > PeakHint
                val x = col * cell
                drawRect(
                    color = GlowInk,
                    topLeft = Offset(x - cell, top * cell - cell),
                    size = Size(cell * 3f, (bottom - top + 3) * cell),
                )
                for (bridge in top..bottom) {
                    drawRect(
                        color = if (peak && (bridge == top || bridge == bottom)) TipInk else TraceInk,
                        topLeft = Offset(x, bridge * cell),
                        size = Size(cell, cell),
                    )
                }
                prevRow = row
            }
        }
    }

    private companion object {
        val WellFill = AppColors.Line
        val TraceInk = AppColors.Cyan
        val TipInk = AppColors.Pink
        val GlowInk = AppColors.Cyan.copy(alpha = AppOpacity.disabled * 0.55f)
        val ScanlineInk: Color = AppColors.Cyan.copy(alpha = 0.07f)
        val PixelCell = 3.dp
        val Scanline = 4.dp
        val LineInset = 6.dp
        const val LineReach = 0.42f
        const val Gain = 3f
        const val PeakHint = 0.35f
    }
}
