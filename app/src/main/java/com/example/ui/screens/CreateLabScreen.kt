package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BlueprintGenState
import com.example.data.CraftMode
import com.example.data.PinterestAesthetics
import com.example.ui.CreateDraftState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateLabScreen(
    draft: CreateDraftState,
    genState: BlueprintGenState,
    onUpdateDraft: ((CreateDraftState) -> CreateDraftState) -> Unit,
    onGenerateBlueprint: () -> Unit,
    onBlueprintReady: (String) -> Unit
) {
    val context = LocalContext.current

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) {
                        val scaled = scaleBitmapForAi(raw, maxDim = 1024)
                        onUpdateDraft { it.copy(selectedPhotoBitmap = scaled) }
                    }
                }
            } catch (_: Exception) {
                // Ignore invalid URI streams gracefully
            }
        }
    }

    LaunchedEffect(genState) {
        if (genState is BlueprintGenState.Ready) {
            onBlueprintReady(genState.projectId)
        }
    }

    val isGenerating = genState is BlueprintGenState.Generating

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "FROM SCRATCH ANALYZER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Transform Any Product",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Drop a photo or name any object to analyze its next-project competence, free & local supplies, step-by-step maker storyboard, AR cues, and viral selling strategy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Product Photo Picker Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(enabled = !isGenerating) {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("pick_product_photo_card")
            ) {
                if (draft.selectedPhotoBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            bitmap = draft.selectedPhotoBitmap.asImageBitmap(),
                            contentDescription = "Selected product photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { onUpdateDraft { it.copy(selectedPhotoBitmap = null) } },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .background(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    CircleShape
                                )
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove selected photo")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add a Photo of Your Item (Optional)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Gemini Vision inspects materials, curves, and finishes for exact mod ideas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Base product input
            OutlinedTextField(
                value = draft.sourceItem,
                onValueChange = { value -> onUpdateDraft { it.copy(sourceItem = value) } },
                label = { Text("What product or object do you have?") },
                placeholder = { Text("e.g. Old denim jacket, glass jar, broken wooden chair, ceramic bowl") },
                enabled = !isGenerating,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_item_input")
            )

            // Transformation Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TRANSFORMATION MODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CraftMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draft.mode == mode,
                            onClick = { onUpdateDraft { it.copy(mode = mode) } },
                            enabled = !isGenerating,
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("mode_chip_${mode.name}")
                        )
                    }
                }
            }

            // Pinterest Aesthetic Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PINTEREST AESTHETIC DIRECTION",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PinterestAesthetics.forEach { style ->
                        FilterChip(
                            selected = draft.aestheticStyle == style,
                            onClick = { onUpdateDraft { it.copy(aestheticStyle = style) } },
                            enabled = !isGenerating,
                            label = { Text(style) }
                        )
                    }
                }
            }

            // Maker Video Host Character Card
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_maker_avatar_1796289947275),
                            contentDescription = "Maker host avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Maker Host Character",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Stars in your step-by-step video storyboard & AI scene visuals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.makerCharacterName,
                        onValueChange = { value -> onUpdateDraft { it.copy(makerCharacterName = value) } },
                        label = { Text("Character Name") },
                        leadingIcon = { Icon(Icons.Rounded.Face, contentDescription = null) },
                        singleLine = true,
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draft.makerCharacterLook,
                        onValueChange = { value -> onUpdateDraft { it.copy(makerCharacterLook = value) } },
                        label = { Text("Character Visual Style & Vibe") },
                        enabled = !isGenerating,
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = draft.goalNotes,
                onValueChange = { value -> onUpdateDraft { it.copy(goalNotes = value) } },
                label = { Text("Creative twist or target buyer notes (Optional)") },
                placeholder = { Text("e.g. Zero-budget room glow-up, high Etsy gift appeal, satisfying ASMR steps") },
                enabled = !isGenerating,
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (genState is BlueprintGenState.Error) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = genState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = onGenerateBlueprint,
                enabled = !isGenerating && draft.sourceItem.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("generate_blueprint_button")
            ) {
                if (genState is BlueprintGenState.Generating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = genState.stageLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Analyze & Build From-Scratch Plan",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun scaleBitmapForAi(source: Bitmap, maxDim: Int): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= maxDim && height <= maxDim) return source
    val ratio = maxDim.toFloat() / maxOf(width, height).toFloat()
    val targetW = (width * ratio).toInt().coerceAtLeast(1)
    val targetH = (height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
}
