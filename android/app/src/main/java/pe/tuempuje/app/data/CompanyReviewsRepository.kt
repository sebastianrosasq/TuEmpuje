package pe.tuempuje.app.data

import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await

internal data class CompanyReviewSummary(val count: Long, val average: Double?)
internal class CompanyReviewsRepository(private val db: FirebaseFirestore, private val ownerId: String) {
    private val reviews get() = db.collection("companies").document(ownerId).collection("reviews")
    suspend fun summary(): CompanyReviewSummary {
        val result = reviews.aggregate(AggregateField.count(), AggregateField.average("overall")).get(AggregateSource.SERVER).await()
        return CompanyReviewSummary(result.get(AggregateField.count()), result.get(AggregateField.average("overall"))?.takeIf { it.isFinite() })
    }
    suspend fun exists(jobId: String, uid: String): Boolean = reviews.document("${jobId}_$uid").get(Source.SERVER).await().exists()
    suspend fun submit(jobId: String, uid: String, ratings: List<Int>) {
        require(ratings.size == 4 && ratings.all { it in 1..5 })
        val ref = reviews.document("${jobId}_$uid")
        db.runTransaction { tx ->
            check(!tx.get(ref).exists()) { "Ya valoraste este trabajo" }
            tx.set(ref, mapOf("authorId" to uid, "opportunityId" to jobId, "overall" to ratings[0], "communication" to ratings[1], "conditions" to ratings[2], "respect" to ratings[3], "createdAt" to FieldValue.serverTimestamp()))
        }.await()
    }
}
