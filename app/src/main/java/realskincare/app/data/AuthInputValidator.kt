package realskincare.app.data

/**
 * Validates user authentication, profile, and skincare routine inputs against both
 * Firebase Auth requirements and the deployed Cloud Firestore security rules constraints.
 */
object AuthInputValidator {
    private val EMAIL_REGEX = Regex("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")

    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_EMAIL_LENGTH = 254
    const val MAX_DISPLAY_NAME_LENGTH = 100
    const val MAX_ROUTINE_TITLE_LENGTH = 80

    val SKIN_TYPES = listOf("Normal", "Dry", "Oily", "Combination", "Sensitive")
    val CITY_CLIMATES = listOf("Humid Coastal", "Dry Heat", "Hard Water", "Moderate")
    val ROUTINE_CATEGORIES = listOf("Cleanser", "Treatment", "Moisturizer", "Sunscreen")
    val ROUTINE_TIMES = listOf("AM", "PM")

    const val DEFAULT_SKIN_TYPE = "Combination"
    const val DEFAULT_CITY_CLIMATE = "Moderate"

    /**
     * Returns an error message if [email] is blank, invalid, or outside allowed bounds; null otherwise.
     */
    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return "Email address is required."
        if (trimmed.length !in 5..MAX_EMAIL_LENGTH || !EMAIL_REGEX.matches(trimmed)) {
            return "Enter a valid email address."
        }
        return null
    }

    /**
     * Returns an error message if [password] is blank or shorter than [MIN_PASSWORD_LENGTH]; null otherwise.
     */
    fun validatePassword(password: String): String? {
        if (password.isEmpty()) return "Password is required."
        if (password.length < MIN_PASSWORD_LENGTH) {
            return "Password must be at least $MIN_PASSWORD_LENGTH characters."
        }
        return null
    }

    /**
     * Normalizes an optional display name by trimming whitespace and converting blanks to null.
     *
     * Deployed Firestore rules reject non-null displayName values that are empty or exceed 100 chars.
     */
    fun normalizeDisplayName(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        return trimmed.takeIf { it.isNotEmpty() }
    }

    /**
     * Returns an error message if a non-blank [displayName] exceeds [MAX_DISPLAY_NAME_LENGTH]; null otherwise.
     */
    fun validateDisplayName(displayName: String?): String? {
        val normalized = normalizeDisplayName(displayName) ?: return null
        if (normalized.length > MAX_DISPLAY_NAME_LENGTH) {
            return "Display name must be $MAX_DISPLAY_NAME_LENGTH characters or fewer."
        }
        return null
    }

    /**
     * Validates a skincare routine step title against Firestore rules (`1..80` chars).
     */
    fun validateRoutineTitle(title: String): String? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return "Step name is required."
        if (trimmed.length > MAX_ROUTINE_TITLE_LENGTH) {
            return "Step name must be $MAX_ROUTINE_TITLE_LENGTH characters or fewer."
        }
        return null
    }

    fun isValidSkinType(value: String): Boolean = value in SKIN_TYPES

    fun isValidCityClimate(value: String): Boolean = value in CITY_CLIMATES

    fun isValidRoutineCategory(value: String): Boolean = value in ROUTINE_CATEGORIES

    fun isValidRoutineTime(value: String): Boolean = value in ROUTINE_TIMES
}
