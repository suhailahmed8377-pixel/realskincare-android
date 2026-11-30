package realskincare.app.data

import com.google.firebase.Timestamp

/**
 * Represents a user profile document stored at `/users/{uid}` in Cloud Firestore.
 */
data class UserProfile(
    val uid: String,
    val email: String,
    val displayName: String?,
    val skinType: String,
    val cityClimate: String,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?,
)

/**
 * Represents a skincare routine step stored at `/users/{uid}/routines/{id}` in Cloud Firestore.
 */
data class RoutineStep(
    val id: String,
    val uid: String,
    val title: String,
    val category: String,
    val timeOfDay: String,
    val completed: Boolean,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?,
)

/**
 * Curated evidence-based skincare guide summarizing RealSkinCare.in topics.
 */
data class SkincareGuide(
    val title: String,
    val badge: String,
    val summary: String,
    val url: String,
)
