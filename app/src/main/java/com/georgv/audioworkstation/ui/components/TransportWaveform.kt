package com.georgv.audioworkstation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.core.audio.TransportWaveformTrace
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import kotlin.math.roundToInt

/**
 * One line for the transport screen.
 * At rest it lies flat. While samples arrive it follows them.
 * Cinematic oscilloscope: grainy dark screen, bright white jagged glow,
 * dimmer mirrored reflection under the center line.
 * Subclass and override [Line] to change the stroke.
 */
open class TransportWaveform {
    @Composable
    open fun Line(samples: FloatArray, modifier: Modifier = Modifier) {
        check(samples.size == TransportWaveformTrace.PointCount)
        Canvas(modifier = modifier) {
            drawRect(color = WellFill)
            val grain = GrainSize.toPx()
            val grainCols = (size.width / grain).roundToInt().coerceAtLeast(1)
            val grainRows = (size.height / grain).roundToInt().coerceAtLeast(1)
            for (row in 0 until grainRows) {
                for (col in 0 until grainCols) {
                    val speck = grainHash(col, row)
                    if (speck and 7 == 0) {
                        val alpha = if ((speck ushr 3) and 1 == 0) {
                            GrainAlphaStrong
                        } else {
                            GrainAlphaSoft
                        }
                        drawRect(
                            color = TraceCore.copy(alpha = alpha),
                            topLeft = Offset(col * grain, row * grain),
                            size = Size(grain, grain),
                        )
                    }
                }
            }

            val inset = LineInset.toPx()
            val mid = size.height / 2f
            val reach = size.height * LineReach
            val span = (size.width - inset * 2f).coerceAtLeast(0f)
            val sampleLast = samples.lastIndex
            val primary = Path()
            val mirror = Path()
            for (index in samples.indices) {
                val sample = (samples[index] * Gain).coerceIn(-1f, 1f)
                val x = inset + span * index / sampleLast
                val y = mid - sample * reach
                val mirrorY = mid + sample * reach
                if (index == 0) {
                    primary.moveTo(x, y)
                    mirror.moveTo(x, mirrorY)
                } else {
                    primary.lineTo(x, y)
                    mirror.lineTo(x, mirrorY)
                }
            }

            drawPath(
                path = mirror,
                color = MirrorGlow,
                style = Stroke(
                    width = GlowWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = mirror,
                color = MirrorTrace,
                style = Stroke(
                    width = Hairline.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            drawPath(
                path = primary,
                color = TraceGlowOuter,
                style = Stroke(
                    width = OuterGlowWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = primary,
                color = TraceGlow,
                style = Stroke(
                    width = GlowWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = primary,
                color = TraceCore,
                style = Stroke(
                    width = Hairline.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }

    private companion object {
        val WellFill = AppColors.Line
        val TraceCore = AppColors.SurfaceRaised
        val TraceGlow = AppColors.SurfaceRaised.copy(alpha = AppOpacity.disabled)
        val TraceGlowOuter = AppColors.SurfaceRaised.copy(alpha = AppOpacity.disabled * 0.45f)
        val MirrorTrace = AppColors.SurfaceRaised.copy(alpha = AppOpacity.subtle)
        val MirrorGlow = AppColors.SurfaceRaised.copy(alpha = AppOpacity.disabled * 0.35f)
        val GrainSize = 2.dp
        val LineInset = 6.dp
        val Hairline = 1.5.dp
        val GlowWidth = 5.dp
        val OuterGlowWidth = 10.dp
        const val LineReach = 0.38f
        const val Gain = 3f
        const val GrainAlphaStrong = 0.1f
        const val GrainAlphaSoft = 0.045f

        fun grainHash(col: Int, row: Int): Int {
            var x = col * 374761393 + row * 668265263
            x = (x xor (x ushr 13)) * 1274126177
            return x xor (x ushr 16)
        }
    }
}
