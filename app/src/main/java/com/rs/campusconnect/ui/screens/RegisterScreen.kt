package com.rs.campusconnect.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.rs.campusconnect.GoogleSessionManager
import com.rs.campusconnect.UsernamePolicy
import com.rs.campusconnect.resolveGoogleWebClientId
import com.rs.campusconnect.ui.animations.shake
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraLogo
import com.rs.campusconnect.ui.components.BeloraPasswordField
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraSecondaryButton
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.GoogleBadgeIcon
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.viewmodels.GoogleAuthFlow
import com.rs.campusconnect.viewmodels.LoginViewModel
import com.rs.campusconnect.viewmodels.ViewModelFactory
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RegisterScreen(
	onNavigateToLogin: () -> Unit,
	onRegisterSuccess: (String?) -> Unit,
	onGoogleSignInSuccess: () -> Unit = {},
	onOpenTerms: () -> Unit = {},
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedContentScope: AnimatedContentScope? = null,
	loginViewModel: LoginViewModel = viewModel(factory = ViewModelFactory()),
	onRegister: (
		name: String,
		username: String,
		email: String,
		password: String,
		confirmPassword: String,
		onResult: (Boolean, String?) -> Unit
	) -> Unit = { _, _, _, _, _, onResult -> onResult(false, "Registration not available") }
) {
	val spacing = LocalSpacing.current
	var fullName by remember { mutableStateOf("") }
	var username by remember { mutableStateOf("") }
	var email by remember { mutableStateOf("") }
	var password by remember { mutableStateOf("") }
	var confirmPassword by remember { mutableStateOf("") }
	var errorMessage by remember { mutableStateOf<String?>(null) }
	var isLoading by remember { mutableStateOf(false) }
	var isGoogleLoading by remember { mutableStateOf(false) }
	var acceptedTerms by remember { mutableStateOf(false) }
	val usernameValidation = remember(username) { UsernamePolicy.validate(username) }
	val showUsernameError = username.isNotBlank() && !usernameValidation.isValid
	val context = LocalContext.current
	val webClientId = remember(context) {
		resolveGoogleWebClientId(context)
	}
	val shakeOffset = remember { Animatable(0f) }
	val offsetX by animateFloatAsState(targetValue = shakeOffset.value, label = "register-offset")
	val scope = rememberCoroutineScope()
	val googleSignInClient = remember(context, webClientId) {
		if (webClientId.isBlank()) {
			null
		} else {
			val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
				.requestIdToken(webClientId)
				.requestEmail()
				.build()
			GoogleSignIn.getClient(context, options)
		}
	}
	val googleLauncher = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.StartActivityForResult()
	) { result ->
		if (result.resultCode != Activity.RESULT_OK) {
			isGoogleLoading = false
			return@rememberLauncherForActivityResult
		}
		try {
			val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
			val account = task.getResult(ApiException::class.java)
			val idToken = account.idToken
			if (idToken.isNullOrBlank()) {
				isGoogleLoading = false
				errorMessage = "Google sign-up failed. Missing token."
				return@rememberLauncherForActivityResult
			}
			loginViewModel.loginWithGoogle(idToken, flow = GoogleAuthFlow.SIGNUP) { success, message ->
				isGoogleLoading = false
				if (success) {
					onGoogleSignInSuccess()
				} else {
					errorMessage = message
				}
			}
		} catch (_: ApiException) {
			isGoogleLoading = false
			errorMessage = "Google sign-up cancelled or failed"
		}
	}

	LaunchedEffect(errorMessage) {
		if (!errorMessage.isNullOrBlank()) {
			scope.launch { shakeOffset.shake() }
		}
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.verticalScroll(rememberScrollState())
				.imePadding()
				.offset(x = offsetX.dp),
			verticalArrangement = Arrangement.spacedBy(spacing.lg),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			BeloraLogo(
				size = 84.dp,
				sharedTransitionScope = sharedTransitionScope,
				animatedContentScope = animatedContentScope
			)

			Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Text(
					text = "Create account",
					style = MaterialTheme.typography.displaySmall,
					color = MaterialTheme.colorScheme.onBackground
				)
				Text(
					text = "Join the trusted campus community.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			AnimatedVisibility(visible = !errorMessage.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
				errorMessage?.let {
					BeloraFeedback(message = it, type = FeedbackType.Error)
				}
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

					BeloraTextField(
						value = email,
						onValueChange = { email = it },
						label = "Email",
						placeholder = "name@university.edu",
						keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Email)
					)

					BeloraPasswordField(
						value = password,
						onValueChange = { password = it },
						label = "Password",
						showStrength = true
					)

					BeloraPasswordField(
						value = confirmPassword,
						onValueChange = { confirmPassword = it },
						label = "Confirm password",
						showStrength = false
					)

					BeloraPrimaryButton(
						label = if (isLoading) "Creating..." else "Create account",
						isLoading = isLoading,
						onClick = {
							if (!usernameValidation.isValid) {
								errorMessage = usernameValidation.errorMessage ?: "Invalid username"
								return@BeloraPrimaryButton
							}
							if (!acceptedTerms) {
								errorMessage = "Please accept Terms and Conditions to continue"
								return@BeloraPrimaryButton
							}
							isLoading = true
							errorMessage = null
							onRegister(fullName, username, email, password, confirmPassword) { success, message ->
								isLoading = false
								if (success) onRegisterSuccess(message) else errorMessage = message
							}
						}
					)

					Row(
						modifier = Modifier.fillMaxWidth(),
						verticalAlignment = Alignment.CenterVertically
					) {
						Checkbox(
							checked = acceptedTerms,
							onCheckedChange = { acceptedTerms = it }
						)
						Text(
							text = "I agree to ",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Text(
							text = "Terms and Conditions",
							style = MaterialTheme.typography.bodySmall,
							color = MaterialTheme.colorScheme.primary,
							modifier = Modifier.clickable { onOpenTerms() }
						)
					}

					BeloraSecondaryButton(
						label = "Sign up with Google",
						isLoading = isGoogleLoading,
						enabled = !isLoading,
						leadingIcon = { GoogleBadgeIcon() },
						onClick = {
							if (isGoogleLoading) return@BeloraSecondaryButton
							if (!acceptedTerms) {
								errorMessage = "Please accept Terms and Conditions to continue"
								return@BeloraSecondaryButton
							}
							if (googleSignInClient == null) {
								errorMessage = "Google Sign-In is not configured in Firebase yet."
								return@BeloraSecondaryButton
							}
							errorMessage = null
							isGoogleLoading = true
							GoogleSessionManager.signOut(context, webClientId) {
								googleLauncher.launch(googleSignInClient.signInIntent)
							}
						}
					)
				}
			}

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.Center,
				verticalAlignment = Alignment.CenterVertically
			) {
				Text(
					text = "Already have an account?",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				TextButton(onClick = onNavigateToLogin) {
					Text("Sign in", style = MaterialTheme.typography.labelLarge)
				}
			}
		}
	}
}
