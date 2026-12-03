package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.BlueprintGenState
import com.example.data.CraftAiService
import com.example.data.CraftMode
import com.example.data.CraftProject
import com.example.data.CraftRepository
import com.example.data.CraftStep
import com.example.data.ImageGenUiState
import com.example.data.PinStarterIdea
import com.example.data.PinterestAesthetics
import com.example.data.ProjectStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class CreateDraftState(
    val sourceItem: String = "",
    val goalNotes: String = "",
    val aestheticStyle: String = PinterestAesthetics.first(),
    val mode: CraftMode = CraftMode.UPGRADE,
    val makerCharacterName: String = "Milo the Atelier Maker",
    val makerCharacterLook: String = "Warm 3D clay workshop host wearing a terracotta apron and brass goggles",
    val selectedPhotoBitmap: Bitmap? = null
)

class StudioViewModel(
    private val repository: CraftRepository,
    private val aiService: CraftAiService,
    private val currentUserId: String
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<CraftProject>>> = repository.observeProjects(currentUserId)
        .map<List<CraftProject>, UiState<List<CraftProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val profileState: StateFlow<UserProfile> = repository.observeProfile(currentUserId)
        .map { it ?: UserProfile(userId = currentUserId) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
            emit(UserProfile(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserProfile(userId = currentUserId)
        )

    private val _draft = MutableStateFlow(CreateDraftState())
    val draft: StateFlow<CreateDraftState> = _draft.asStateFlow()

    private val _blueprintGenState = MutableStateFlow<BlueprintGenState>(BlueprintGenState.Idle)
    val blueprintGenState: StateFlow<BlueprintGenState> = _blueprintGenState.asStateFlow()

    // Keyed by "${projectId}_${stepNumber}" -> ImageGenUiState
    private val _stepImages = MutableStateFlow<Map<String, ImageGenUiState>>(emptyMap())
    val stepImages: StateFlow<Map<String, ImageGenUiState>> = _stepImages.asStateFlow()

    // Cached source product photo per project ID (in-memory for AR overlay / image-to-image step generation)
    private val _projectPhotos = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val projectPhotos: StateFlow<Map<String, Bitmap>> = _projectPhotos.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun updateDraft(transform: (CreateDraftState) -> CreateDraftState) {
        _draft.update(transform)
    }

    fun applyStarterIdea(starter: PinStarterIdea) {
        val profile = profileState.value
        _draft.value = CreateDraftState(
            sourceItem = starter.sourceItem,
            goalNotes = "Pinterest remix inspired by: ${starter.title}. Hook concept: ${starter.viralHookPreview}",
            aestheticStyle = starter.aesthetic,
            mode = starter.mode,
            makerCharacterName = profile.makerCharacterName,
            makerCharacterLook = profile.makerCharacterStyle,
            selectedPhotoBitmap = null
        )
        _blueprintGenState.value = BlueprintGenState.Idle
    }

    fun resetBlueprintGenState() {
        _blueprintGenState.value = BlueprintGenState.Idle
    }

    fun generateAndSaveBlueprint() {
        val currentDraft = _draft.value
        val item = currentDraft.sourceItem.trim()
        if (item.isEmpty()) {
            _blueprintGenState.value = BlueprintGenState.Error("Describe the product or object you want to transform first.")
            return
        }
        val profile = profileState.value
        viewModelScope.launch {
            _blueprintGenState.value = BlueprintGenState.Generating("Analyzing competence, free sources & viral blueprint…")
            try {
                val generated = aiService.generateCraftBlueprint(
                    sourceItem = item,
                    goalNotes = currentDraft.goalNotes,
                    aestheticStyle = currentDraft.aestheticStyle,
                    mode = currentDraft.mode,
                    makerCharacterName = currentDraft.makerCharacterName.ifBlank { profile.makerCharacterName },
                    makerCharacterLook = currentDraft.makerCharacterLook.ifBlank { profile.makerCharacterStyle },
                    cityOrRegion = profile.cityOrRegion,
                    productBitmap = currentDraft.selectedPhotoBitmap
                )
                _blueprintGenState.value = BlueprintGenState.Generating("Saving blueprint to your cloud studio…")
                val saveResult = repository.createProject(generated)
                saveResult.fold(
                    onSuccess = { newId ->
                        currentDraft.selectedPhotoBitmap?.let { bmp ->
                            _projectPhotos.update { it + (newId to bmp) }
                        }
                        _draft.update { it.copy(sourceItem = "", goalNotes = "", selectedPhotoBitmap = null) }
                        _blueprintGenState.value = BlueprintGenState.Ready(newId)
                        _snackbarMessage.value = "Blueprint created & saved to cloud!"
                    },
                    onFailure = { err ->
                        _blueprintGenState.value = BlueprintGenState.Error(
                            err.localizedMessage ?: "Failed to save blueprint."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Blueprint generation timed out", e)
                _blueprintGenState.value = BlueprintGenState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Blueprint generation failed", e)
                _blueprintGenState.value = BlueprintGenState.Error(
                    e.localizedMessage ?: "AI analysis failed. Please try again."
                )
            }
        }
    }

    fun generateStepReferenceImage(project: CraftProject, step: CraftStep) {
        val key = "${project.id}_${step.stepNumber}"
        if (_stepImages.value[key] is ImageGenUiState.Loading) return

        viewModelScope.launch {
            _stepImages.update { it + (key to ImageGenUiState.Loading) }
            try {
                val refPhoto = _projectPhotos.value[project.id]
                val bitmap = aiService.generateStepVisual(
                    projectTitle = project.title,
                    aestheticStyle = project.aestheticStyle,
                    makerCharacterName = project.makerCharacterName,
                    makerCharacterLook = project.makerCharacterLook,
                    step = step,
                    referenceProductBitmap = refPhoto
                )
                _stepImages.update { it + (key to ImageGenUiState.Success(bitmap)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Step image timed out", e)
                _stepImages.update {
                    it + (key to ImageGenUiState.Error("Image generation timed out after 60s. Tap retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Step image generation failed", e)
                _stepImages.update {
                    it + (key to ImageGenUiState.Error(e.localizedMessage ?: "Image generation failed."))
                }
            }
        }
    }

    fun toggleMaterialAcquired(project: CraftProject, index: Int) {
        if (index !in project.materials.indices) return
        val updated = project.materials.mapIndexed { idx, mat ->
            if (idx == index) mat.copy(acquired = !mat.acquired) else mat
        }
        viewModelScope.launch {
            repository.updateMaterials(project.id, updated).onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update supply item."
            }
        }
    }

    fun toggleStepDone(project: CraftProject, index: Int) {
        if (index !in project.steps.indices) return
        val updatedSteps = project.steps.mapIndexed { idx, step ->
            if (idx == index) step.copy(done = !step.done) else step
        }
        val completedCount = updatedSteps.count { it.done }
        val nextStatus = when {
            completedCount == 0 -> ProjectStatus.DRAFT
            completedCount == updatedSteps.size -> ProjectStatus.READY_TO_SELL
            else -> ProjectStatus.BUILDING
        }
        viewModelScope.launch {
            repository.updateStepsAndStatus(project.id, updatedSteps, nextStatus).onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update step progress."
            }
        }
    }

    fun updateProjectStatus(projectId: String, status: ProjectStatus) {
        viewModelScope.launch {
            repository.updateStatus(projectId, status).fold(
                onSuccess = { _snackbarMessage.value = "Marked as ${status.label}" },
                onFailure = { _snackbarMessage.value = it.localizedMessage ?: "Status update failed" }
            )
        }
    }

    fun togglePin(project: CraftProject) {
        viewModelScope.launch {
            repository.togglePin(project.id, !project.pinned).onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update pin state."
            }
        }
    }

    fun deleteProject(projectId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProject(projectId).fold(
                onSuccess = {
                    _snackbarMessage.value = "Blueprint deleted"
                    onDeleted()
                },
                onFailure = {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to delete project"
                }
            )
        }
    }

    fun saveUserProfile(
        displayName: String,
        makerCharacterName: String,
        makerCharacterStyle: String,
        preferredAesthetic: String,
        cityOrRegion: String
    ) {
        viewModelScope.launch {
            repository.saveProfile(
                displayName = displayName,
                makerCharacterName = makerCharacterName,
                makerCharacterStyle = makerCharacterStyle,
                preferredAesthetic = preferredAesthetic,
                cityOrRegion = cityOrRegion
            ).fold(
                onSuccess = {
                    _draft.update {
                        it.copy(
                            makerCharacterName = makerCharacterName,
                            makerCharacterLook = makerCharacterStyle,
                            aestheticStyle = preferredAesthetic
                        )
                    }
                    _snackbarMessage.value = "Maker studio profile saved!"
                },
                onFailure = {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not save profile."
                }
            )
        }
    }

    companion object {
        fun provideFactory(currentUserId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    repository = CraftRepository(db),
                    aiService = CraftAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    }
}
