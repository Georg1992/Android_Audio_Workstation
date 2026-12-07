package com.georgv.audioworkstation.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.georgv.audioworkstation.R
import com.georgv.audioworkstation.core.ui.ScreenState
import com.georgv.audioworkstation.data.db.entities.SyncStatus
import com.georgv.audioworkstation.core.ui.isContentEmpty
import com.georgv.audioworkstation.core.ui.resolve
import com.georgv.audioworkstation.ui.components.AppLocaleScope
import com.georgv.audioworkstation.ui.components.CardActionButton
import com.georgv.audioworkstation.ui.components.LibraryCardPlayback
import com.georgv.audioworkstation.ui.components.ProjectCard
import com.georgv.audioworkstation.ui.components.ProjectCardOpening
import com.georgv.audioworkstation.ui.components.ScreenScaffold
import com.georgv.audioworkstation.ui.components.ShownCard
import com.georgv.audioworkstation.ui.components.TopToolbarPanel
import com.georgv.audioworkstation.ui.components.rememberAppLocaleScope
import com.georgv.audioworkstation.ui.components.warmLoadingBoxAsset
import com.georgv.audioworkstation.ui.layout.collapsedProjectCardHeight
import com.georgv.audioworkstation.ui.navigation.NavTransitionDiagnostics
import com.georgv.audioworkstation.online.share.cardTagList
import com.georgv.audioworkstation.ui.playback.CardTransport
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppText
import com.georgv.audioworkstation.ui.theme.Dimens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onBack: () -> Unit,
    onOpenProject: (String) -> Unit,
    onCustomize: (String) -> Unit,
    vm: LibraryViewModel = hiltViewModel(),
    preview: LibraryPreviewViewModel = hiltViewModel(),
    share: LibraryShareViewModel = hiltViewModel(),
) {
    NavTransitionDiagnostics.MonitorDestinationLifecycle("library")

    val state by vm.uiState.collectAsStateWithLifecycle()
    val transport by preview.transport.collectAsStateWithLifecycle()
    val shareEnabled by share.shareEnabled.collectAsStateWithLifecycle()
    val sharingProjectIds by share.sharingProjectIds.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        warmLoadingBoxAsset(context)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDeleteProject by remember { mutableStateOf<LibraryProjectItem?>(null) }
    var pendingShare by remember { mutableStateOf<PendingShare?>(null) }
    var openedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val locale = rememberAppLocaleScope()

    LaunchedEffect(vm, preview, share) {
        launch { vm.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
        launch { preview.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
        launch { share.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
    }

    ScreenScaffold(
        title = stringResource(R.string.screen_library),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Bg)
                .padding(padding)
        ) {
            TopToolbarPanel()

            LibraryProjectContent(
                state = state,
                transport = transport,
                handlers = LibraryRowHandlers(
                    openedProjectId = openedProjectId,
                    onToggleCard = { projectId ->
                        openedProjectId = if (openedProjectId == projectId) null else projectId
                    },
                    onPlay = preview::play,
                    onStop = preview::stop,
                    onScrubStarted = preview::hold,
                    onSeek = preview::seek,
                    onOpen = { projectId ->
                        scope.launch {
                            vm.warmUpProject(projectId)
                            delay(LibraryProjectOpenWarmupMs)
                            onOpenProject(projectId)
                        }
                    },
                    onDelete = { pendingDeleteProject = it },
                    onCustomize = onCustomize,
                    onShare = { item ->
                        pendingShare = if (item.project.syncStatus == SyncStatus.SYNCED) {
                            PendingShare.Stop(item.project.id)
                        } else {
                            PendingShare.Start(item.project.id)
                        }
                    },
                    shareEnabled = shareEnabled,
                    sharingProjectIds = sharingProjectIds,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        pendingDeleteProject?.let { item ->
            val project = item.project
            AlertDialog(
                onDismissRequest = { pendingDeleteProject = null },
                containerColor = AppColors.SurfaceRaised,
                tonalElevation = 0.dp,
                title = {
                    locale.Provide {
                        Text(
                            text = stringResource(R.string.library_delete_project_title),
                            style = AppText.TileTitle,
                            color = AppColors.Line
                        )
                    }
                },
                text = {
                    locale.Provide {
                        Text(
                            text = stringResource(
                                R.string.library_delete_project_message,
                                project.name?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.library_untitled_project)
                            ),
                            style = AppText.TileSubtitle,
                            color = AppColors.Line
                        )
                    }
                },
                dismissButton = {
                    locale.Provide {
                        TextButton(onClick = { pendingDeleteProject = null }) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                style = AppText.TileSubtitle,
                                color = AppColors.Line
                            )
                        }
                    }
                },
                confirmButton = {
                    locale.Provide {
                        TextButton(
                            onClick = {
                                vm.deleteProject(project.id)
                                pendingDeleteProject = null
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.action_delete),
                                style = AppText.TileSubtitle,
                                color = AppColors.Line
                            )
                        }
                    }
                }
            )
        }

        pendingShare?.let { pending ->
            ShareConfirmDialog(
                pending = pending,
                locale = locale,
                onDismiss = { pendingShare = null },
                onConfirm = {
                    when (pending) {
                        is PendingShare.Start -> share.shareProject(pending.projectId)
                        is PendingShare.Stop -> share.unshareProject(pending.projectId)
                    }
                    pendingShare = null
                },
            )
        }
    }
}

private sealed interface PendingShare {
    val projectId: String

    data class Start(override val projectId: String) : PendingShare

    data class Stop(override val projectId: String) : PendingShare
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareConfirmDialog(
    pending: PendingShare,
    locale: AppLocaleScope,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val title = when (pending) {
        is PendingShare.Start -> R.string.library_share_project_title
        is PendingShare.Stop -> R.string.library_unshare_project_title
    }
    val message = when (pending) {
        is PendingShare.Start -> R.string.library_share_project_message
        is PendingShare.Stop -> R.string.library_unshare_project_message
    }
    val confirm = when (pending) {
        is PendingShare.Start -> R.string.action_share
        is PendingShare.Stop -> R.string.action_stop_sharing
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.SurfaceRaised,
        tonalElevation = 0.dp,
        title = {
            locale.Provide {
                Text(
                    text = stringResource(title),
                    style = AppText.TileTitle,
                    color = AppColors.Line,
                )
            }
        },
        text = {
            locale.Provide {
                Text(
                    text = stringResource(message),
                    style = AppText.TileSubtitle,
                    color = AppColors.Line,
                )
            }
        },
        dismissButton = {
            locale.Provide {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = AppText.TileSubtitle,
                        color = AppColors.Line,
                    )
                }
            }
        },
        confirmButton = {
            locale.Provide {
                TextButton(onClick = onConfirm) {
                    Text(
                        text = stringResource(confirm),
                        style = AppText.TileSubtitle,
                        color = AppColors.Line,
                    )
                }
            }
        },
    )
}

private data class LibraryRowHandlers(
    val openedProjectId: String?,
    val onToggleCard: (String) -> Unit,
    val onPlay: (LibraryProjectItem) -> Unit,
    val onStop: () -> Unit,
    val onScrubStarted: () -> Unit,
    val onSeek: (Int) -> Unit,
    val onOpen: (String) -> Unit,
    val onDelete: (LibraryProjectItem) -> Unit,
    val onCustomize: (String) -> Unit,
    val onShare: (LibraryProjectItem) -> Unit,
    val shareEnabled: Boolean,
    val sharingProjectIds: Set<String>,
)

@Composable
private fun LibraryProjectContent(
    state: ScreenState<LibraryContent>,
    transport: CardTransport,
    handlers: LibraryRowHandlers,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.availability, state.content.projects.size) {
        LibraryDiagnostics.logRendered(state)
    }

    when {
        state.isInitialLoad -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(Dimens.ScreenContentPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.library_loading_state),
                    style = AppText.TileSubtitle,
                    color = AppColors.iconMuted,
                )
            }
        }

        state.isContentEmpty { it.projects.isEmpty() } -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(Dimens.ScreenContentPadding)
            ) {
                Text(
                    text = stringResource(R.string.library_empty_state),
                    style = AppText.TileSubtitle,
                    color = AppColors.Line
                )
            }
        }

        else -> {
            val projects = state.content.projects
            LaunchedEffect(projects.size) {
                NavTransitionDiagnostics.logHeavyContentRendered("library", projects.size)
            }
            BoxWithConstraints(
                modifier = modifier
                    .fillMaxSize()
                    .padding(Dimens.ScreenContentPadding),
            ) {
                val density = LocalDensity.current
                val listViewportH =
                    remember(constraints.maxHeight, density) {
                        with(density) { constraints.maxHeight.toDp() }
                    }
                val collapsedHeight =
                    remember(listViewportH) {
                        collapsedProjectCardHeight(
                            listViewportHeight = listViewportH,
                            itemSpacing = Dimens.Gap,
                        )
                    }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
                ) {
                itemsIndexed(projects, key = { _, item -> item.project.id }) { _, item ->
                    val active = transport.projectId == item.project.id
                    val mixing = item.mixdown.isMixing
                    val title = item.project.name?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.library_untitled_project)
                    ProjectCard(
                        card = ShownCard(
                            title = title,
                            tags = cardTagList(item.project.cardTags),
                            imagePath = item.project.cardImagePath,
                            status = if (mixing) {
                                stringResource(
                                    R.string.library_mixing_progress_percent,
                                    (item.mixdown.progress * 100f).roundToInt(),
                                )
                            } else {
                                null
                            },
                            progress = if (mixing) item.mixdown.progress else null,
                            description = item.project.cardDescription,
                        ),
                        opening = ProjectCardOpening(
                            opened = handlers.openedProjectId == item.project.id,
                            mixAvailable = item.mixdown.hasMixPreview,
                            onToggle = { handlers.onToggleCard(item.project.id) },
                            onOpen = { handlers.onOpen(item.project.id) },
                        ),
                        collapsedHeight = collapsedHeight,
                        actions = {
                            if (handlers.shareEnabled) {
                                val sharing = item.project.id in handlers.sharingProjectIds
                                val shared = item.project.syncStatus == SyncStatus.SYNCED
                                val tint = AppColors.Line
                                val description = stringResource(
                                    if (shared) R.string.cd_unshare_project else R.string.cd_share_project,
                                )
                                CardActionButton(
                                    onClick = { handlers.onShare(item) },
                                    fill = if (shared) AppColors.Green else AppColors.SurfaceRaised,
                                    enabled = !sharing,
                                ) {
                                    if (sharing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(Dimens.TransportIconSize),
                                            color = tint,
                                            strokeWidth = Dimens.TrackActionLedSize,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = description,
                                            tint = tint,
                                        )
                                    }
                                }
                            }
                            CardActionButton(
                                onClick = { handlers.onCustomize(item.project.id) },
                                fill = AppColors.SurfaceRaised,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = stringResource(R.string.cd_customize_card),
                                    tint = AppColors.Line,
                                )
                            }
                            CardActionButton(
                                onClick = { handlers.onDelete(item) },
                                fill = AppColors.SurfaceRaised,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = AppColors.Line,
                                )
                            }
                        },
                        playback = {
                            LibraryCardPlayback(
                                playing = item.isPreviewPlaying,
                                positionMs = if (active) transport.positionMs else 0,
                                durationMs = if (active) transport.durationMs else 0,
                                onPlay = { handlers.onPlay(item) },
                                onStop = handlers.onStop,
                                onScrubStarted = handlers.onScrubStarted,
                                onSeek = handlers.onSeek,
                                message = if (mixing) {
                                    stringResource(
                                        R.string.library_mixing_progress_percent,
                                        (item.mixdown.progress * 100f).roundToInt(),
                                    )
                                } else {
                                    null
                                },
                            )
                        },
                    )
                }
                }
            }
        }
    }
}

/** Brief warm-up before Library → Project so the tap ripple renders before navigation. */
private const val LibraryProjectOpenWarmupMs = 70L
