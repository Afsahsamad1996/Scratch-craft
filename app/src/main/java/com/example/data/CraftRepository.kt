package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CraftRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(userId: String): Flow<List<CraftProject>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CraftProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<CraftProject> { it.pinned }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(
        displayName: String,
        makerCharacterName: String,
        makerCharacterStyle: String,
        preferredAesthetic: String,
        cityOrRegion: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeDisplay = displayName.trim().ifBlank { "Maker Studio" }.take(80)
            val safeCharName = makerCharacterName.trim().ifBlank { "Milo the Atelier Maker" }.take(80)
            val safeCharStyle = makerCharacterStyle.trim().take(400)
            val safeAesthetic = preferredAesthetic.trim().ifBlank { "Warm Minimalist Craft" }.take(80)
            val safeRegion = cityOrRegion.trim().take(120)

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeDisplay,
                        "makerCharacterName" to safeCharName,
                        "makerCharacterStyle" to safeCharStyle,
                        "preferredAesthetic" to safeAesthetic,
                        "cityOrRegion" to safeRegion,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeDisplay,
                        "makerCharacterName" to safeCharName,
                        "makerCharacterStyle" to safeCharStyle,
                        "preferredAesthetic" to safeAesthetic,
                        "cityOrRegion" to safeRegion,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createProject(project: CraftProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to project.title.trim().ifBlank { "Untitled DIY Build" }.take(140),
                "sourceItem" to project.sourceItem.trim().ifBlank { "Found Object" }.take(140),
                "aestheticStyle" to project.aestheticStyle.trim().ifBlank { "Warm Minimalist Craft" }.take(80),
                "mode" to CraftMode.fromRaw(project.mode).name,
                "competenceScore" to project.competenceScore.coerceIn(0, 100),
                "competenceSummary" to project.competenceSummary.trim().take(800),
                "makerCharacterName" to project.makerCharacterName.trim().ifBlank { "Milo" }.take(80),
                "makerCharacterLook" to project.makerCharacterLook.trim().take(400),
                "materials" to project.materials.take(30).map { it.toMap() },
                "steps" to project.steps.take(20).map { it.toMap() },
                "viralStrategy" to project.viralStrategy.toMap(),
                "status" to ProjectStatus.fromRaw(project.status).name,
                "pinned" to project.pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePin(projectId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMaterials(projectId: String, materials: List<MaterialItem>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "materials" to materials.take(30).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStepsAndStatus(
        projectId: String,
        steps: List<CraftStep>,
        status: ProjectStatus
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "steps" to steps.take(20).map { it.toMap() },
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStatus(projectId: String, status: ProjectStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun MaterialItem.toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "quantity" to quantity.trim().take(60),
        "freeSourceTip" to freeSourceTip.trim().take(280),
        "localStoreQuery" to localStoreQuery.trim().take(120),
        "estimatedCostUsd" to estimatedCostUsd.coerceIn(0.0, 100000.0),
        "acquired" to acquired
    )

    private fun CraftStep.toMap(): Map<String, Any> = mapOf(
        "stepNumber" to stepNumber.coerceIn(1, 50),
        "title" to title.trim().take(120),
        "instruction" to instruction.trim().take(500),
        "videoOverlayCaption" to videoOverlayCaption.trim().take(200),
        "characterAction" to characterAction.trim().take(300),
        "visualPrompt" to visualPrompt.trim().take(400),
        "arMarkerHint" to arMarkerHint.trim().take(220),
        "done" to done
    )

    private fun ViralStrategy.toMap(): Map<String, Any> = mapOf(
        "hookLine" to hookLine.trim().take(300),
        "videoTitle" to videoTitle.trim().take(160),
        "captionTemplate" to captionTemplate.trim().take(1500),
        "hashtags" to hashtags.take(20).map { it.trim().take(60) },
        "targetAudience" to targetAudience.trim().take(400),
        "bestMarketplaces" to bestMarketplaces.take(10).map { it.trim().take(80) },
        "suggestedPriceUsd" to suggestedPriceUsd.coerceIn(0.0, 100000.0),
        "estimatedMaterialCostUsd" to estimatedMaterialCostUsd.coerceIn(0.0, 100000.0),
        "viralScore" to viralScore.coerceIn(0, 100),
        "contentPillars" to contentPillars.take(10).map { it.trim().take(120) }
    )
}
