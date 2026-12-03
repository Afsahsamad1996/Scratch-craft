package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "CraftAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class CraftAiService {

    private val blueprintSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Eye-catching Pinterest-ready DIY project title"),
            "competenceScore" to Schema.integer("0-100 score rating suitability for From-Scratch recreation and next-project skill transfer"),
            "competenceSummary" to Schema.string("Concise 2-sentence analysis of why this product is suitable for recreation/upgrade and what maker competence it builds for future creations"),
            "materials" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string("Material or tool name"),
                        "quantity" to Schema.string("Quantity needed"),
                        "freeSourceTip" to Schema.string("Specific way/site/community to source this free or salvaged (e.g. Buy Nothing, Freecycle, thrift salvage, household swap)"),
                        "localStoreQuery" to Schema.string("Short Google Maps search query to buy it locally (e.g. hardware store brass fittings)"),
                        "estimatedCostUsd" to Schema.double("Estimated USD cost if bought new")
                    )
                ),
                description = "5 to 7 essential materials/tools"
            ),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stepNumber" to Schema.integer("1-based sequential stage number"),
                        "title" to Schema.string("Short stage headline"),
                        "instruction" to Schema.string("Detailed practical From-Scratch instructions"),
                        "videoOverlayCaption" to Schema.string("Punchy on-screen caption text written across the video during this stage"),
                        "characterAction" to Schema.string("What the maker character does and explains on camera during this stage"),
                        "visualPrompt" to Schema.string("Detailed visual prompt for generating a Pinterest-style reference image of this stage featuring the maker character"),
                        "arMarkerHint" to Schema.string("Spatial measurement or alignment cue for real-time AR overlay preview")
                    )
                ),
                description = "5 sequential build stages from start to finish"
            ),
            "viralStrategy" to Schema.obj(
                properties = mapOf(
                    "hookLine" to Schema.string("Scroll-stopping 3-second opening hook for Pinterest Idea Pins, Reels, and Shorts"),
                    "videoTitle" to Schema.string("High-CTR viral tutorial title"),
                    "captionTemplate" to Schema.string("Ready-to-post social caption explaining the From-Scratch journey with call-to-action"),
                    "hashtags" to Schema.array(items = Schema.string(), description = "6 to 8 niche DIY & Pinterest hashtags"),
                    "targetAudience" to Schema.string("Exact eager buyer persona & community interested in purchasing this creation"),
                    "bestMarketplaces" to Schema.array(items = Schema.string(), description = "Top 4 places to sell (e.g. Etsy, Pinterest Shop, Depop, Local Makers Market)"),
                    "suggestedPriceUsd" to Schema.double("Recommended retail selling price in USD"),
                    "estimatedMaterialCostUsd" to Schema.double("Total estimated build cost in USD"),
                    "viralScore" to Schema.integer("0-100 viral content potential score"),
                    "contentPillars" to Schema.array(items = Schema.string(), description = "4 viral video editing/storytelling pillars for this project")
                )
            )
        )
    )

    private fun blueprintConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blueprintSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryBlueprintModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = blueprintConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBlueprintModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = blueprintConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_3x4)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateCraftBlueprint(
        sourceItem: String,
        goalNotes: String,
        aestheticStyle: String,
        mode: CraftMode,
        makerCharacterName: String,
        makerCharacterLook: String,
        cityOrRegion: String,
        productBitmap: Bitmap?
    ): CraftProject {
        val locationHint = if (cityOrRegion.isNotBlank()) "User region for local sourcing: $cityOrRegion." else ""
        val promptText = """
            You are an elite Pinterest DIY creative director, industrial upcycling designer, and viral maker strategist.
            Core concept: "From Scratch" — transforming any everyday or salvaged product into a unique, eye-catching, high-value creation.

            Base product/object: $sourceItem
            Extra vision/notes: ${goalNotes.ifBlank { "Make it ultra creative, unique, Pinterest-worthy, and profitable to sell." }}
            Transformation mode: ${mode.name} (${mode.label} - ${mode.tagline})
            Target Pinterest aesthetic: $aestheticStyle
            Maker Video Host Character: $makerCharacterName — Visual style: $makerCharacterLook
            $locationHint

            Analyze the product (including the attached photo if provided) for recreation competence and design ONE extraordinary, realistic, high-margin DIY transformation blueprint:
            1. Rate its competenceScore (0-100) and explain what reusable maker skills this project builds for future creations.
            2. List 5-6 exact materials/tools with clever FREE or salvage sourcing tips (Buy Nothing groups, Freecycle, Craigslist Free, Habitat ReStore, household swaps) AND practical local store Google Maps queries.
            3. Write 5 clear step-by-step build stages from start to finish. Every step MUST include:
               - practical instruction
               - concise on-screen videoOverlayCaption (e.g. "STEP 1: Strip & sand for raw grain glow")
               - characterAction describing how $makerCharacterName demonstrates and explains this stage in the video
               - visualPrompt for generating a warm Pinterest editorial step-reference image featuring $makerCharacterName
               - arMarkerHint with specific dimensions/alignment for live AR overlay preview
            4. Build a complete viral monetization & selling plan: scroll-stopping 3-second hook, viral video title, social caption, hashtags, exact eager buyer audience, top marketplaces to sell on, realistic cost vs selling price, viralScore, and 4 repeatable content strategy pillars.
        """.trimIndent()

        val inputContent = content {
            if (productBitmap != null) {
                image(productBitmap)
            }
            text(promptText)
        }

        val jsonString = runWithFallback(
            primary = primaryBlueprintModel,
            fallback = fallbackBlueprintModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty blueprint response.")
        }

        return parseBlueprintJson(
            rawJson = jsonString,
            sourceItem = sourceItem,
            aestheticStyle = aestheticStyle,
            mode = mode,
            makerCharacterName = makerCharacterName,
            makerCharacterLook = makerCharacterLook
        )
    }

    suspend fun generateStepVisual(
        projectTitle: String,
        aestheticStyle: String,
        makerCharacterName: String,
        makerCharacterLook: String,
        step: CraftStep,
        referenceProductBitmap: Bitmap? = null
    ): Bitmap {
        val prompt = """
            Pinterest editorial DIY tutorial scene ($aestheticStyle aesthetic), crisp sunlit studio craft photography.
            Show the recurring maker host character ($makerCharacterName: $makerCharacterLook) actively demonstrating Stage ${step.stepNumber} ("${step.title}") of creating "$projectTitle".
            Scene action: ${step.characterAction}.
            Visual details: ${step.visualPrompt}.
            Warm natural workshop lighting, tactile materials, inviting eye-catching composition, zero text or letters inside the image.
        """.trimIndent()

        val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = if (referenceProductBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(referenceProductBitmap)
                        text("Transform/feature this object cleanly in the scene: $prompt")
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
        }

        return bitmap ?: throw IllegalStateException("No reference image was returned by the model.")
    }

    private fun parseBlueprintJson(
        rawJson: String,
        sourceItem: String,
        aestheticStyle: String,
        mode: CraftMode,
        makerCharacterName: String,
        makerCharacterLook: String
    ): CraftProject {
        val root = JSONObject(rawJson)

        val materialsJson = root.optJSONArray("materials") ?: JSONArray()
        val materials = (0 until materialsJson.length()).map { i ->
            val obj = materialsJson.getJSONObject(i)
            MaterialItem(
                name = obj.optString("name", "Craft Supply"),
                quantity = obj.optString("quantity", "1 unit"),
                freeSourceTip = obj.optString("freeSourceTip", "Check local Buy Nothing or Freecycle groups"),
                localStoreQuery = obj.optString("localStoreQuery", "hardware craft store"),
                estimatedCostUsd = obj.optDouble("estimatedCostUsd", 0.0).coerceAtLeast(0.0),
                acquired = false
            )
        }

        val stepsJson = root.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsJson.length()).map { i ->
            val obj = stepsJson.getJSONObject(i)
            CraftStep(
                stepNumber = obj.optInt("stepNumber", i + 1),
                title = obj.optString("title", "Stage ${i + 1}"),
                instruction = obj.optString("instruction", ""),
                videoOverlayCaption = obj.optString("videoOverlayCaption", "STAGE ${i + 1}"),
                characterAction = obj.optString("characterAction", ""),
                visualPrompt = obj.optString("visualPrompt", ""),
                arMarkerHint = obj.optString("arMarkerHint", "Center piece in camera frame"),
                done = false
            )
        }

        val vsObj = root.optJSONObject("viralStrategy") ?: JSONObject()
        val hashtags = vsObj.optJSONArray("hashtags").toStringList()
        val marketplaces = vsObj.optJSONArray("bestMarketplaces").toStringList()
        val pillars = vsObj.optJSONArray("contentPillars").toStringList()

        val viralStrategy = ViralStrategy(
            hookLine = vsObj.optString("hookLine", ""),
            videoTitle = vsObj.optString("videoTitle", ""),
            captionTemplate = vsObj.optString("captionTemplate", ""),
            hashtags = hashtags,
            targetAudience = vsObj.optString("targetAudience", ""),
            bestMarketplaces = marketplaces,
            suggestedPriceUsd = vsObj.optDouble("suggestedPriceUsd", 65.0).coerceAtLeast(0.0),
            estimatedMaterialCostUsd = vsObj.optDouble("estimatedMaterialCostUsd", 12.0).coerceAtLeast(0.0),
            viralScore = vsObj.optInt("viralScore", 85).coerceIn(0, 100),
            contentPillars = pillars
        )

        return CraftProject(
            title = root.optString("title", "Custom $sourceItem Remake"),
            sourceItem = sourceItem,
            aestheticStyle = aestheticStyle,
            mode = mode.name,
            competenceScore = root.optInt("competenceScore", 84).coerceIn(0, 100),
            competenceSummary = root.optString("competenceSummary", ""),
            makerCharacterName = makerCharacterName,
            makerCharacterLook = makerCharacterLook,
            materials = materials,
            steps = steps,
            viralStrategy = viralStrategy,
            status = ProjectStatus.DRAFT.name,
            pinned = false
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
    }
}
