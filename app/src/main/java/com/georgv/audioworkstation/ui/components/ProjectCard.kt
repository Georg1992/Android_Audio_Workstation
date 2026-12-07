package com.georgv.audioworkstation.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.georgv.audioworkstation.R
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppOpacity
import com.georgv.audioworkstation.ui.theme.AppText
import com.georgv.audioworkstation.ui.theme.Dimens
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ProjectCardOpening(
    val opened: Boolean,
    val mixAvailable: Boolean,
    val onToggle: () -> Unit,
    val onOpen: () -> Unit,
)

@Composable
fun ProjectCard(
    card: ShownCard,
    opening: ProjectCardOpening,
    actions: @Composable RowScope.() -> Unit,
    playback: @Composable () -> Unit,
    collapsedHeight: Dp,
) {
    val shape = RoundedCornerShape(Dimens.TileRadius)
    val context = LocalContext.current
    var bitmap by remember(card.imagePath) { mutableStateOf<ImageBitmap?>(null) }
    var artLuminance by remember(card.imagePath) { mutableFloatStateOf(CollapsedPendingArtLuminance) }
    LaunchedEffect(card.imagePath) {
        val path = card.imagePath
        val sampled = withContext(Dispatchers.IO) {
            val custom = if (path == null) {
                null
            } else {
                BitmapFactory.decodeFile(path)
            }
            if (custom != null) {
                custom.asImageBitmap() to averageLuminance(custom)
            } else {
                val defaultArt = checkNotNull(
                    BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.card_background,
                    ),
                ) { "R.drawable.card_background missing" }
                null to averageLuminance(defaultArt)
            }
        }
        bitmap = sampled.first
        artLuminance = sampled.second
    }
    val collapsedInk = remember(artLuminance) { collapsedInkFor(artLuminance) }
    val cardHeight by animateDpAsState(
        targetValue = if (opening.opened) {
            Dimens.ProjectCardOpenedHeight
        } else {
            collapsedHeight
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "projectCardHeight",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            // Same lift as MainTile: PanelElevation shadow, no border plate.
            .shadow(elevation = Dimens.PanelElevation, shape = shape, clip = false)
            .graphicsLayer {
                this.shape = shape
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .clip(shape)
            .background(AppColors.SurfaceRaised, shape)
            .then(
                if (!opening.opened) {
                    Modifier.clickable(onClick = opening.onToggle)
                } else {
                    Modifier
                },
            ),
    ) {
        val picture = bitmap
        if (picture != null) {
            Image(
                bitmap = picture,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape),
                contentScale = ContentScale.Crop,
            )
        } else {
            Image(
                painter = painterResource(R.drawable.card_background),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape),
                contentScale = ContentScale.Crop,
            )
        }
        ProjectCardFace(
            card = card,
            opening = opening,
            actions = actions,
            playback = playback,
            collapsedInk = collapsedInk,
        )
    }
}

@Composable
private fun ProjectCardFace(
    card: ShownCard,
    opening: ProjectCardOpening,
    actions: @Composable RowScope.() -> Unit,
    playback: @Composable () -> Unit,
    collapsedInk: CollapsedInk,
) {
    val facePadding = if (opening.opened) Dimens.TileInnerPadding else Dimens.PanelPadding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(facePadding),
        verticalArrangement = Arrangement.spacedBy(if (opening.opened) Dimens.Gap else Dimens.TightGap),
    ) {
        if (opening.opened) {
            OpenedCard(
                card = card,
                opening = opening,
                actions = actions,
                playback = playback,
                ink = collapsedInk,
            )
        } else {
            IdentityPlate(
                card = card,
                onToggle = opening.onToggle,
                onOpen = opening.onOpen,
                actions = actions,
                opened = false,
                ink = collapsedInk,
            )
        }
    }
}

@Composable
private fun OpenedCard(
    card: ShownCard,
    opening: ProjectCardOpening,
    actions: @Composable RowScope.() -> Unit,
    playback: @Composable () -> Unit,
    ink: CollapsedInk,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Dimens.TileInnerPadding),
    ) {
        Box(modifier = Modifier.weight(1f, fill = true).fillMaxWidth()) {
            IdentityPlate(
                card = card,
                onToggle = opening.onToggle,
                onOpen = opening.onOpen,
                actions = actions,
                opened = true,
                ink = ink,
            )
        }
        if (opening.mixAvailable) {
            playback()
        } else {
            UnavailableMixTransport()
        }
    }
}

@Composable
private fun IdentityPlate(
    card: ShownCard,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    opened: Boolean,
    ink: CollapsedInk,
) {
    if (!opened) {
        CollapsedIdentityPlate(card = card, onToggle = onToggle, ink = ink)
        return
    }
    val titleStyle = remember(ink.glow) { CollapsedCardTitle.copy(shadow = ink.glow) }
    val bylineStyle = remember(ink.glow) { CollapsedCardByline.copy(shadow = ink.glow) }
    val descriptionStyle = remember(ink.glow) { CollapsedCardDescription.copy(shadow = ink.glow) }
    val metaStyle = remember(ink.glow) { AppText.TileSubtitle.copy(shadow = ink.glow) }
    val description = card.description
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(
                start = Dimens.Gap + IdentityGlyphStartPad,
                end = Dimens.Gap,
                top = Dimens.Gap,
                bottom = Dimens.Gap,
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(OpenedNameWeight)
                    .clickable(onClick = onToggle),
                verticalArrangement = Arrangement.spacedBy(Dimens.TightGap),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = card.title,
                    style = titleStyle,
                    color = ink.title,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val detail = card.detail
                if (detail != null) {
                    Text(
                        text = detail,
                        style = bylineStyle,
                        color = ink.byline,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                }
            }
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = descriptionStyle,
                    color = ink.description,
                    textAlign = TextAlign.Start,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(OpenedDescriptionWeight)
                        .clickable(onClick = onToggle),
                )
                Spacer(modifier = Modifier.weight(OpenedDescriptionInsetWeight))
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            CardActions(onOpen = onOpen, actions = actions)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .clickable(onClick = onToggle),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
        ) {
            if (card.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
                    verticalArrangement = Arrangement.spacedBy(Dimens.TightGap),
                ) {
                    card.tags.forEach { tag ->
                        Text(
                            text = tag,
                            style = metaStyle,
                            color = ink.byline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            val status = card.status
            if (status != null) {
                Text(
                    text = status,
                    style = metaStyle,
                    color = ink.byline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val progress = card.progress
            if (card.loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = ink.title,
                    trackColor = AppColors.SurfacePanel,
                )
            } else if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = ink.title,
                    trackColor = AppColors.SurfacePanel,
                )
            }
        }
    }
}

@Composable
private fun CollapsedIdentityPlate(
    card: ShownCard,
    onToggle: () -> Unit,
    ink: CollapsedInk,
) {
    val description = card.description
    val titleStyle = remember(ink.glow) { CollapsedCardTitle.copy(shadow = ink.glow) }
    val bylineStyle = remember(ink.glow) { CollapsedCardByline.copy(shadow = ink.glow) }
    val descriptionStyle = remember(ink.glow) { CollapsedCardDescription.copy(shadow = ink.glow) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clickable(onClick = onToggle)
            .padding(
                start = Dimens.Gap + IdentityGlyphStartPad,
                end = Dimens.Gap,
                top = Dimens.Gap,
                bottom = Dimens.Gap,
            ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(CollapsedNameWeight),
            verticalArrangement = Arrangement.spacedBy(Dimens.TightGap),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = card.title,
                style = titleStyle,
                color = ink.title,
                textAlign = TextAlign.Start,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            val detail = card.detail
            if (detail != null) {
                Text(
                    text = detail,
                    style = bylineStyle,
                    color = ink.byline,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            }
        }
        if (description.isNotBlank()) {
            Text(
                text = description,
                style = descriptionStyle,
                color = ink.description,
                textAlign = TextAlign.Start,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(CollapsedDescriptionWeight),
            )
            Spacer(modifier = Modifier.weight(CollapsedDescriptionInsetWeight))
        }
    }
}

@Composable
private fun CardActions(
    onOpen: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.TightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardActionButton(onClick = onOpen, fill = AppColors.SurfaceRaised) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = stringResource(R.string.cd_open_project),
                tint = AppColors.Line,
            )
        }
        actions()
    }
}

@Composable
private fun UnavailableMixTransport() {
    TransportCluster(
        modifier = Modifier.cardTransportChrome(),
        inputLocked = true,
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButton(
                    paint = CardTransportButtonPaint,
                    enabled = false,
                    isActive = false,
                    onClick = {},
                ) { contentColor ->
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
                TransportButton(
                    paint = CardTransportButtonPaint,
                    enabled = false,
                    isActive = false,
                    onClick = {},
                ) { contentColor ->
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.cd_stop),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
                val messageScreen = remember { TransportMessageScreen() }
                messageScreen.Show(
                    message = stringResource(R.string.library_no_mix_yet),
                    visualizing = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        timeline = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(R.string.card_no_mix),
                    style = AppText.TileSubtitle,
                    color = AppColors.iconMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Dimens.Gap),
                )
            }
        },
    )
}

@Composable
fun CardActionButton(
    onClick: () -> Unit,
    fill: Color,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.SmallRadius)
    Box(
        modifier = Modifier
            .size(Dimens.IconTileSize)
            .alpha(if (enabled) 1f else AppOpacity.disabled)
            .transportControlChrome(
                shape = shape,
                fill = fill,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** One translucent chrome fill on opened cards — no inner plate; icons sit on this panel. */
private fun Modifier.cardTransportChrome(): Modifier {
    val shape = RoundedCornerShape(Dimens.TransportPanelRadius)
    return background(AppColors.SurfaceRaised.copy(alpha = CardTransportPanelAlpha), shape)
        .clip(shape)
}

private const val PinArriveMs = 100
/** Single frosted panel fill; timeline/visualizer/icons sit on this only. */
private const val CardTransportPanelAlpha = 0.85f
private const val CollapsedNameWeight = 0.78f
private const val CollapsedDescriptionWeight = 0.9f
private const val CollapsedDescriptionInsetWeight = 0.55f
/** Opened identity: tighter name column, wider description so copy is not clipped. */
private const val OpenedNameWeight = 0.52f
private const val OpenedDescriptionWeight = 1.55f
private const val OpenedDescriptionInsetWeight = 0.08f
private const val CollapsedPendingArtLuminance = 0.5f
private const val CollapsedDarkArtThreshold = 0.48f
private const val GlyphGlowBlur = 18f
/** Clears italic overhang + glow so “от …” is not clipped at the card’s left edge. */
private val IdentityGlyphStartPad = 10.dp
/** Card transport: no resting plate — green only while playing; icons otherwise on panel chrome. */
private val CardTransportButtonPaint = TransportButtonPaint(
    active = AppColors.Green,
    resting = Color.Transparent,
)

private val CollapsedCardTitle = AppText.TileTitle.copy(
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 18.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineBreak = LineBreak.Heading.copy(wordBreak = LineBreak.WordBreak.Phrase),
)

private val CollapsedCardByline = AppText.TileSubtitle.copy(
    fontWeight = FontWeight.Light,
    fontStyle = FontStyle.Italic,
    fontSize = 11.sp,
    lineHeight = 13.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private val CollapsedCardDescription = AppText.TileSubtitle.copy(
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 13.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private data class CollapsedInk(
    val title: Color,
    val byline: Color,
    val description: Color,
    val glow: Shadow,
) {
    companion object {
        val Light = CollapsedInk(
            title = AppColors.Line,
            byline = AppColors.textSecondary,
            description = AppColors.iconMuted,
            glow = Shadow(
                color = Color.White.copy(alpha = 0.95f),
                offset = Offset.Zero,
                blurRadius = GlyphGlowBlur,
            ),
        )
        val Dark = CollapsedInk(
            title = Color.White,
            byline = Color.White.copy(alpha = AppOpacity.emphasis),
            description = Color.White.copy(alpha = 0.92f),
            glow = Shadow(
                color = Color.Black.copy(alpha = 0.88f),
                offset = Offset.Zero,
                blurRadius = GlyphGlowBlur,
            ),
        )
    }
}

private fun collapsedInkFor(luminance: Float): CollapsedInk {
    return if (luminance < CollapsedDarkArtThreshold) {
        CollapsedInk.Dark
    } else {
        CollapsedInk.Light
    }
}

private fun averageLuminance(bitmap: Bitmap): Float {
    val stepX = max(1, bitmap.width / 16)
    val stepY = max(1, bitmap.height / 16)
    var sum = 0.0
    var count = 0
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xff
            val g = (pixel shr 8) and 0xff
            val b = pixel and 0xff
            sum += (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
            count += 1
            x += stepX
        }
        y += stepY
    }
    return (sum / count).toFloat()
}

data class ShownCard(
    val title: String,
    val tags: List<String>,
    val imagePath: String?,
    val status: String? = null,
    val progress: Float? = null,
    val detail: String? = null,
    val description: String = "",
    val loading: Boolean = false,
)

@Composable
fun LibraryCardPlayback(
    playing: Boolean,
    positionMs: Int,
    durationMs: Int,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onScrubStarted: () -> Unit,
    onSeek: (Int) -> Unit,
    message: String? = null,
) {
    CardPlaybackStrip(
        playing = playing,
        positionMs = positionMs,
        durationMs = durationMs,
        onPlay = onPlay,
        onStop = onStop,
        onScrubStarted = onScrubStarted,
        onSeek = onSeek,
        message = message,
    )
}

@Composable
fun CommunityCardPlayback(
    playing: Boolean,
    positionMs: Int,
    durationMs: Int,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onScrubStarted: () -> Unit,
    onSeek: (Int) -> Unit,
    message: String? = null,
) {
    CardPlaybackStrip(
        playing = playing,
        positionMs = positionMs,
        durationMs = durationMs,
        onPlay = onPlay,
        onStop = onStop,
        onScrubStarted = onScrubStarted,
        onSeek = onSeek,
        message = message,
    )
}

@Composable
private fun CardPlaybackStrip(
    playing: Boolean,
    positionMs: Int,
    durationMs: Int,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onScrubStarted: (() -> Unit)?,
    onSeek: (Int) -> Unit,
    message: String?,
) {
    var dragging by remember { mutableStateOf(false) }
    var heldMs by remember { mutableStateOf<Int?>(null) }
    var pinnedMs by remember { mutableStateOf<Int?>(null) }
    val finger = heldMs
    val pin = pinnedMs
    val shownPositionMs = when {
        finger != null && durationMs > 0 -> finger.coerceIn(0, durationMs)
        pin != null -> pin.coerceIn(0, durationMs)
        else -> positionMs
    }
    LaunchedEffect(dragging, durationMs, positionMs, pinnedMs) {
        if (durationMs <= 0) {
            dragging = false
            heldMs = null
            pinnedMs = null
            return@LaunchedEffect
        }
        if (dragging) return@LaunchedEffect
        val marked = pinnedMs ?: return@LaunchedEffect
        val distance = if (positionMs >= marked) positionMs - marked else marked - positionMs
        if (distance <= PinArriveMs) {
            pinnedMs = null
            heldMs = null
        }
    }
    TransportCluster(
        modifier = Modifier.cardTransportChrome(),
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButton(
                    paint = CardTransportButtonPaint,
                    enabled = true,
                    isActive = playing,
                    onClick = onPlay,
                ) { contentColor ->
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
                TransportButton(
                    paint = CardTransportButtonPaint,
                    enabled = true,
                    isActive = false,
                    onClick = onStop,
                ) { contentColor ->
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = stringResource(R.string.cd_stop),
                        tint = contentColor,
                        modifier = Modifier.size(Dimens.TransportIconSize),
                    )
                }
                val messageScreen = remember { TransportMessageScreen() }
                messageScreen.Show(
                    message = message,
                    visualizing = playing,
                    positionMs = shownPositionMs.toLong(),
                    durationMs = durationMs.toLong(),
                    modifier = Modifier.weight(1f),
                )
            }
        },
        timeline = {
            MixTransportTimeline(
            playheadPositionMs = shownPositionMs.toLong(),
            timelineDurationMs = durationMs.toLong(),
            gestures = MixTimelineGestures(
                onStarted = {
                    if (!dragging) {
                        pinnedMs = null
                        onScrubStarted?.invoke()
                    }
                    dragging = true
                },
                onCancelled = {
                    dragging = false
                    heldMs = null
                },
                onPreview = { next -> heldMs = next.toInt() },
                onCommit = { next ->
                    dragging = false
                    heldMs = null
                    if (durationMs > 0) {
                        val target = next.toInt().coerceIn(0, durationMs)
                        pinnedMs = target
                        onSeek(target)
                    }
                },
            ),
            inputLocked = durationMs <= 0,
            modifier = Modifier.fillMaxSize(),
        )
        },
    )
}
