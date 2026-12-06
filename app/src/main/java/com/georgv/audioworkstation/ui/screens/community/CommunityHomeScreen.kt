package com.georgv.audioworkstation.ui.screens.community

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.georgv.audioworkstation.R
import com.georgv.audioworkstation.core.ui.resolve
import com.georgv.audioworkstation.ui.components.CommunityCardPlayback
import com.georgv.audioworkstation.ui.components.ProjectCard
import com.georgv.audioworkstation.ui.components.ProjectCardOpening
import com.georgv.audioworkstation.ui.components.ScreenScaffold
import com.georgv.audioworkstation.ui.components.ShownCard
import com.georgv.audioworkstation.ui.layout.collapsedProjectCardHeight
import com.georgv.audioworkstation.ui.theme.AppColors
import com.georgv.audioworkstation.ui.theme.AppText
import com.georgv.audioworkstation.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityHomeScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    onOpenProject: (String) -> Unit,
    vm: CommunityHomeViewModel = hiltViewModel(),
    playback: CommunityCardPlaybackViewModel = hiltViewModel(),
    images: CommunityCardImageViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val transport by playback.transport.collectAsStateWithLifecycle()
    val imagePaths by images.imagePaths.collectAsStateWithLifecycle()
    val loadingProjectId by playback.loadingProjectId.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var openedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val place = communityDestination(state.sessionKnown, state.email != null)

    LaunchedEffect(vm, playback, images) {
        launch { vm.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
        launch { playback.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
        launch { images.userMessages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) } }
    }

    LaunchedEffect(vm) {
        vm.openProject.collect { projectId -> onOpenProject(projectId) }
    }

    LaunchedEffect(Unit) {
        vm.reload()
    }

    LaunchedEffect(place) {
        if (place == CommunityDestination.SignIn) onSignedOut()
    }

    ScreenScaffold(
        title = stringResource(R.string.screen_community),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Bg)
                .padding(padding)
                .padding(Dimens.ScreenContentPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
        ) {
            if (state.email != null && state.name != null) {
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                    if (state.preparing && state.projects.isEmpty()) {
                        Text(
                            text = stringResource(R.string.community_mix_loading),
                            style = AppText.TileSubtitle,
                            color = AppColors.iconMuted,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
                    ) {
                        items(state.projects, key = { project -> project.id }) { project ->
                            val hash = project.imageHash
                            LaunchedEffect(hash) {
                                if (hash != null) images.loadImage(project.id, hash)
                            }
                            val active = transport.projectId == project.id
                            val title = project.title.ifBlank {
                                stringResource(R.string.library_untitled_project)
                            }
                            val loading = loadingProjectId == project.id
                            ProjectCard(
                                card = ShownCard(
                                    title = title,
                                    detail = stringResource(R.string.community_project_by, project.ownerName),
                                    status = if (loading) stringResource(R.string.community_mix_loading) else null,
                                    loading = loading,
                                    tags = project.tags,
                                    imagePath = hash?.let { imagePaths[it] },
                                    description = project.description,
                                ),
                                opening = ProjectCardOpening(
                                    opened = openedProjectId == project.id,
                                    mixAvailable = true,
                                    onToggle = {
                                        openedProjectId = if (openedProjectId == project.id) null else project.id
                                    },
                                    onOpen = { vm.open(project.id) },
                                ),
                                collapsedHeight = collapsedHeight,
                                actions = {},
                                playback = {
                                    CommunityCardPlayback(
                                        playing = active && transport.playing,
                                        positionMs = if (active) transport.positionMs else 0,
                                        durationMs = if (active) transport.durationMs else 0,
                                        onPlay = { playback.play(project.id) },
                                        onStop = playback::stop,
                                        onScrubStarted = playback::hold,
                                        onSeek = playback::seek,
                                        message = if (loading) {
                                            stringResource(R.string.community_mix_loading)
                                        } else {
                                            null
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
                CommunityAction(
                    text = stringResource(R.string.community_sign_out),
                    fillColor = AppColors.SurfacePressed,
                    enabled = !state.busy,
                    onClick = vm::signOut,
                )
            }
        }
    }
}
