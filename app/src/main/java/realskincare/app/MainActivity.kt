package realskincare.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import realskincare.app.ui.AuthScreen
import realskincare.app.ui.AuthViewModel
import realskincare.app.ui.HomeScreen
import realskincare.app.ui.theme.RealSkincareTheme

/**
 * Entry Activity initializing Firebase Auth and Cloud Firestore for RealSkinCare.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ensure Firebase Auth and Firestore instances are initialized at startup.
        Firebase.auth
        Firebase.firestore

        setContent {
            RealSkincareTheme {
                RealSkincareApp()
            }
        }
    }
}

@Composable
private fun RealSkincareApp(
    viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    when {
        state.isInitializing -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        state.isSignedIn -> {
            HomeScreen(
                state = state,
                onTimeFilterSelected = viewModel::onTimeFilterSelected,
                onAddRoutineStep = viewModel::addRoutineStep,
                onToggleRoutineStep = viewModel::toggleRoutineStep,
                onDeleteRoutineStep = viewModel::deleteRoutineStep,
                onLoadStarterRoutine = viewModel::loadStarterRoutine,
                onProfileNameChanged = viewModel::onProfileNameDraftChanged,
                onSkinTypeSelected = viewModel::onSkinTypeSelected,
                onCityClimateSelected = viewModel::onCityClimateSelected,
                onSaveProfile = viewModel::saveProfile,
                onSendVerificationEmail = viewModel::sendVerificationEmail,
                onRefreshVerificationStatus = viewModel::refreshEmailVerificationStatus,
                onSignOut = viewModel::signOut,
            )
        }

        else -> {
            AuthScreen(
                state = state,
                onEmailChanged = viewModel::onEmailChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onDisplayNameChanged = viewModel::onDisplayNameChanged,
                onToggleMode = viewModel::toggleAuthMode,
                onForgotPassword = viewModel::sendPasswordReset,
                onSubmit = viewModel::submitAuthForm,
            )
        }
    }
}
