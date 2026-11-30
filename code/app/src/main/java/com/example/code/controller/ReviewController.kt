// Loads the selected campsite's reviews and applies admin moderation.
// AI use: Claude (Anthropic) helped me understand this and assisted in a bit of writing.
package com.example.code.controller

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.code.data.CampsiteReviewRepository
import com.example.code.data.awaitResult
import com.example.code.model.CampsiteReview
import com.example.code.model.Review
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Controls reviews for the campsite identified by the navigation entry.
 *
 * @property reviews visible reviews for this campsite.
 * @property isLoading true until the reviews first load.
 * @property errorMessage the most recent loading error, or null if there is none.
 */
class ReviewController(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val campsiteId: String = checkNotNull(savedStateHandle["campsiteId"])
    private val db = FirebaseFirestore.getInstance()
    private val reservationReviews = CampsiteReviewRepository(db)
    private val legacyReviews = db.collection("reviews")

    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var loadJob: Job? = null

    init {
        retryLoading()
    }

    /**
     * Starts loading the reviews again after an error.
     */
    fun retryLoading() {
        loadJob?.cancel()
        _isLoading.value = true
        _errorMessage.value = null
        loadJob = viewModelScope.launch {
            reservationReviews.observe(campsiteId)
                .combine(observeLegacyReviews()) { current, legacy ->
                    current.mapNotNull { it.toModerationReview(campsiteId) } + legacy
                }
                .catch { failure ->
                    _reviews.value = emptyList()
                    _isLoading.value = false
                    _errorMessage.value = "Failed to load reviews."
                    Log.e("ReviewController", "Failed to load reviews", failure)
                }
                .collect { rows ->
                    _reviews.value = rows
                    _isLoading.value = false
                }
        }
    }

    /**
     * Removes a review from Firestore.
     *
     * Once removed, it disappears everywhere the campsite's reviews are shown.
     *
     * @param review the review to remove
     * @param onSuccess called once Firestore has removed the review
     * @param onFailure called with an error message if the review was not removed
     */
    fun removeReview(review: Review, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            try {
                require(review.campsiteId == campsiteId)
                if (review.isReservationReview) {
                    reservationReviews.moderate(campsiteId, review.id)
                } else {
                    legacyReviews.document(review.id).delete().awaitResult()
                }
                onSuccess()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                onFailure("Could not remove review. Try again.")
            }
        }
    }

    private fun observeLegacyReviews(): Flow<List<Review>> = callbackFlow {
        val listener = legacyReviews.whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, failure ->
                if (failure != null) {
                    close(failure)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.data?.let { reviewFromDocument(document.id, it) }
                })
            }
        awaitClose { listener.remove() }
    }.catch { failure ->
        // Some projects only grant reads on the campsite subcollection.
        if (failure is FirebaseFirestoreException && failure.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            emit(emptyList())
        } else {
            throw failure
        }
    }
}

/** Uses the published reservation review directly in the moderation screen. */
internal fun CampsiteReview.toModerationReview(campsiteId: String): Review? {
    if (isModerated) return null
    return Review(
        id = reservationId,
        campsiteId = campsiteId,
        text = body,
        authorName = authorName,
        isReservationReview = true,
    )
}

/**
 * Turns a Firestore review document into a Review.
 *
 * @param id the document id
 * @param data the fields saved in the document
 * @return the review, or null if it doesn't say which campsite it belongs to
 */
internal fun reviewFromDocument(id: String, data: Map<String, Any?>): Review? {
    val campsiteId = data["campsiteId"] as? String

    // A review without a campsite can't be shown anywhere
    if (campsiteId.isNullOrBlank()) {
        return null
    }

    return Review(
        id = id,
        entrantId = data["entrantId"] as? String ?: "",
        campsiteId = campsiteId,
        text = data["text"] as? String ?: "",
    )
}
