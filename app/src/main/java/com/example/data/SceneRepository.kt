package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.R
import com.example.engine.BryceScene
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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

class SceneRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Convenience constructor using the provisioned named database ID (NEVER parameterless getInstance())
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeScenes(userId: String): Flow<List<CloudSceneEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/scenes"
        emitAll(
            db.collection("users").document(uid).collection("scenes")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> SceneFirestoreMapper.fromSnapshot(doc) }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveScene(
        userId: String,
        scene: BryceScene,
        thumbnail: Bitmap?,
        asNewCopy: Boolean = false
    ): Result<String> {
        val existingId = if (asNewCopy) null else scene.cloudId?.takeIf { it.isNotBlank() }
        var docPath = "users/$userId/scenes/${existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val cleanName = scene.name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= SceneFirestoreMapper.MAX_NAME_LEN) {
                "Scene name must be 1 to ${SceneFirestoreMapper.MAX_NAME_LEN} characters."
            }
            require(scene.objects.size <= SceneFirestoreMapper.MAX_OBJECTS) {
                "Scene exceeds ${SceneFirestoreMapper.MAX_OBJECTS} object limit."
            }

            val collection = db.collection("users").document(uid).collection("scenes")
            if (existingId != null) {
                val docRef = collection.document(existingId)
                docPath = docRef.path
                val payload = SceneFirestoreMapper.toUpdateMap(scene, thumbnail)
                docRef.update(payload).await()
                Result.success(existingId)
            } else {
                val docRef = collection.document()
                docPath = docRef.path
                val payload = SceneFirestoreMapper.toCreateMap(uid, scene, thumbnail)
                docRef.set(payload).await()
                Result.success(docRef.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId != null) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun renameScene(userId: String, sceneId: String, newName: String): Result<Unit> {
        val docPath = "users/$userId/scenes/$sceneId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            val trimmed = newName.trim()
            require(sceneId.isNotBlank()) { "Scene ID must not be blank." }
            require(trimmed.isNotEmpty() && trimmed.length <= SceneFirestoreMapper.MAX_NAME_LEN) {
                "Scene name must be 1 to ${SceneFirestoreMapper.MAX_NAME_LEN} characters."
            }
            db.collection("users").document(uid).collection("scenes").document(sceneId)
                .update(
                    mapOf(
                        "name" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScene(userId: String, sceneId: String): Result<Unit> {
        val docPath = "users/$userId/scenes/$sceneId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(sceneId.isNotBlank()) { "Scene ID must not be blank." }
            db.collection("users").document(uid).collection("scenes").document(sceneId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
