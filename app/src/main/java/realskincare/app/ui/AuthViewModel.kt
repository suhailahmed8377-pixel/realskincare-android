package realskincare.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import realskincare.app.data.AuthInputValidator
import realskincare.app.data.AuthRepository
import realskincare.app.data.RoutineStep
import realskincare.app.data.UserProfile
import realskincare.app.data.UserRepository

/**
 * UI state for Email/Password authentication, Firestore profile, and skincare routine management.
 */
data class AuthUiState(
    val isInitializing: Boolean = true,
    val isSignUpMode: Boolean = false,
    val emailInput: String = "",
    val passwordInput: String = "",
    val displayNameInput: String = "",
    val isSubmitting: Boolean = false,
    val isSavingProfile: Boolean = false,
    val isUpdatingRoutine: Boolean = false,
    val currentUserUid: String? = null,
    val currentUserEmail: String? = null,
    val isEmailVerified: Boolean = false,
    val userProfile: UserProfile? = null,
    val profileNameDraft: String = "",
    val skinTypeDraft: String = AuthInputValidator.DEFAULT_SKIN_TYPE,
    val cityClimateDraft: String = AuthInputValidator.DEFAULT_CITY_CLIMATE,
    val routineSteps: List<RoutineStep> = emptyList(),
    val selectedTimeFilter: String = "AM",
    val errorMessage: String? = null,
    val statusMessage: String? = null,
) {
    val isSignedIn: Boolean get() = currentUserUid != null
}

/**
 * Coordinates Email/Password authentication and live Cloud Firestore sync for RealSkinCare.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var profileObserverJob: Job? = null
    private var routinesObserverJob: Job? = null
    private var lastObservedUid: String? = null

    init {
        observeAuthenticationState()
    }

    private fun observeAuthenticationState() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { user ->
                handleAuthStateChange(user)
            }
        }
    }

    private fun handleAuthStateChange(user: FirebaseUser?) {
        if (user == null) {
            profileObserverJob?.cancel()
            routinesObserverJob?.cancel()
            profileObserverJob = null
            routinesObserverJob = null
            lastObservedUid = null
            _uiState.update {
                it.copy(
                    isInitializing = false,
                    currentUserUid = null,
                    currentUserEmail = null,
                    isEmailVerified = false,
                    userProfile = null,
                    profileNameDraft = "",
                    skinTypeDraft = AuthInputValidator.DEFAULT_SKIN_TYPE,
                    cityClimateDraft = AuthInputValidator.DEFAULT_CITY_CLIMATE,
                    routineSteps = emptyList(),
                )
            }
            return
        }

        val uidChanged = lastObservedUid != user.uid
        lastObservedUid = user.uid
        _uiState.update {
            it.copy(
                isInitializing = false,
                currentUserUid = user.uid,
                currentUserEmail = user.email,
                isEmailVerified = user.isEmailVerified,
            )
        }

        if (uidChanged) {
            startObservingUserData(user)
        }
    }

    private fun startObservingUserData(user: FirebaseUser) {
        profileObserverJob?.cancel()
        routinesObserverJob?.cancel()

        profileObserverJob = viewModelScope.launch {
            runCatching { userRepository.ensureUserProfile(user) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
                }

            userRepository.observeUserProfile(user.uid).collect { result ->
                result.onSuccess { profile ->
                    _uiState.update { state ->
                        if (profile == null) {
                            state.copy(userProfile = null)
                        } else {
                            state.copy(
                                userProfile = profile,
                                profileNameDraft = profile.displayName.orEmpty(),
                                skinTypeDraft = profile.skinType,
                                cityClimateDraft = profile.cityClimate,
                            )
                        }
                    }
                }.onFailure { error ->
                    _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
                }
            }
        }

        routinesObserverJob = viewModelScope.launch {
            userRepository.observeRoutineSteps(user.uid).collect { result ->
                result.onSuccess { steps ->
                    _uiState.update { it.copy(routineSteps = steps) }
                }.onFailure { error ->
                    _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
                }
            }
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(emailInput = value, errorMessage = null, statusMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, errorMessage = null, statusMessage = null) }
    }

    fun onDisplayNameChanged(value: String) {
        _uiState.update { it.copy(displayNameInput = value, errorMessage = null, statusMessage = null) }
    }

    fun onProfileNameDraftChanged(value: String) {
        _uiState.update { it.copy(profileNameDraft = value, errorMessage = null, statusMessage = null) }
    }

    fun onSkinTypeSelected(skinType: String) {
        _uiState.update { it.copy(skinTypeDraft = skinType, errorMessage = null, statusMessage = null) }
    }

    fun onCityClimateSelected(climate: String) {
        _uiState.update { it.copy(cityClimateDraft = climate, errorMessage = null, statusMessage = null) }
    }

    fun onTimeFilterSelected(timeOfDay: String) {
        _uiState.update { it.copy(selectedTimeFilter = timeOfDay, errorMessage = null, statusMessage = null) }
    }

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                isSignUpMode = !it.isSignUpMode,
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    fun submitAuthForm() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val emailError = AuthInputValidator.validateEmail(state.emailInput)
        if (emailError != null) {
            _uiState.update { it.copy(errorMessage = emailError) }
            return
        }

        val passwordError = AuthInputValidator.validatePassword(state.passwordInput)
        if (passwordError != null) {
            _uiState.update { it.copy(errorMessage = passwordError) }
            return
        }

        if (state.isSignUpMode) {
            val nameError = AuthInputValidator.validateDisplayName(state.displayNameInput)
            if (nameError != null) {
                _uiState.update { it.copy(errorMessage = nameError) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            try {
                if (state.isSignUpMode) {
                    val user = authRepository.signUpWithEmail(
                        email = state.emailInput,
                        password = state.passwordInput,
                        displayName = state.displayNameInput,
                    )
                    userRepository.ensureUserProfile(
                        user = user,
                        preferredDisplayName = state.displayNameInput,
                    )
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            passwordInput = "",
                            statusMessage = "Account created and synced with Firestore.",
                        )
                    }
                } else {
                    val user = authRepository.signInWithEmail(
                        email = state.emailInput,
                        password = state.passwordInput,
                    )
                    userRepository.ensureUserProfile(user = user)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            passwordInput = "",
                            statusMessage = "Signed in successfully.",
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = formatFirebaseError(error),
                    )
                }
            }
        }
    }

    fun sendPasswordReset() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val emailError = AuthInputValidator.validateEmail(state.emailInput)
        if (emailError != null) {
            _uiState.update { it.copy(errorMessage = "Enter your email first to receive a reset link.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            try {
                authRepository.sendPasswordResetEmail(state.emailInput)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        statusMessage = "Password reset email sent to ${state.emailInput.trim()}.",
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = formatFirebaseError(error),
                    )
                }
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            try {
                authRepository.sendEmailVerification()
                _uiState.update {
                    it.copy(statusMessage = "Verification link sent to your email address.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
            }
        }
    }

    fun refreshEmailVerificationStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            try {
                val refreshed = authRepository.reloadCurrentUser()
                val verified = refreshed?.isEmailVerified == true
                _uiState.update {
                    it.copy(
                        isEmailVerified = verified,
                        statusMessage = if (verified) {
                            "Email address verified."
                        } else {
                            "Email is still unverified. Check your inbox and tap again."
                        },
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
            }
        }
    }

    fun saveProfile() {
        val state = _uiState.value
        val uid = state.currentUserUid ?: return
        if (state.isSavingProfile) return

        val nameError = AuthInputValidator.validateDisplayName(state.profileNameDraft)
        if (nameError != null) {
            _uiState.update { it.copy(errorMessage = nameError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, errorMessage = null, statusMessage = null) }
            try {
                userRepository.updateProfile(
                    uid = uid,
                    rawDisplayName = state.profileNameDraft,
                    skinType = state.skinTypeDraft,
                    cityClimate = state.cityClimateDraft,
                )
                authRepository.updateAuthDisplayName(state.profileNameDraft)
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        statusMessage = "Skin profile saved to Firestore.",
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        errorMessage = formatFirebaseError(error),
                    )
                }
            }
        }
    }

    fun addRoutineStep(title: String, category: String, timeOfDay: String) {
        val uid = _uiState.value.currentUserUid ?: return
        val titleError = AuthInputValidator.validateRoutineTitle(title)
        if (titleError != null) {
            _uiState.update { it.copy(errorMessage = titleError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingRoutine = true, errorMessage = null, statusMessage = null) }
            try {
                userRepository.addRoutineStep(uid, title, category, timeOfDay)
                _uiState.update {
                    it.copy(
                        isUpdatingRoutine = false,
                        selectedTimeFilter = timeOfDay,
                        statusMessage = "Routine step added.",
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingRoutine = false,
                        errorMessage = formatFirebaseError(error),
                    )
                }
            }
        }
    }

    fun toggleRoutineStep(step: RoutineStep) {
        val uid = _uiState.value.currentUserUid ?: return
        viewModelScope.launch {
            try {
                userRepository.toggleRoutineStep(uid, step.id, !step.completed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
            }
        }
    }

    fun deleteRoutineStep(step: RoutineStep) {
        val uid = _uiState.value.currentUserUid ?: return
        viewModelScope.launch {
            try {
                userRepository.deleteRoutineStep(uid, step.id)
                _uiState.update { it.copy(statusMessage = "Removed \"${step.title}\".") }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(errorMessage = formatFirebaseError(error)) }
            }
        }
    }

    fun loadStarterRoutine() {
        val uid = _uiState.value.currentUserUid ?: return
        if (_uiState.value.isUpdatingRoutine) return

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingRoutine = true, errorMessage = null, statusMessage = null) }
            try {
                userRepository.seedStarterRoutine(uid)
                _uiState.update {
                    it.copy(
                        isUpdatingRoutine = false,
                        statusMessage = "Starter AM/PM skincare routine loaded.",
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingRoutine = false,
                        errorMessage = formatFirebaseError(error),
                    )
                }
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.update {
            it.copy(
                passwordInput = "",
                errorMessage = null,
                statusMessage = null,
            )
        }
    }

    private fun formatFirebaseError(error: Throwable): String {
        if (error is FirebaseAuthException) {
            return when (error.errorCode) {
                "ERROR_INVALID_EMAIL" -> "The email address format is invalid."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    "Invalid email or password."
                "ERROR_USER_NOT_FOUND" -> "No account found with this email."
                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "An account with this email already exists."
                "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
                else -> error.localizedMessage ?: "Authentication failed."
            }
        }
        return error.localizedMessage ?: "An unexpected error occurred."
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(
                    authRepository = AuthRepository(),
                    userRepository = UserRepository(),
                ) as T
            }
        }
    }
}
