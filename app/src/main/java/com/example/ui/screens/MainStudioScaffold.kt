package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.auth.signOut
import com.example.data.UiState
import com.example.ui.StudioViewModel
import kotlinx.coroutines.launch

private enum class StudioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    PINBOARD(R.string.nav_inspire, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_tab_pinboard"),
    CREATE(R.string.nav_create, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_create"),
    AR_STUDIO(R.string.nav_ar, Icons.Rounded.ViewInAr, Icons.Outlined.ViewInAr, "nav_tab_ar"),
    STRATEGY(R.string.nav_strategy, Icons.Rounded.TrendingUp, Icons.Outlined.TrendingUp, "nav_tab_strategy")
}

@Composable
fun MainStudioScaffold(
    currentUserId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val studioViewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = StudioViewModel.provideFactory(currentUserId)
    )

    val projectsState by studioViewModel.projectsState.collectAsStateWithLifecycle()
    val profile by studioViewModel.profileState.collectAsStateWithLifecycle()
    val draft by studioViewModel.draft.collectAsStateWithLifecycle()
    val blueprintGenState by studioViewModel.blueprintGenState.collectAsStateWithLifecycle()
    val stepImages by studioViewModel.stepImages.collectAsStateWithLifecycle()
    val snackbarMessage by studioViewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(StudioTab.PINBOARD) }
    var openProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var arActiveProjectId by rememberSaveable { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            studioViewModel.consumeSnackbar()
        }
    }

    val projectsList = (projectsState as? UiState.Success)?.data.orEmpty()
    val openProject = remember(projectsList, openProjectId) {
        projectsList.firstOrNull { it.id == openProjectId }
    }

    if (openProject != null) {
        ProjectDetailScreen(
            project = openProject,
            cityOrRegion = profile.cityOrRegion,
            stepImages = stepImages,
            onBack = { openProjectId = null },
            onToggleMaterial = { idx -> studioViewModel.toggleMaterialAcquired(openProject, idx) },
            onToggleStep = { idx -> studioViewModel.toggleStepDone(openProject, idx) },
            onUpdateStatus = { st -> studioViewModel.updateProjectStatus(openProject.id, st) },
            onGenerateStepVisual = { step -> studioViewModel.generateStepReferenceImage(openProject, step) },
            onOpenInAr = {
                arActiveProjectId = openProject.id
                openProjectId = null
                currentTab = StudioTab.AR_STUDIO
            },
            onDeleteProject = {
                studioViewModel.deleteProject(openProject.id) {
                    openProjectId = null
                }
            },
            onNotify = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        StudioTab.PINBOARD -> PinboardScreen(
                            projectsState = projectsState,
                            makerName = profile.makerCharacterName,
                            onOpenProject = { id -> openProjectId = id },
                            onTogglePin = { proj -> studioViewModel.togglePin(proj) },
                            onStartFromIdea = { starter ->
                                studioViewModel.applyStarterIdea(starter)
                                currentTab = StudioTab.CREATE
                            },
                            onOpenCreateLab = { currentTab = StudioTab.CREATE }
                        )
                        StudioTab.CREATE -> CreateLabScreen(
                            draft = draft,
                            genState = blueprintGenState,
                            onUpdateDraft = studioViewModel::updateDraft,
                            onGenerateBlueprint = studioViewModel::generateAndSaveBlueprint,
                            onBlueprintReady = { newProjectId ->
                                studioViewModel.resetBlueprintGenState()
                                openProjectId = newProjectId
                            }
                        )
                        StudioTab.AR_STUDIO -> ArStudioScreen(
                            projects = projectsList,
                            activeProjectId = arActiveProjectId,
                            stepImages = stepImages,
                            onSelectProject = { id -> arActiveProjectId = id },
                            onOpenCreateLab = { currentTab = StudioTab.CREATE }
                        )
                        StudioTab.STRATEGY -> StrategyAndProfileScreen(
                            profile = profile,
                            projects = projectsList,
                            onSaveProfile = studioViewModel::saveUserProfile,
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
