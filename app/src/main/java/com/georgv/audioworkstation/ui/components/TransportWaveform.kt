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
 * Mild sawtooth corners — sharper than a sine, gentler than lightning chaos.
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
            var prevX = inset
            var prevY = mid
            primary.moveTo(prevX, prevY)
            mirror.moveTo(prevX, prevY)
            for (index in samples.indices) {
                val sample = amplifyQuiet(samples[index])
                val x = inset + span * index / sampleLast
                val y = mid - sample * reach
                val mirrorY = mid + sample * reach
                if (index > 0) {
                    // Mild saw: hold the previous level, then hard corner into the new sample.
                    val holdX = prevX + (x - prevX) * SawHold
                    primary.lineTo(holdX, prevY)
                    mirror.lineTo(holdX, mid * 2f - prevY)
                }
                primary.lineTo(x, y)
                mirror.lineTo(x, mirrorY)
                prevX = x
                prevY = y
            }

            val glowStroke = Stroke(
                width = GlowWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val coreStroke = Stroke(
                width = Hairline.toPx(),
                cap = StrokeCap.Butt,
                join = StrokeJoin.Miter,
                miter = MiterLimit,
            )
            drawPath(path = mirror, color = MirrorGlow, style = glowStroke)
            drawPath(path = mirror, color = MirrorTrace, style = coreStroke)
            drawPath(path = primary, color = TraceGlow, style = glowStroke)
            drawPath(path = primary, color = TraceCore, style = coreStroke)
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
        const val Gain = 4.2f
        const val QuietExpand = 0.55f
        /** Fraction of the step that holds the previous level before the hard saw corner. */
        const val SawHold = 0.72f
        const val MiterLimit = 6f

        fun amplifyQuiet(raw: Float): Float {
            val magnitude = abs(raw).coerceIn(0f, 1f)
            val expanded = magnitude.pow(QuietExpand)
            return (expanded * Gain).coerceIn(0f, 1f) * sign(raw)
        }
    }
}
