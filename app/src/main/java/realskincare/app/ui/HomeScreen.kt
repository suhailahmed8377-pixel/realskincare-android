package realskincare.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import realskincare.app.data.AuthInputValidator
import realskincare.app.data.RoutineStep
import realskincare.app.data.SkincareGuidesCatalog
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Authenticated home hub with Daily Routine Tracker, Indian Skincare Guides, and Skin Profile.
 */
@Composable
fun HomeScreen(
    state: AuthUiState,
    onTimeFilterSelected: (String) -> Unit,
    onAddRoutineStep: (title: String, category: String, timeOfDay: String) -> Unit,
    onToggleRoutineStep: (RoutineStep) -> Unit,
    onDeleteRoutineStep: (RoutineStep) -> Unit,
    onLoadStarterRoutine: () -> Unit,
    onProfileNameChanged: (String) -> Unit,
    onSkinTypeSelected: (String) -> Unit,
    onCityClimateSelected: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onSendVerificationEmail: () -> Unit,
    onRefreshVerificationStatus: () -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddStepDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("AM/PM", style = MaterialTheme.typography.labelSmall) },
                    label = { Text("Routine") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("SPF", style = MaterialTheme.typography.labelSmall) },
                    label = { Text("Guides") },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("YOU", style = MaterialTheme.typography.labelSmall) },
                    label = { Text("Profile") },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusFeedbackBanners(state = state)

            when (selectedTab) {
                0 -> RoutineTab(
                    state = state,
                    onTimeFilterSelected = onTimeFilterSelected,
                    onOpenAddStep = { showAddStepDialog = true },
                    onToggleRoutineStep = onToggleRoutineStep,
                    onDeleteRoutineStep = onDeleteRoutineStep,
                    onLoadStarterRoutine = onLoadStarterRoutine,
                )

                1 -> GuidesTab()

                else -> ProfileTab(
                    state = state,
                    onProfileNameChanged = onProfileNameChanged,
                    onSkinTypeSelected = onSkinTypeSelected,
                    onCityClimateSelected = onCityClimateSelected,
                    onSaveProfile = onSaveProfile,
                    onSendVerificationEmail = onSendVerificationEmail,
                    onRefreshVerificationStatus = onRefreshVerificationStatus,
                    onSignOut = onSignOut,
                )
            }
        }
    }

    if (showAddStepDialog) {
        AddRoutineStepDialog(
            initialTimeOfDay = state.selectedTimeFilter,
            onDismiss = { showAddStepDialog = false },
            onConfirm = { title, category, timeOfDay ->
                onAddRoutineStep(title, category, timeOfDay)
                showAddStepDialog = false
            },
        )
    }
}

@Composable
private fun StatusFeedbackBanners(state: AuthUiState) {
    if (state.statusMessage != null) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = state.statusMessage,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }

    if (state.errorMessage != null) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = state.errorMessage,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

@Composable
private fun RoutineTab(
    state: AuthUiState,
    onTimeFilterSelected: (String) -> Unit,
    onOpenAddStep: () -> Unit,
    onToggleRoutineStep: (RoutineStep) -> Unit,
    onDeleteRoutineStep: (RoutineStep) -> Unit,
    onLoadStarterRoutine: () -> Unit,
) {
    val greetingName = state.userProfile?.displayName?.takeIf { it.isNotBlank() } ?: "there"
    val filteredSteps = state.routineSteps.filter { it.timeOfDay == state.selectedTimeFilter }

    Text(
        text = "Hello, $greetingName",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "${state.skinTypeDraft} skin • ${state.cityClimateDraft} climate",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuthInputValidator.ROUTINE_TIMES.forEach { time ->
                FilterChip(
                    selected = state.selectedTimeFilter == time,
                    onClick = { onTimeFilterSelected(time) },
                    label = { Text(if (time == "AM") "Morning (AM)" else "Evening (PM)") },
                )
            }
        }

        Button(
            onClick = onOpenAddStep,
            enabled = !state.isUpdatingRoutine,
        ) {
            Text("+ Add")
        }
    }

    if (state.routineSteps.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Build your daily routine",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Your steps sync automatically to Cloud Firestore. Start with an evidence-based Indian AM/PM template or add your own.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = onLoadStarterRoutine,
                    enabled = !state.isUpdatingRoutine,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isUpdatingRoutine) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("Load Recommended Starter Routine")
                    }
                }
            }
        }
        return
    }

    if (filteredSteps.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Text(
                text = "No ${state.selectedTimeFilter} steps yet. Tap + Add above to create one.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    filteredSteps.forEach { step ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = step.completed,
                    onCheckedChange = { onToggleRoutineStep(step) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "${step.category} • ${step.timeOfDay}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { onDeleteRoutineStep(step) }) {
                    Text("Remove")
                }
            }
        }
    }
}

@Composable
private fun GuidesTab() {
    val context = LocalContext.current

    Text(
        text = "Evidence-Based Indian Guides",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = "Practical skincare advice for Indian weather, UV, and real budgets.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SkincareGuidesCatalog.guides.forEach { guide ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = guide.badge.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(guide.url))
                        context.startActivity(intent)
                    },
                ) {
                    Text("Read full guide on RealSkinCare.in")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileTab(
    state: AuthUiState,
    onProfileNameChanged: (String) -> Unit,
    onSkinTypeSelected: (String) -> Unit,
    onCityClimateSelected: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onSendVerificationEmail: () -> Unit,
    onRefreshVerificationStatus: () -> Unit,
    onSignOut: () -> Unit,
) {
    Text(
        text = "Your Skin Profile",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Email: ${state.userProfile?.email ?: state.currentUserEmail.orEmpty()}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = if (state.isEmailVerified) {
                    "Email status: Verified"
                } else {
                    "Email status: Not yet verified"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state.isEmailVerified) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
            Text(
                text = "Created: ${formatTimestamp(state.userProfile?.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Updated: ${formatTimestamp(state.userProfile?.updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
            )

            if (!state.isEmailVerified) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onSendVerificationEmail) {
                        Text("Send Verification Email")
                    }
                    TextButton(onClick = onRefreshVerificationStatus) {
                        Text("Refresh")
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = state.profileNameDraft,
        onValueChange = onProfileNameChanged,
        label = { Text("Display Name") },
        singleLine = true,
        enabled = !state.isSavingProfile,
        modifier = Modifier.fillMaxWidth(),
    )

    Text(
        text = "Skin Type",
        style = MaterialTheme.typography.titleSmall,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AuthInputValidator.SKIN_TYPES.forEach { skinType ->
            FilterChip(
                selected = state.skinTypeDraft == skinType,
                onClick = { onSkinTypeSelected(skinType) },
                label = { Text(skinType) },
            )
        }
    }

    Text(
        text = "Climate & Water",
        style = MaterialTheme.typography.titleSmall,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AuthInputValidator.CITY_CLIMATES.forEach { climate ->
            FilterChip(
                selected = state.cityClimateDraft == climate,
                onClick = { onCityClimateSelected(climate) },
                label = { Text(climate) },
            )
        }
    }

    Button(
        onClick = onSaveProfile,
        enabled = !state.isSavingProfile,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        if (state.isSavingProfile) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text("Save Profile to Firestore")
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Text("Sign Out")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRoutineStepDialog(
    initialTimeOfDay: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, timeOfDay: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AuthInputValidator.ROUTINE_CATEGORIES.first()) }
    var timeOfDay by remember { mutableStateOf(initialTimeOfDay) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Skincare Step") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Product or Step Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Time of Day", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuthInputValidator.ROUTINE_TIMES.forEach { time ->
                        FilterChip(
                            selected = timeOfDay == time,
                            onClick = { timeOfDay = time },
                            label = { Text(time) },
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AuthInputValidator.ROUTINE_CATEGORIES.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, category, timeOfDay) },
                enabled = title.trim().isNotEmpty(),
            ) {
                Text("Add Step")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "Syncing..."
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(timestamp.toDate())
}
