package com.example.data.ai

import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.domain.ai.AiChatMessage
import com.example.domain.ai.AiProfileMemory
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AiMemoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing AI memory.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeAiProfile(userId: String): Flow<AiProfileMemory?> = flow {
        val path = "users/$userId/ai_profile/current"
        db.collection("users").document(userId)
            .collection("ai_profile").document("current")
            .snapshots()
            .map { snapshot -> AiProfileMemory.fromSnapshot(snapshot) }
            .logFirestoreErrors(userId, OperationType.GET, path)
            .collect { emit(it) }
    }

    suspend fun saveAiProfile(memory: AiProfileMemory): Result<Unit> {
        var path = "users/unauthenticated/ai_profile/current"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("ai_profile").document("current")
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(memory.copy(userId = uid).toUpdateMap()).await()
            } else {
                ref.set(memory.copy(userId = uid).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiProfile(): Result<Unit> {
        var path = "users/unauthenticated/ai_profile/current"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("ai_profile").document("current")
            path = ref.path
            if (ref.get().await().exists()) {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAiConversations(userId: String): Flow<List<AiChatMessage>> = flow {
        val path = "users/$userId/ai_conversations"
        db.collection("users").document(userId)
            .collection("ai_conversations")
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { AiChatMessage.fromSnapshot(it) }
                    .sortedWith(
                        compareBy<AiChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                            .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                            .thenBy { it.id }
                    )
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
            .collect { emit(it) }
    }

    suspend fun saveAiConversationMessage(message: AiChatMessage): Result<String> {
        var path = "users/unauthenticated/ai_conversations"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("ai_conversations")
            val ref = if (message.id.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(message.id)) {
                col.document(message.id)
            } else {
                col.document()
            }
            path = ref.path
            ref.set(message.toFirestoreCreateMap(uid)).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markProposalApplied(messageId: String): Result<Unit> {
        var path = "users/unauthenticated/ai_conversations/$messageId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("ai_conversations").document(messageId)
            path = ref.path
            if (ref.get().await().exists()) {
                ref.update(mapOf("pendingApplied" to true)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiConversations(): Result<Unit> {
        var path = "users/unauthenticated/ai_conversations"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("ai_conversations")
            path = col.path
            val snap = col.get().await()
            val docs = snap.documents
            docs.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
