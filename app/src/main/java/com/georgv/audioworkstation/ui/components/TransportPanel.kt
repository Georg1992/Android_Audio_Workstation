package com.georgv.audioworkstation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.georgv.audioworkstation.core.audio.MasterPeakIndicatorLevel
import com.georgv.audioworkstation.R
import com.georgv.audioworkstation.ui.modifiers.consumeAllPointers
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import com.georgv.audioworkstation.ui.theme.AppText
import com.georgv.audioworkstation.ui.theme.Dimens

@Composable
fun TransportPanel(
    isRecording: Boolean,
    isPlaying: Boolean,
    isPlayEnabled: Boolean,
    isStopEnabled: Boolean,
    stopButtonShowsPause: Boolean,
    playheadPositionMs: Long,
    timelineDurationMs: Long,
    screenMessage: String? = null,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onRecord: () -> Unit,
    isRecordEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    inputLocked: Boolean = false,
    timeline: (@Composable () -> Unit)? = null,
) {
    Box(modifier = modifier) {
        TransportCluster(
            modifier = Modifier.transportChrome(),
            inputLocked = inputLocked,
            timeline = { timeline?.invoke() },
            buttons = {
                Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportButton(
                paint = TransportButtonPaint(AppColors.Green, AppColors.SurfaceRaised),
                enabled = isPlayEnabled && !inputLocked,
                onClick = onPlay,
                isActive = isPlaying,
            ) { contentColor ->
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = contentColor,
                    modifier = Modifier.size(Dimens.TransportIconSize),
                )
            }

            TransportButton(
                paint = TransportButtonPaint(AppColors.SurfaceRaised, AppColors.SurfaceRaised),
                enabled = isStopEnabled && !inputLocked,
                onClick = onStop,
                isActive = false,
            ) { contentColor ->
                if (stopButtonShowsPause) {
                    Icon(
                        Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                } else {
                    Icon(
                        Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.cd_stop),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
            }

            val messageScreen = remember { TransportMessageScreen() }
            messageScreen.Show(
                message = screenMessage,
                visualizing = isPlaying || isRecording,
                positionMs = playheadPositionMs,
                durationMs = timelineDurationMs,
                modifier = Modifier.weight(1f),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
            ) {
                TransportButton(
                    paint = TransportButtonPaint(AppColors.Red, AppColors.SurfaceRaised),
                    enabled = isRecordEnabled && !inputLocked,
                    onClick = onRecord,
                    isActive = isRecording,
                ) { contentColor ->
                    Icon(
                        Icons.Filled.FiberManualRecord,
                        contentDescription = stringResource(R.string.cd_record),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
            }
        }
        },
    )
    }
}

@Composable
internal fun TransportCluster(
    timeline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    inputLocked: Boolean = false,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier)
            .padding(horizontal = Dimens.Gap, vertical = Dimens.TransportPanelPadding)
            .consumeAllPointers(enabled = inputLocked),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap / 2),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.TransportTimelineHeight),
        ) {
            timeline()
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap / 2),
            content = buttons,
        )
    }
}

internal fun Modifier.transportControlChrome(
    shape: Shape,
    fill: Color,
): Modifier =
    background(fill, shape)

internal fun Modifier.transportChrome(): Modifier {
    val shape = RoundedCornerShape(Dimens.TransportPanelRadius)
    return shadow(
        elevation = Dimens.PanelElevation,
        shape = shape,
        clip = false,
    ).background(AppColors.SurfaceRaised, shape)
}

@Composable
fun MasterOutputPeakIndicator(
    peakDbText: String,
    indicatorLevel: MasterPeakIndicatorLevel,
    modifier: Modifier = Modifier,
) {
    val lampColor =
        when (indicatorLevel) {
            MasterPeakIndicatorLevel.Red -> AppColors.Red
            MasterPeakIndicatorLevel.Yellow -> AppColors.Yellow
            MasterPeakIndicatorLevel.Green -> AppColors.Green
            MasterPeakIndicatorLevel.Inactive -> AppColors.Green.copy(alpha = 0.35f)
        }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.TightGap),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(lampColor),
        )
        Text(
            text = peakDbText,
            style = AppText.TopBarTitle.copy(fontSize = 8.sp),
            color = AppColors.Text,
            maxLines = 1,
        )
    }
}

/**
 * [active] is the analog green/red glow while playing/recording.
 * Icons stay black; active is a layered circular bloom (Spotify/Apple-style accent
 * presence without a filled rounded-rect button plate). [resting] is chrome fill.
 */
internal data class TransportButtonPaint(
    val active: Color,
    val resting: Color,
)

@Composable
internal fun TransportButton(
    paint: TransportButtonPaint,
    enabled: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    content: @Composable BoxScope.(contentColor: Color) -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.MediumRadius)
    val active = enabled && isActive
    val glow = paint.active

    Box(
        modifier = Modifier
            .size(Dimens.TransportButtonSize)
            .then(
                if (paint.resting.alpha > 0f) {
                    Modifier.transportControlChrome(shape = shape, fill = paint.resting)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(Dimens.TransportButtonSize),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
            ),
        ) {
            Box(
                modifier = Modifier
                    .alpha(if (enabled) 1f else AppOpacity.disabled)
                    .then(
                        if (active) {
                            Modifier.drawBehind { drawActiveTransportGlow(glow) }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content(AppColors.Line)
            }
        }
    }
}

/** Wide outer bloom + bright lamp core — readable premium active, still circular/analog. */
private fun DrawScope.drawActiveTransportGlow(glow: Color) {
    val minDim = size.minDimension
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to glow.copy(alpha = ActiveGlowHotAlpha),
                ActiveGlowCoreStop to glow.copy(alpha = ActiveGlowCoreAlpha),
                ActiveGlowMidStop to glow.copy(alpha = ActiveGlowMidAlpha),
                1f to glow.copy(alpha = 0f),
            ),
        ),
        radius = minDim * ActiveGlowOuterRadiusFraction,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glow.copy(alpha = ActiveGlowLampAlpha),
                glow.copy(alpha = 0f),
            ),
        ),
        radius = minDim * ActiveGlowLampRadiusFraction,
    )
}

private const val ActiveGlowOuterRadiusFraction = 0.98f
private const val ActiveGlowLampRadiusFraction = 0.42f
private const val ActiveGlowHotAlpha = 0.95f
private const val ActiveGlowCoreAlpha = 0.7f
private const val ActiveGlowMidAlpha = 0.35f
private const val ActiveGlowLampAlpha = 0.55f
private const val ActiveGlowCoreStop = 0.22f
private const val ActiveGlowMidStop = 0.55f
