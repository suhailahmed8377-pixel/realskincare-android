package realskincare.app.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Manages `/users/{uid}` and `/users/{uid}/routines/{routineId}` documents in Cloud Firestore.
 */
class UserRepository(
    private val db: FirebaseFirestore = Firebase.firestore,
) {
    /**
     * Ensures `/users/{uid}` exists for [user] and includes all required profile fields.
     */
    suspend fun ensureUserProfile(
        user: FirebaseUser,
        preferredDisplayName: String? = null,
    ) {
        val docRef = db.collection(USERS_COLLECTION).document(user.uid)
        val snapshot = docRef.get().await()

        if (!snapshot.exists()) {
            val email = requireNotNull(user.email?.takeIf { it.isNotBlank() }) {
                "Authenticated user is missing an email claim."
            }
            val normalizedName = AuthInputValidator.normalizeDisplayName(
                preferredDisplayName ?: user.displayName
            )

            val payload = hashMapOf<String, Any>(
                FIELD_UID to user.uid,
                FIELD_EMAIL to email,
                FIELD_SKIN_TYPE to AuthInputValidator.DEFAULT_SKIN_TYPE,
                FIELD_CITY_CLIMATE to AuthInputValidator.DEFAULT_CITY_CLIMATE,
                FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            )
            if (normalizedName != null) {
                payload[FIELD_DISPLAY_NAME] = normalizedName
            }
            docRef.set(payload).await()
            return
        }

        // Backfill newly introduced profile fields on older user documents if absent.
        val missingSkinType = snapshot.getString(FIELD_SKIN_TYPE) == null
        val missingClimate = snapshot.getString(FIELD_CITY_CLIMATE) == null
        if (missingSkinType || missingClimate) {
            val patch = hashMapOf<String, Any>(
                FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
            )
            if (missingSkinType) patch[FIELD_SKIN_TYPE] = AuthInputValidator.DEFAULT_SKIN_TYPE
            if (missingClimate) patch[FIELD_CITY_CLIMATE] = AuthInputValidator.DEFAULT_CITY_CLIMATE
            docRef.update(patch).await()
        }
    }

    /**
     * Streams real-time updates for `/users/{uid}`.
     */
    fun observeUserProfile(uid: String): Flow<Result<UserProfile?>> = callbackFlow {
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val profile = snapshot?.takeIf { it.exists() }?.toUserProfile()
                trySend(Result.success(profile))
            }

        awaitClose { registration.remove() }
    }

    /**
     * Updates mutable profile fields while preserving immutable `uid` and `createdAt`.
     */
    suspend fun updateProfile(
        uid: String,
        rawDisplayName: String?,
        skinType: String,
        cityClimate: String,
    ) {
        val nameError = AuthInputValidator.validateDisplayName(rawDisplayName)
        require(nameError == null) { nameError.orEmpty() }
        require(AuthInputValidator.isValidSkinType(skinType)) { "Unsupported skin type." }
        require(AuthInputValidator.isValidCityClimate(cityClimate)) { "Unsupported city climate." }

        val normalizedName = AuthInputValidator.normalizeDisplayName(rawDisplayName)
        val displayNameValue: Any = normalizedName ?: FieldValue.delete()

        db.collection(USERS_COLLECTION)
            .document(uid)
            .update(
                mapOf(
                    FIELD_DISPLAY_NAME to displayNameValue,
                    FIELD_SKIN_TYPE to skinType,
                    FIELD_CITY_CLIMATE to cityClimate,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                )
            )
            .await()
    }

    /**
     * Streams the user's skincare routine steps ordered chronologically from `/users/{uid}/routines`.
     */
    fun observeRoutineSteps(uid: String): Flow<Result<List<RoutineStep>>> = callbackFlow {
        val registration = routinesCollection(uid)
            .orderBy(FIELD_CREATED_AT, Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val steps = snapshot?.documents
                    ?.mapNotNull { it.toRoutineStep() }
                    .orEmpty()
                trySend(Result.success(steps))
            }

        awaitClose { registration.remove() }
    }

    /**
     * Adds a validated skincare routine step under `/users/{uid}/routines/{routineId}`.
     */
    suspend fun addRoutineStep(
        uid: String,
        rawTitle: String,
        category: String,
        timeOfDay: String,
    ) {
        val titleError = AuthInputValidator.validateRoutineTitle(rawTitle)
        require(titleError == null) { titleError.orEmpty() }
        require(AuthInputValidator.isValidRoutineCategory(category)) { "Unsupported category." }
        require(AuthInputValidator.isValidRoutineTime(timeOfDay)) { "Unsupported time of day." }

        val docRef = routinesCollection(uid).document()
        val payload = hashMapOf<String, Any>(
            FIELD_ID to docRef.id,
            FIELD_UID to uid,
            FIELD_TITLE to rawTitle.trim(),
            FIELD_CATEGORY to category,
            FIELD_TIME_OF_DAY to timeOfDay,
            FIELD_COMPLETED to false,
            FIELD_CREATED_AT to FieldValue.serverTimestamp(),
            FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
    }

    /**
     * Toggles the completion state of an existing routine step.
     */
    suspend fun toggleRoutineStep(uid: String, stepId: String, completed: Boolean) {
        routinesCollection(uid)
            .document(stepId)
            .update(
                mapOf(
                    FIELD_COMPLETED to completed,
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                )
            )
            .await()
    }

    /**
     * Deletes an existing routine step owned by [uid].
     */
    suspend fun deleteRoutineStep(uid: String, stepId: String) {
        routinesCollection(uid)
            .document(stepId)
            .delete()
            .await()
    }

    /**
     * Seeds a starter AM/PM routine tailored for Indian climates in a single batch write.
     */
    suspend fun seedStarterRoutine(uid: String) {
        val starterItems = listOf(
            Triple("pH 5.5 Gentle Gel Cleanser", "Cleanser", "AM"),
            Triple("Niacinamide + Zinc Serum", "Treatment", "AM"),
            Triple("Broad-Spectrum SPF 50 PA++++ Fluid", "Sunscreen", "AM"),
            Triple("Mild Hydrating Face Wash", "Cleanser", "PM"),
            Triple("Ceramide Barrier Moisturizer", "Moisturizer", "PM"),
        )

        val batch = db.batch()
        val collection = routinesCollection(uid)
        for ((title, category, timeOfDay) in starterItems) {
            val docRef = collection.document()
            batch.set(
                docRef,
                hashMapOf<String, Any>(
                    FIELD_ID to docRef.id,
                    FIELD_UID to uid,
                    FIELD_TITLE to title,
                    FIELD_CATEGORY to category,
                    FIELD_TIME_OF_DAY to timeOfDay,
                    FIELD_COMPLETED to false,
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                ),
            )
        }
        batch.commit().await()
    }

    private fun routinesCollection(uid: String) =
        db.collection(USERS_COLLECTION).document(uid).collection(ROUTINES_SUBCOLLECTION)

    private fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
        uid = getString(FIELD_UID).orEmpty().ifEmpty { id },
        email = getString(FIELD_EMAIL).orEmpty(),
        displayName = getString(FIELD_DISPLAY_NAME),
        skinType = getString(FIELD_SKIN_TYPE) ?: AuthInputValidator.DEFAULT_SKIN_TYPE,
        cityClimate = getString(FIELD_CITY_CLIMATE) ?: AuthInputValidator.DEFAULT_CITY_CLIMATE,
        createdAt = getTimestamp(FIELD_CREATED_AT),
        updatedAt = getTimestamp(FIELD_UPDATED_AT),
    )

    private fun DocumentSnapshot.toRoutineStep(): RoutineStep? {
        val title = getString(FIELD_TITLE) ?: return null
        return RoutineStep(
            id = getString(FIELD_ID).orEmpty().ifEmpty { id },
            uid = getString(FIELD_UID).orEmpty(),
            title = title,
            category = getString(FIELD_CATEGORY) ?: "Cleanser",
            timeOfDay = getString(FIELD_TIME_OF_DAY) ?: "AM",
            completed = getBoolean(FIELD_COMPLETED) ?: false,
            createdAt = getTimestamp(FIELD_CREATED_AT),
            updatedAt = getTimestamp(FIELD_UPDATED_AT),
        )
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val ROUTINES_SUBCOLLECTION = "routines"
        const val FIELD_ID = "id"
        const val FIELD_UID = "uid"
        const val FIELD_EMAIL = "email"
        const val FIELD_DISPLAY_NAME = "displayName"
        const val FIELD_SKIN_TYPE = "skinType"
        const val FIELD_CITY_CLIMATE = "cityClimate"
        const val FIELD_TITLE = "title"
        const val FIELD_CATEGORY = "category"
        const val FIELD_TIME_OF_DAY = "timeOfDay"
        const val FIELD_COMPLETED = "completed"
        const val FIELD_CREATED_AT = "createdAt"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}
