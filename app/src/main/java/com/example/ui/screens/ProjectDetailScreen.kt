package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CraftProject
import com.example.data.CraftStep
import com.example.data.ImageGenUiState
import com.example.data.MaterialItem
import com.example.data.ProjectStatus
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun ProjectDetailScreen(
    project: CraftProject,
    cityOrRegion: String,
    stepImages: Map<String, ImageGenUiState>,
    onBack: () -> Unit,
    onToggleMaterial: (Int) -> Unit,
    onToggleStep: (Int) -> Unit,
    onUpdateStatus: (ProjectStatus) -> Unit,
    onGenerateStepVisual: (CraftStep) -> Unit,
    onOpenInAr: () -> Unit,
    onDeleteProject: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Competence", "Free & Local", "Video Steps", "Sell & Viral")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("project_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(id = R.string.cd_back)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                Text(
                    text = "${project.aestheticStyle} • ${project.craftModeEnum.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onOpenInAr,
                modifier = Modifier.testTag("project_open_ar_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewInAr,
                    contentDescription = "Preview in AR Studio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = { shareVideoScript(context, project) },
                modifier = Modifier.testTag("project_share_script_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.cd_share_script)
                )
            }
            IconButton(
                onClick = onDeleteProject,
                modifier = Modifier.testTag("project_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete blueprint",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("detail_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> CompetenceOverviewTab(
                project = project,
                onUpdateStatus = onUpdateStatus,
                onOpenInAr = onOpenInAr,
                onJumpToVideo = { selectedTab = 2 }
            )
            1 -> MaterialsAndLocalTab(
                materials = project.materials,
                cityOrRegion = cityOrRegion,
                onToggleMaterial = onToggleMaterial,
                onSearchLocalMaps = { query -> openLocalMapSearch(context, query, cityOrRegion) },
                onSearchFreeSources = { item -> openFreeSourceWebSearch(context, item) }
            )
            2 -> CharacterVideoStepsTab(
                project = project,
                stepImages = stepImages,
                onToggleStep = onToggleStep,
                onGenerateStepVisual = onGenerateStepVisual,
                onShareScript = { shareVideoScript(context, project) }
            )
            3 -> ViralAndMarketplaceTab(
                project = project,
                onCopyText = { label, text ->
                    copyToClipboard(context, label, text)
                    onNotify("$label copied to clipboard")
                },
                onOpenMarketplace = { market -> openMarketplaceSearch(context, market, project.title) },
                onShareScript = { shareVideoScript(context, project) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompetenceOverviewTab(
    project: CraftProject,
    onUpdateStatus: (ProjectStatus) -> Unit,
    onOpenInAr: () -> Unit,
    onJumpToVideo: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXT-PROJECT COMPETENCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${project.competenceScore}/100 Suitability",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "Est. +$${project.estimatedProfitUsd.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (project.competenceScore / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Text(
                        text = project.competenceSummary.ifBlank {
                            "Strong upcycling suitability with repeatable craft value."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "STARTING OBJECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = project.sourceItem,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Maker Character: ${project.makerCharacterName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onJumpToVideo,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Storyboard")
                        }
                        FilledTonalButton(
                            onClick = onOpenInAr,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live AR")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "WORKFLOW STAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProjectStatus.entries.forEach { st ->
                            AssistChip(
                                onClick = { onUpdateStatus(st) },
                                label = {
                                    Text(
                                        text = if (project.statusEnum == st) "✓ ${st.label}" else st.label,
                                        fontWeight = if (project.statusEnum == st) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialsAndLocalTab(
    materials: List<MaterialItem>,
    cityOrRegion: String,
    onToggleMaterial: (Int) -> Unit,
    onSearchLocalMaps: (String) -> Unit,
    onSearchFreeSources: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Free Salvage & Local Hardware Sourcing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (cityOrRegion.isNotBlank()) "Local Maps scoped near $cityOrRegion"
                            else "Tap 'Buy Local' to locate nearby hardware & craft stores on Maps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        itemsIndexed(materials) { index, mat ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = mat.acquired,
                            onCheckedChange = { onToggleMaterial(index) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mat.name,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (mat.acquired) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${mat.quantity} • Est. $${String.format(Locale.US, "%.2f", mat.estimatedCostUsd)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Free / Salvage Tip Highlight
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Free / Salvage Tip: ${mat.freeSourceTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSearchLocalMaps(mat.localStoreQuery.ifBlank { mat.name }) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Buy Local", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSearchFreeSources(mat.name) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Find Free", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterVideoStepsTab(
    project: CraftProject,
    stepImages: Map<String, ImageGenUiState>,
    onToggleStep: (Int) -> Unit,
    onGenerateStepVisual: (CraftStep) -> Unit,
    onShareScript: () -> Unit
) {
    var activeStageIndex by remember(project.id) { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }

    val safeSteps = project.steps
    LaunchedEffect(isPlaying, activeStageIndex, safeSteps.size) {
        if (isPlaying && safeSteps.isNotEmpty()) {
            delay(3800L)
            activeStageIndex = (activeStageIndex + 1) % safeSteps.size
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Interactive Maker Character Video Storyboard Player (with burned-in step captions)
        if (safeSteps.isNotEmpty()) {
            val currentStep = safeSteps[activeStageIndex.coerceIn(0, safeSteps.lastIndex)]
            val imageState = stepImages["${project.id}_${currentStep.stepNumber}"] ?: ImageGenUiState.Idle

            item {
                Surface(
                    color = Color(0xFF1A1614),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        ) {
                            AnimatedContent(
                                targetState = imageState,
                                label = "storyboard_frame"
                            ) { state ->
                                when (state) {
                                    is ImageGenUiState.Success -> {
                                        Image(
                                            bitmap = state.bitmap.asImageBitmap(),
                                            contentDescription = "Stage ${currentStep.stepNumber} AI reference scene",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_studio_hero_1796297853354),
                                            contentDescription = "Workshop stage preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.45f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                            )

                            // Top progress segments (Reels / Idea Pin style)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                safeSteps.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx <= activeStageIndex) Color(0xFFEBC065)
                                                else Color.White.copy(alpha = 0.3f)
                                            )
                                    )
                                }
                            }

                            // Maker Host Avatar + Character Action Badge
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 12.dp, top = 22.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_maker_avatar_1796297855368),
                                    contentDescription = project.makerCharacterName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Color(0xFFEBC065), CircleShape)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${project.makerCharacterName} • Stage ${currentStep.stepNumber}/${safeSteps.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Loading shimmer / status when Nano Banana is generating
                            if (imageState is ImageGenUiState.Loading) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color(0xFFEBC065),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Rendering maker scene (30–60s)…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Burned-In Video Overlay Step Caption (Start -> End Explanation)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = Color(0xFFC85A32),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = currentStep.videoOverlayCaption.ifBlank {
                                            "STEP ${currentStep.stepNumber}: ${currentStep.title}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = currentStep.characterAction.ifBlank { currentStep.instruction },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.94f),
                                    maxLines = 2
                                )
                            }
                        }

                        // Storyboard Playback Controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        isPlaying = false
                                        activeStageIndex = if (activeStageIndex > 0) activeStageIndex - 1 else safeSteps.lastIndex
                                    }
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous stage", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { isPlaying = !isPlaying },
                                    modifier = Modifier.testTag("storyboard_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause storyboard" else "Play storyboard",
                                        tint = Color(0xFFEBC065)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isPlaying = false
                                        activeStageIndex = (activeStageIndex + 1) % safeSteps.size
                                    }
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next stage", tint = Color.White)
                                }
                            }

                            FilledTonalButton(
                                onClick = { onGenerateStepVisual(currentStep) },
                                enabled = imageState !is ImageGenUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("generate_stage_visual_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (imageState is ImageGenUiState.Success) "Regenerate Scene" else "Render AI Scene",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (imageState is ImageGenUiState.Error) {
                            Text(
                                text = "Visual Error: ${imageState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF2B8B5),
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ALL BUILD STAGES (${project.completedStepsCount}/${safeSteps.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AssistChip(
                    onClick = onShareScript,
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Export Script") }
                )
            }
        }

        itemsIndexed(safeSteps) { index, step ->
            val key = "${project.id}_${step.stepNumber}"
            val stImg = stepImages[key] ?: ImageGenUiState.Idle

            Surface(
                color = if (index == activeStageIndex) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                onClick = { activeStageIndex = index },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = { onToggleStep(index) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (step.done) "Mark stage incomplete" else "Mark stage complete",
                                tint = if (step.done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stage ${step.stepNumber}: ${step.title}",
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "Video Caption: \"${step.videoOverlayCaption}\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = step.instruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Host (${project.makerCharacterName}): ${step.characterAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AR Cue: ${step.arMarkerHint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                activeStageIndex = index
                                onGenerateStepVisual(step)
                            },
                            enabled = stImg !is ImageGenUiState.Loading,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = when (stImg) {
                                    is ImageGenUiState.Loading -> "Rendering…"
                                    is ImageGenUiState.Success -> "View Visual"
                                    else -> "AI Visual"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ViralAndMarketplaceTab(
    project: CraftProject,
    onCopyText: (String, String) -> Unit,
    onOpenMarketplace: (String) -> Unit,
    onShareScript: () -> Unit
) {
    val vs = project.viralStrategy

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Revenue & Viral Score Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "ESTIMATED PROFIT / UNIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.0f", project.estimatedProfitUsd)}",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Sell $${vs.suggestedPriceUsd.toInt()} • Cost $${vs.estimatedMaterialCostUsd.toInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${vs.viralScore}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "VIRAL SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Viral Hook & Caption Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "3-SECOND VIRAL HOOK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { onCopyText("Viral hook", vs.hookLine) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy viral hook", modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "\"${vs.hookLine}\"",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Video Title: ${vs.videoTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = vs.captionTemplate,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (vs.hashtags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            vs.hashtags.forEach { tag ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = onShareScript,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share Complete Viral Video Package")
                    }
                }
            }
        }

        // Target Audience & Best Marketplaces
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Eager Buyer Audience & Marketplaces",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = vs.targetAudience,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vs.bestMarketplaces.forEach { marketplace ->
                            FilledTonalButton(
                                onClick = { onOpenMarketplace(marketplace) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(marketplace)
                            }
                        }
                    }
                }
            }
        }

        // Content Strategy Pillars
        if (vs.contentPillars.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "VIRAL EDITING PILLARS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        vs.contentPillars.forEachIndexed { i, pillar ->
                            Text(
                                text = "${i + 1}. $pillar",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openLocalMapSearch(context: Context, query: String, cityOrRegion: String) {
    val fullQuery = if (cityOrRegion.isNotBlank()) "$query near $cityOrRegion" else query
    val uri = Uri.parse("geo:0,0?q=${Uri.encode(fullQuery)}")
    val mapIntent = Intent(Intent.ACTION_VIEW, uri)
    try {
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(fullQuery)}")
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }
}

private fun openFreeSourceWebSearch(context: Context, materialName: String) {
    val q = "free salvaged $materialName Buy Nothing OR Freecycle OR Craigslist free"
    val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(q)}")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

private fun openMarketplaceSearch(context: Context, marketplace: String, title: String) {
    val encoded = Uri.encode(title)
    val url = when {
        marketplace.contains("etsy", ignoreCase = true) -> "https://www.etsy.com/search?q=$encoded"
        marketplace.contains("pinterest", ignoreCase = true) -> "https://www.pinterest.com/search/pins/?q=$encoded"
        marketplace.contains("depop", ignoreCase = true) -> "https://www.depop.com/search/?q=$encoded"
        else -> "https://www.google.com/search?q=${Uri.encode("sell $title on $marketplace")}"
    }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareVideoScript(context: Context, project: CraftProject) {
    val stepsText = project.steps.joinToString("\n\n") { step ->
        "STAGE ${step.stepNumber}: ${step.title}\n" +
            "On-Screen Caption: ${step.videoOverlayCaption}\n" +
            "${project.makerCharacterName} Action: ${step.characterAction}\n" +
            "How-To: ${step.instruction}"
    }
    val fullScript = """
        |${project.title} (${project.aestheticStyle})
        |3s Hook: ${project.viralStrategy.hookLine}
        |Video Title: ${project.viralStrategy.videoTitle}
        |
        |$stepsText
        |
        |Caption: ${project.viralStrategy.captionTemplate}
        |Hashtags: ${project.viralStrategy.hashtags.joinToString(" ")}
        |Target Price: $${project.viralStrategy.suggestedPriceUsd.toInt()} | Marketplaces: ${project.viralStrategy.bestMarketplaces.joinToString(", ")}
    """.trimMargin()

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, project.viralStrategy.videoTitle.ifBlank { project.title })
        putExtra(Intent.EXTRA_TEXT, fullScript)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Share Viral Maker Script"))
    }
}
