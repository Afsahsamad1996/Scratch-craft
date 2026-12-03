package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.CraftProject
import com.example.data.ImageGenUiState
import kotlin.math.roundToInt

private enum class ArFinishTint(val label: String, val color: Color) {
    TERRACOTTA("Terracotta Matte", Color(0xFFC85A32)),
    SAGE("Sage Ceramic", Color(0xFF3D6B59)),
    BRASS("Brushed Brass", Color(0xFFD99B26)),
    LINEN("Warm Alabaster", Color(0xFFF5EFE6)),
    NONE("Clear Grid", Color.Transparent)
}

@Composable
fun ArStudioScreen(
    projects: List<CraftProject>,
    activeProjectId: String?,
    stepImages: Map<String, ImageGenUiState>,
    onSelectProject: (String) -> Unit,
    onOpenCreateLab: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val activeProject = remember(projects, activeProjectId) {
        projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
    }

    var selectedStepIndex by remember(activeProject?.id) { mutableIntStateOf(0) }
    var selectedTint by remember { mutableStateOf(ArFinishTint.BRASS) }
    var overlayOpacity by remember { mutableFloatStateOf(0.55f) }
    var overlayScale by remember { mutableFloatStateOf(1.0f) }
    var showGrid by remember { mutableStateOf(true) }
    var useLiveCamera by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val currentStep = activeProject?.steps?.getOrNull(selectedStepIndex)
    val generatedOverlayBitmap: Bitmap? = remember(activeProject?.id, currentStep?.stepNumber, stepImages) {
        if (activeProject != null && currentStep != null) {
            (stepImages["${activeProject.id}_${currentStep.stepNumber}"] as? ImageGenUiState.Success)?.bitmap
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 84.dp)
    ) {
        // Top Project & Camera Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "REAL-TIME AR VISUALIZER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = activeProject?.title ?: "Live Mod Overlay Studio",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = { showGrid = !showGrid },
                    modifier = Modifier.testTag("ar_toggle_grid_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = "Toggle blueprint alignment grid",
                        tint = if (showGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        offsetX = 0f
                        offsetY = 0f
                        overlayScale = 1f
                    },
                    modifier = Modifier.testTag("ar_reset_overlay_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset AR overlay position"
                    )
                }
            }
        }

        // Project selector pills if user has multiple projects
        if (projects.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                itemsIndexed(projects) { _, project ->
                    FilterChip(
                        selected = project.id == activeProject?.id,
                        onClick = { onSelectProject(project.id) },
                        label = { Text(project.title.take(22)) }
                    )
                }
            }
        }

        // Main AR Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF1A1614))
        ) {
            if (useLiveCamera && hasCameraPermission) {
                LiveCameraPreview(modifier = Modifier.fillMaxSize())
            } else {
                // Workbench preview canvas when camera is not granted or paused
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero_1796297853354),
                    contentDescription = "Workbench AR preview backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.75f)
                )
            }

            // Blueprint Measurement Grid Overlay
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    val gridColor = Color.White.copy(alpha = 0.28f)
                    val cols = 4
                    val rows = 6
                    for (i in 1 until cols) {
                        val x = size.width * i / cols
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f, pathEffect = dash)
                    }
                    for (j in 1 until rows) {
                        val y = size.height * j / rows
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f, pathEffect = dash)
                    }
                    // Center target reticle
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawCircle(
                        color = Color(0xFFEBC065).copy(alpha = 0.7f),
                        radius = 48f * overlayScale,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3f)
                    )
                }
            }

            // Interactive Draggable AR Modification Layer (AI Step Visual or Finish Swatch Zone)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .size((210 * overlayScale).dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, Color(0xFFEBC065), RoundedCornerShape(24.dp))
                    .background(
                        if (generatedOverlayBitmap != null) Color.Transparent
                        else selectedTint.color.copy(alpha = overlayOpacity * 0.65f)
                    )
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (generatedOverlayBitmap != null) {
                    Image(
                        bitmap = generatedOverlayBitmap.asImageBitmap(),
                        contentDescription = "AI AR modification overlay",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(overlayOpacity)
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = selectedTint.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Drag to align over object",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Top-left Live AR Hint Pill
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = Color(0xFFEBC065),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = currentStep?.arMarkerHint
                            ?: "Align reticle on your object to preview finishes & dimensions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 2
                    )
                }
            }

            // Camera Permission Prompt Overlay (when not yet granted)
            if (!hasCameraPermission) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Live Camera AR",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Point at your physical product to overlay cuts & finishes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("ar_enable_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enable")
                        }
                    }
                }
            } else {
                // Toggle Live Camera / Workbench Backdrop
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = CircleShape,
                    onClick = { useLiveCamera = !useLiveCamera },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (useLiveCamera) "LIVE CAM" else "STUDIO BG",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom Controls Sheet: Stage Selector, Finish Swatches, Opacity & Scale
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeProject != null && activeProject.steps.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(activeProject.steps) { index, step ->
                            FilterChip(
                                selected = selectedStepIndex == index,
                                onClick = { selectedStepIndex = index },
                                label = { Text("Step ${step.stepNumber}: ${step.title.take(16)}") }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Create a blueprint to load custom AR stage markers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onOpenCreateLab, shape = RoundedCornerShape(12.dp)) {
                            Text("New Build")
                        }
                    }
                }

                // Finish Color Swatches
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(ArFinishTint.entries) { _, tint ->
                        FilterChip(
                            selected = selectedTint == tint,
                            onClick = { selectedTint = tint },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (tint == ArFinishTint.NONE) Color.Gray.copy(alpha = 0.3f)
                                            else tint.color
                                        )
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            },
                            label = { Text(tint.label) }
                        )
                    }
                }

                // Opacity & Scale Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Overlay Opacity ${(overlayOpacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                        )
                        Slider(
                            value = overlayOpacity,
                            onValueChange = { overlayOpacity = it },
                            valueRange = 0.15f..0.95f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scale ${(overlayScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                        )
                        Slider(
                            value = overlayScale,
                            onValueChange = { overlayScale = it },
                            valueRange = 0.6f..1.45f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                provider?.unbindAll()
                provider?.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )
            } catch (e: Exception) {
                Log.w("ArStudio", "CameraX bind failed (no camera hardware or unavailable)", e)
            }
        }, executor)

        onDispose {
            try {
                provider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
