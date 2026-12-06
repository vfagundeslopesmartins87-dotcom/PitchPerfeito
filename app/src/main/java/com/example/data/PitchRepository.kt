package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.Pitch
import com.example.model.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class PitchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para acessar seus pitches.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Conta alterada durante a operação.")
        }
        return uid
    }

    fun observePitches(userId: String): Flow<List<Pitch>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/pitches"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("pitches")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Pitch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    fun observePitch(userId: String, pitchId: String): Flow<Pitch?> = flow {
        val uid = requireUserId(userId)
        require(pitchId.isNotBlank()) { "Pitch ID inválido" }
        val path = "users/$uid/pitches/$pitchId"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("pitches")
                .document(pitchId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            Pitch::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserPreferences(userId: String): Flow<UserPreferences> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users")
                .document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = uid)
                    } else {
                        UserPreferences(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePitch(userId: String, pitch: Pitch): Result<String> {
        var docPath = "users/$userId/pitches"
        return try {
            val uid = requireUserId(userId)
            require(pitch.title.trim().isNotEmpty()) { "Título do pitch não pode ficar vazio" }
            require(pitch.audience in Pitch.ALLOWED_AUDIENCES) { "Categoria inválida" }
            require(pitch.format.trim().isNotEmpty()) { "Formato não pode ficar vazio" }
            require(pitch.tone.trim().isNotEmpty()) { "Tom não pode ficar vazio" }
            require(pitch.problemAnswer.trim().isNotEmpty()) { "Problema/público não pode ficar vazio" }
            require(pitch.offerAnswer.trim().isNotEmpty()) { "Oferta não pode ficar vazia" }
            require(pitch.hookText.trim().isNotEmpty()) { "Gancho não pode ficar vazio" }
            require(pitch.bodyText.trim().isNotEmpty()) { "Desenvolvimento não pode ficar vazio" }
            require(pitch.ctaText.trim().isNotEmpty()) { "Chamada para ação não pode ficar vazia" }
            require(pitch.whatsappMessage.trim().isNotEmpty()) { "Mensagem WhatsApp não pode ficar vazia" }

            val docRef = db.collection("users").document(uid).collection("pitches").document()
            docPath = docRef.path
            docRef.set(pitch.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePitchScript(
        userId: String,
        pitchId: String,
        updated: Pitch,
    ): Result<Unit> = updatePitch(userId = userId, pitchId = pitchId, updated = updated)

    suspend fun updatePitch(
        userId: String,
        pitchId: String,
        updated: Pitch,
    ): Result<Unit> {
        val docPath = "users/$userId/pitches/$pitchId"
        return try {
            val uid = requireUserId(userId)
            require(pitchId.isNotBlank()) { "Pitch ID inválido" }
            require(updated.title.trim().isNotEmpty()) { "Título do pitch não pode ficar vazio" }
            require(updated.audience in Pitch.ALLOWED_AUDIENCES) { "Categoria inválida" }
            require(updated.format.trim().isNotEmpty()) { "Formato não pode ficar vazio" }
            require(updated.tone.trim().isNotEmpty()) { "Tom não pode ficar vazio" }
            require(updated.problemAnswer.trim().isNotEmpty()) { "Problema/público não pode ficar vazio" }
            require(updated.offerAnswer.trim().isNotEmpty()) { "Oferta não pode ficar vazia" }
            require(updated.hookText.trim().isNotEmpty()) { "Gancho não pode ficar vazio" }
            require(updated.bodyText.trim().isNotEmpty()) { "Desenvolvimento não pode ficar vazio" }
            require(updated.ctaText.trim().isNotEmpty()) { "Chamada para ação não pode ficar vazia" }
            require(updated.whatsappMessage.trim().isNotEmpty()) { "Mensagem WhatsApp não pode ficar vazia" }

            val clampedDuration = updated.durationSeconds.coerceIn(10L, 300L)
            val docRef = db.collection("users").document(uid).collection("pitches").document(pitchId)
            docRef.update(
                mapOf(
                    "title" to updated.title.trim().take(120),
                    "audience" to updated.audience,
                    "format" to updated.format.trim().take(40),
                    "durationLabel" to updated.durationLabel.trim().take(20).ifEmpty { "${clampedDuration}s" },
                    "durationSeconds" to clampedDuration,
                    "tone" to updated.tone.trim().take(40),
                    "problemAnswer" to updated.problemAnswer.trim().take(600),
                    "offerAnswer" to updated.offerAnswer.trim().take(400),
                    "hookText" to updated.hookText.trim().take(600),
                    "bodyText" to updated.bodyText.trim().take(2500),
                    "ctaText" to updated.ctaText.trim().take(600),
                    "extraHooks" to updated.extraHooks.take(10),
                    "whatsappMessage" to updated.whatsappMessage.trim().take(1500),
                    "favorite" to updated.favorite,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleFavorite(userId: String, pitchId: String, favorite: Boolean): Result<Unit> {
        val docPath = "users/$userId/pitches/$pitchId"
        return try {
            val uid = requireUserId(userId)
            require(pitchId.isNotBlank()) { "Pitch ID inválido" }
            db.collection("users").document(uid).collection("pitches").document(pitchId)
                .update(
                    mapOf(
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deletePitch(userId: String, pitchId: String): Result<Unit> {
        val docPath = "users/$userId/pitches/$pitchId"
        return try {
            val uid = requireUserId(userId)
            require(pitchId.isNotBlank()) { "Pitch ID inválido" }
            db.collection("users").document(uid).collection("pitches").document(pitchId)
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

    suspend fun updatePlanPreferences(
        userId: String,
        planTier: String,
        billingCycle: String,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            require(planTier in listOf(UserPreferences.PLAN_FREE, UserPreferences.PLAN_PRO_TRIAL)) {
                "Plano inválido"
            }
            require(billingCycle in listOf(UserPreferences.BILLING_MONTHLY, UserPreferences.BILLING_ANNUAL)) {
                "Ciclo inválido"
            }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "planTier" to planTier,
                        "billingCycle" to billingCycle,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "planTier" to planTier,
                        "billingCycle" to billingCycle,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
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
}
