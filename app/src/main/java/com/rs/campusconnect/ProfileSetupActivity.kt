package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.rs.campusconnect.UsernamePolicy
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraLogo
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.BeloraTertiaryButton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing

class ProfileSetupActivity : ComponentActivity() {

	private val registrationManager = RegistrationManager()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		val currentUser = FirebaseAuth.getInstance().currentUser
		if (currentUser == null) {
			startActivity(Intent(this, LoginActivity::class.java))
			finish()
			return
		}

		setContent {
			BeloraTheme {
				ProfileSetupScreen(
					email = currentUser.email ?: "",
					onComplete = { name, username, onResult ->
						registrationManager.rebuildProfile(name, username, onResult)
					},
					onCancel = {
						FirebaseAuth.getInstance().signOut()
						GoogleSessionManager.signOut(this) {
							val intent = Intent(this, LoginActivity::class.java).apply {
								addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
							}
							startActivity(intent)
							finish()
						}
					},
					onDone = {
						val intent = Intent(this, HomeActivity::class.java).apply {
							addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
						}
						startActivity(intent)
						finish()
					}
				)
			}
		}
	}
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ProfileSetupScreen(
	email: String,
	onComplete: (name: String, username: String, onResult: (Boolean, String?) -> Unit) -> Unit,
	onCancel: () -> Unit,
	onDone: () -> Unit
) {
	val spacing = LocalSpacing.current
	var fullName by remember { mutableStateOf("") }
	var username by remember { mutableStateOf("") }
	var loading by remember { mutableStateOf(false) }
	var feedback by remember { mutableStateOf<Pair<String, FeedbackType>?>(null) }
	val usernameValidation = remember(username) { UsernamePolicy.validate(username) }
	val showUsernameError = username.isNotBlank() && !usernameValidation.isValid

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.verticalScroll(rememberScrollState())
				.imePadding(),
			verticalArrangement = Arrangement.spacedBy(spacing.lg),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			BeloraLogo(size = 78.dp)

			Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Text(
					text = "Complete your profile",
					style = MaterialTheme.typography.headlineMedium,
					color = MaterialTheme.colorScheme.onBackground
				)
				Text(
					text = "Add your details to continue.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			feedback?.let { (message, type) ->
				BeloraFeedback(message = message, type = type)
			}

			BeloraCard(modifier = Modifier.fillMaxWidth()) {
				Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
					BeloraTextField(
						value = fullName,
						onValueChange = { fullName = it },
						label = "Full name",
						placeholder = "Jordan Lewis"
					)

					BeloraTextField(
						value = username,
						onValueChange = { username = it },
						label = "Username",
						placeholder = "jordan_l",
						isError = showUsernameError,
						errorMessage = if (showUsernameError) usernameValidation.errorMessage else null,
						textStyle = MaterialTheme.typography.bodyLarge.copy(
							color = if (showUsernameError) {
								MaterialTheme.colorScheme.error
							} else {
								MaterialTheme.colorScheme.onSurface
							}
						),
						supportingText = {
							Text(
								text = "4-20 chars, start with a letter, use letters/numbers/_",
								style = MaterialTheme.typography.labelSmall,
								color = MaterialTheme.colorScheme.onSurfaceVariant
							)
						}
					)

					Text(
						text = email,
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)

					Row(
						modifier = Modifier.fillMaxWidth(),
						horizontalArrangement = Arrangement.spacedBy(spacing.sm)
					) {
						BeloraTertiaryButton(
							label = "Cancel",
							modifier = Modifier.weight(1f),
							onClick = onCancel
						)
						BeloraPrimaryButton(
							label = if (loading) "Saving..." else "Save and continue",
							isLoading = loading,
							modifier = Modifier.weight(1f),
							onClick = {
								if (!usernameValidation.isValid) {
									feedback = (usernameValidation.errorMessage ?: "Invalid username") to FeedbackType.Error
									return@BeloraPrimaryButton
								}
								loading = true
								feedback = null
								onComplete(fullName, username) { success, message ->
									loading = false
									if (success) {
										onDone()
									} else {
										feedback = (message ?: "Could not save profile") to FeedbackType.Error
									}
								}
							}
						)
					}
				}
			}
		}
	}
}
