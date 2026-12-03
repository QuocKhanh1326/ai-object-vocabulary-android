package com.objectvocab.app.data.repository

import android.util.Log
import com.objectvocab.app.data.model.SrsCard
import com.objectvocab.app.utils.SpacedRepetitionEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class SrsOverview(
    val dueVocabIds: List<String> = emptyList(),
    val totalTrackedCount: Int = 0,
    val nextDueAt: Long? = null
)

@Singleton
class SrsRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    companion object {
        private const val TAG = "SrsRepository"
        private const val COLLECTION = "user_srs_cards"
    }

    private var cachedUserId: String? = null
    private var cachedCards: MutableMap<String, SrsCard>? = null

    fun clearCache() {
        cachedUserId = null
        cachedCards = null
    }

    suspend fun getUserSrsCards(forceRefresh: Boolean = false): Map<String, SrsCard> {
        val userId = auth.currentUser?.uid ?: return emptyMap()
        if (!forceRefresh && cachedUserId == userId && cachedCards != null) {
            return cachedCards!!.toMap()
        }

        return try {
            val snapshot = firestore.collection(COLLECTION)
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val map = mutableMapOf<String, SrsCard>()
            for (doc in snapshot.documents) {
                val vocabId = doc.getString("vocabId") ?: continue
                map[vocabId] = SrsCard(
                    cardId = doc.getString("cardId") ?: doc.id,
                    userId = doc.getString("userId") ?: userId,
                    vocabId = vocabId,
                    repetitions = (doc.getLong("repetitions") ?: 0L).toInt(),
                    intervalDays = (doc.getLong("intervalDays") ?: 0L).toInt(),
                    easeFactor = doc.getDouble("easeFactor") ?: 2.5,
                    lastDifficulty = doc.getString("lastDifficulty") ?: "",
                    lastReviewedAt = doc.getLong("lastReviewedAt") ?: 0L,
                    nextReviewAt = doc.getLong("nextReviewAt") ?: 0L
                )
            }
            cachedUserId = userId
            cachedCards = map
            map.toMap()
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching SRS cards", e)
            cachedCards?.toMap() ?: emptyMap()
        }
    }

    suspend fun getSrsOverview(
        forceRefresh: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsOverview {
        val cards = getUserSrsCards(forceRefresh)
        if (cards.isEmpty()) return SrsOverview()

        val due = cards.values
            .filter { it.nextReviewAt in 1..nowMillis }
            .sortedBy { it.nextReviewAt }
            .map { it.vocabId }

        val nextDue = cards.values
            .filter { it.nextReviewAt > nowMillis }
            .minOfOrNull { it.nextReviewAt }

        return SrsOverview(
            dueVocabIds = due,
            totalTrackedCount = cards.size,
            nextDueAt = nextDue
        )
    }

    suspend fun recordReview(vocabId: String, difficulty: String): Result<SrsCard> {
        val userId = auth.currentUser?.uid
            ?: return Result.failure(Exception("Người dùng chưa đăng nhập"))

        return try {
            val existingMap = getUserSrsCards()
            val existing = existingMap[vocabId]
            val now = System.currentTimeMillis()
            val update = SpacedRepetitionEngine.calculateNextReview(existing, difficulty, now)

            val docId = "${userId}_${vocabId}"
            val updatedCard = SrsCard(
                cardId = docId,
                userId = userId,
                vocabId = vocabId,
                repetitions = update.repetitions,
                intervalDays = update.intervalDays,
                easeFactor = update.easeFactor,
                lastDifficulty = difficulty,
                lastReviewedAt = now,
                nextReviewAt = update.nextReviewAt
            )

            firestore.collection(COLLECTION)
                .document(docId)
                .set(updatedCard)
                .await()

            if (cachedUserId == userId) {
                cachedCards?.set(vocabId, updatedCard)
            } else {
                cachedUserId = userId
                cachedCards = mutableMapOf(vocabId to updatedCard)
            }

            Log.d(
                TAG,
                "SRS updated for $vocabId ($difficulty): interval=${updatedCard.intervalDays}d, reps=${updatedCard.repetitions}"
            )
            Result.success(updatedCard)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving SRS review for $vocabId", e)
            Result.failure(e)
        }
    }
}
