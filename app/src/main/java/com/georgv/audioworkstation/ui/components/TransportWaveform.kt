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
 * Clean modern dark well, soft white glow, dim mirror.
 * Thin lightning / sawtooth bolts — sharp, chaotic zigzags.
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
            val stride = SampleStride
            val toothCount = (sampleLast / stride).coerceAtLeast(1)
            var prevX = inset
            var prevY = mid
            primary.moveTo(prevX, prevY)
            mirror.moveTo(prevX, prevY)
            for (tooth in 0..toothCount) {
                val index = (tooth * stride).coerceAtMost(sampleLast)
                val sample = amplifyQuiet(samples[index])
                val xPeak = inset + span * index / sampleLast
                val yPeak = mid - sample * reach
                val chaosSeed = tooth * 131 + (samples[index] * 10000f).toInt()
                appendSawLightning(
                    path = primary,
                    fromX = prevX,
                    fromY = prevY,
                    toX = xPeak,
                    toY = yPeak,
                    energy = abs(sample),
                    reach = reach,
                    seed = chaosSeed,
                    flip = 1f,
                )
                appendSawLightning(
                    path = mirror,
                    fromX = prevX,
                    fromY = mid * 2f - prevY,
                    toX = xPeak,
                    toY = mid * 2f - yPeak,
                    energy = abs(sample),
                    reach = reach,
                    seed = chaosSeed xor 0x27d4eb2d,
                    flip = -1f,
                )
                prevX = xPeak
                prevY = yPeak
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
        val MirrorTrace = AppColors.SurfaceRaised.copy(alpha = AppOpacity.subtle * 0.65f)
        val MirrorGlow = AppColors.SurfaceRaised.copy(alpha = AppOpacity.disabled * 0.22f)
        val LineInset = 6.dp
        val Hairline = 1.dp
        val GlowWidth = 2.5.dp
        const val LineReach = 0.44f
        const val Gain = 4.2f
        const val QuietExpand = 0.55f
        const val SampleStride = 2
        const val BoltJag = 1.1f
        const val MiterLimit = 12f
        const val ChaosFloor = 0.12f

        fun amplifyQuiet(raw: Float): Float {
            val magnitude = abs(raw).coerceIn(0f, 1f)
            val expanded = magnitude.pow(QuietExpand)
            return (expanded * Gain).coerceIn(0f, 1f) * sign(raw)
        }

        /**
         * Chaotic saw / lightning tooth: three irregular corners, then snap to the tip.
         */
        fun appendSawLightning(
            path: Path,
            fromX: Float,
            fromY: Float,
            toX: Float,
            toY: Float,
            energy: Float,
            reach: Float,
            seed: Int,
            flip: Float,
        ) {
            val kick = energy.coerceAtLeast(ChaosFloor)
            val dx = toX - fromX
            val dy = toY - fromY
            // Three chaotic mid-bolts with scrambled along-track positions.
            for (step in 0 until 3) {
                val h = boltHash(seed xor (step + 1) * 0x85ebca6b.toInt())
                val along = 0.18f + ((h and 1023) / 1023f) * 0.62f
                val unit = ((h ushr 10) and 1023) / 1023f
                val side = if ((h ushr 20) and 1 == 0) 1f else -1f
                val spike = when (step) {
                    0 -> 1f
                    1 -> 0.85f
                    else -> 0.55f
                }
                val jag = side * flip * (0.35f + unit * 0.65f) * kick * reach * BoltJag * spike
                val x = fromX + dx * along
                val y = fromY + dy * along + jag
                path.lineTo(x, y)
            }
            path.lineTo(toX, toY)
        }

        fun boltHash(seed: Int): Int {
            var x = seed * 374761393
            x = (x xor (x ushr 13)) * 1274126177
            return x xor (x ushr 16)
        }
    }
}
