package com.georgv.audioworkstation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.georgv.audioworkstation.core.audio.TransportWaveformTrace
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

/**
 * One line for the transport screen.
 * At rest it lies flat. While samples arrive it follows them.
 * Clean modern scope: dark well, soft white glow, dim mirrored reflection.
 * Quiet levels are expanded so soft audio still moves the line clearly.
 * Subclass and override [Line] to change the stroke.
 */
open class TransportWaveform {
    @Composable
    open fun Line(samples: FloatArray, modifier: Modifier = Modifier) {
        check(samples.size == TransportWaveformTrace.PointCount)
        Canvas(modifier = modifier) {
            drawRect(color = WellFill)

            val inset = LineInset.toPx()
            val mid = size.height / 2f
            val reach = size.height * LineReach
            val span = (size.width - inset * 2f).coerceAtLeast(0f)
            val sampleLast = samples.lastIndex
            val primary = Path()
            val mirror = Path()
            for (index in samples.indices) {
                val sample = amplifyQuiet(samples[index])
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
        val MirrorTrace = AppColors.SurfaceRaised.copy(alpha = AppOpacity.subtle * 0.7f)
        val MirrorGlow = AppColors.SurfaceRaised.copy(alpha = AppOpacity.disabled * 0.28f)
        val LineInset = 6.dp
        val Hairline = 1.5.dp
        val GlowWidth = 4.dp
        const val LineReach = 0.42f
        /** Linear boost after soft-level expansion. */
        const val Gain = 3.3f
        /** Exponent under 1 expands quiet magnitudes so soft audio still reads. */
        const val QuietExpand = 0.62f

        fun amplifyQuiet(raw: Float): Float {
            val magnitude = abs(raw).coerceIn(0f, 1f)
            val expanded = magnitude.pow(QuietExpand)
            return (expanded * Gain).coerceIn(0f, 1f) * sign(raw)
        }
    }
}
