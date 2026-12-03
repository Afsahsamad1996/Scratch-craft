package com.example.data

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CraftMode(val label: String, val tagline: String) {
    RECREATE("From Scratch", "Rebuild with elevated craft"),
    MODIFY("Alter & Mod", "Transform shape & function"),
    UPGRADE("Upgrade", "Boost aesthetics & value"),
    REPURPOSE("Repurpose", "Give old items a new life");

    companion object {
        fun fromRaw(raw: String): CraftMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECREATE
    }
}

enum class ProjectStatus(val label: String) {
    DRAFT("Blueprint"),
    BUILDING("In Workshop"),
    READY_TO_SELL("Ready to Sell"),
    PUBLISHED("Viral & Live");

    companion object {
        fun fromRaw(raw: String): ProjectStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Maker Studio",
    val makerCharacterName: String = "Milo the Atelier Maker",
    val makerCharacterStyle: String = "Warm 3D clay workshop host wearing a terracotta canvas apron and brass goggles in sunlit atelier lighting",
    val preferredAesthetic: String = "Warm Minimalist Craft",
    val cityOrRegion: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialItem(
    val name: String = "",
    val quantity: String = "",
    val freeSourceTip: String = "",
    val localStoreQuery: String = "",
    val estimatedCostUsd: Double = 0.0,
    val acquired: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class CraftStep(
    val stepNumber: Int = 1,
    val title: String = "",
    val instruction: String = "",
    val videoOverlayCaption: String = "",
    val characterAction: String = "",
    val visualPrompt: String = "",
    val arMarkerHint: String = "",
    val done: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class ViralStrategy(
    val hookLine: String = "",
    val videoTitle: String = "",
    val captionTemplate: String = "",
    val hashtags: List<String> = emptyList(),
    val targetAudience: String = "",
    val bestMarketplaces: List<String> = emptyList(),
    val suggestedPriceUsd: Double = 0.0,
    val estimatedMaterialCostUsd: Double = 0.0,
    val viralScore: Int = 0,
    val contentPillars: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class CraftProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceItem: String = "",
    val aestheticStyle: String = "Warm Minimalist Craft",
    val mode: String = CraftMode.RECREATE.name,
    val competenceScore: Int = 0,
    val competenceSummary: String = "",
    val makerCharacterName: String = "Milo the Atelier Maker",
    val makerCharacterLook: String = "",
    val materials: List<MaterialItem> = emptyList(),
    val steps: List<CraftStep> = emptyList(),
    val viralStrategy: ViralStrategy = ViralStrategy(),
    val status: String = ProjectStatus.DRAFT.name,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val craftModeEnum: CraftMode get() = CraftMode.fromRaw(mode)
    val statusEnum: ProjectStatus get() = ProjectStatus.fromRaw(status)
    val completedStepsCount: Int get() = steps.count { it.done }
    val acquiredMaterialsCount: Int get() = materials.count { it.acquired }
    val estimatedProfitUsd: Double
        get() = (viralStrategy.suggestedPriceUsd - viralStrategy.estimatedMaterialCostUsd).coerceAtLeast(0.0)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface BlueprintGenState {
    data object Idle : BlueprintGenState
    data class Generating(val stageLabel: String) : BlueprintGenState
    data class Ready(val projectId: String) : BlueprintGenState
    data class Error(val message: String) : BlueprintGenState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

data class PinStarterIdea(
    val id: String,
    val title: String,
    val sourceItem: String,
    val aesthetic: String,
    val mode: CraftMode,
    val aspectRatio: Float,
    @DrawableRes val imageRes: Int,
    val viralHookPreview: String
)

val PinterestAesthetics = listOf(
    "Warm Minimalist Craft",
    "Japandi Wood & Linen",
    "Brushed Brass Industrial",
    "Boho Terracotta Atelier",
    "Cozy Cottagecore Upcycle",
    "Editorial Mid-Century Mod"
)

val CuratedPinStarters = listOf(
    PinStarterIdea(
        id = "starter_lamp",
        title = "Fluted Amber Bottle Brass Lamp",
        sourceItem = "Empty ribbed glass olive oil or wine bottle",
        aesthetic = "Warm Minimalist Craft",
        mode = CraftMode.UPGRADE,
        aspectRatio = 0.78f,
        imageRes = R.drawable.img_pin_lamp_1796297855684,
        viralHookPreview = "$0 bottle -> $95 boutique brass table lamp"
    ),
    PinStarterIdea(
        id = "starter_shelf",
        title = "Sage Skateboard Entryway Shelf",
        sourceItem = "Scuffed wooden skateboard deck",
        aesthetic = "Japandi Wood & Linen",
        mode = CraftMode.REPURPOSE,
        aspectRatio = 0.72f,
        imageRes = R.drawable.img_pin_organizer_1796297857567,
        viralHookPreview = "Old deck -> Floating oak & brass key shelf"
    ),
    PinStarterIdea(
        id = "starter_desk",
        title = "Reclaimed Walnut Modular Desk Tray",
        sourceItem = "Scrap pallet wood & spare brass bolts",
        aesthetic = "Brushed Brass Industrial",
        mode = CraftMode.RECREATE,
        aspectRatio = 1.25f,
        imageRes = R.drawable.img_studio_hero_1796297853354,
        viralHookPreview = "Scrap lumber -> Pinterest heirloom organizer"
    )
)
