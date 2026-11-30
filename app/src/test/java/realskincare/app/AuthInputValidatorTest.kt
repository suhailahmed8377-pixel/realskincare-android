package realskincare.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import realskincare.app.data.AuthInputValidator

class AuthInputValidatorTest {

    @Test
    fun validateEmail_acceptsStandardEmail() {
        assertNull(AuthInputValidator.validateEmail("  user@realskincare.in  "))
    }

    @Test
    fun validateEmail_rejectsBlankOrMalformedEmail() {
        assertNotNull(AuthInputValidator.validateEmail("   "))
        assertNotNull(AuthInputValidator.validateEmail("invalid-email"))
        assertNotNull(AuthInputValidator.validateEmail("a@b"))
    }

    @Test
    fun validatePassword_enforcesMinimumLength() {
        assertNotNull(AuthInputValidator.validatePassword(""))
        assertNotNull(AuthInputValidator.validatePassword("12345"))
        assertNull(AuthInputValidator.validatePassword("123456"))
    }

    @Test
    fun normalizeDisplayName_convertsBlankToNullAndTrims() {
        assertNull(AuthInputValidator.normalizeDisplayName(null))
        assertNull(AuthInputValidator.normalizeDisplayName("   "))
        assertEquals("Aisha", AuthInputValidator.normalizeDisplayName("  Aisha  "))
    }

    @Test
    fun validateDisplayName_enforcesMaxLength() {
        val valid = "a".repeat(AuthInputValidator.MAX_DISPLAY_NAME_LENGTH)
        val tooLong = "a".repeat(AuthInputValidator.MAX_DISPLAY_NAME_LENGTH + 1)

        assertNull(AuthInputValidator.validateDisplayName(valid))
        assertNotNull(AuthInputValidator.validateDisplayName(tooLong))
    }

    @Test
    fun validateRoutineTitle_enforcesNonBlankAndBounds() {
        assertNotNull(AuthInputValidator.validateRoutineTitle("   "))
        assertNull(AuthInputValidator.validateRoutineTitle("Gentle Cleanser"))
        assertNotNull(
            AuthInputValidator.validateRoutineTitle(
                "x".repeat(AuthInputValidator.MAX_ROUTINE_TITLE_LENGTH + 1)
            )
        )
    }

    @Test
    fun enumValidators_acceptOnlyAllowedValues() {
        assertTrue(AuthInputValidator.isValidSkinType("Combination"))
        assertFalse(AuthInputValidator.isValidSkinType("Unknown"))
        assertTrue(AuthInputValidator.isValidCityClimate("Humid Coastal"))
        assertFalse(AuthInputValidator.isValidCityClimate("Arctic"))
        assertTrue(AuthInputValidator.isValidRoutineCategory("Sunscreen"))
        assertFalse(AuthInputValidator.isValidRoutineCategory("Toner"))
        assertTrue(AuthInputValidator.isValidRoutineTime("AM"))
        assertFalse(AuthInputValidator.isValidRoutineTime("NOON"))
    }
}
