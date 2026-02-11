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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.GoogleSessionManager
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
fun LoginScreen(
	onNavigateToRegister: () -> Unit,
	onLoginSuccess: () -> Unit,
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedContentScope: AnimatedContentScope? = null,
	viewModel: LoginViewModel = viewModel(factory = ViewModelFactory())
) {
	val spacing = LocalSpacing.current
	var email by remember { mutableStateOf("") }
	var password by remember { mutableStateOf("") }
	var errorMessage by remember { mutableStateOf<String?>(null) }
	var infoMessage by remember { mutableStateOf<String?>(null) }
	var isLoading by remember { mutableStateOf(false) }
	var isResending by remember { mutableStateOf(false) }
	var showResend by remember { mutableStateOf(false) }
	var isGoogleLoading by remember { mutableStateOf(false) }
	val context = LocalContext.current
	val uriHandler = LocalUriHandler.current
	val webClientId = remember(context) {
		resolveGoogleWebClientId(context)
	}
	val shakeOffset = remember { Animatable(0f) }
	val offsetX by animateFloatAsState(targetValue = shakeOffset.value, label = "login-offset")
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
				errorMessage = "Google sign-in failed. Missing token."
				return@rememberLauncherForActivityResult
			}

			val accountEmail = account.email?.trim().orEmpty()
			if (accountEmail.isBlank()) {
				isGoogleLoading = false
				errorMessage = "Google sign-in failed. Missing email."
				return@rememberLauncherForActivityResult
			}

			FirebaseFirestore.getInstance()
				.collection("users")
				.whereEqualTo("email", accountEmail)
				.limit(1)
				.get()
				.addOnSuccessListener { docs ->
					if (docs.isEmpty) {
						isGoogleLoading = false
						errorMessage = "Complete registration first. Use Sign up with Google."
						FirebaseAuth.getInstance().signOut()
						GoogleSessionManager.signOut(context, webClientId) { }
						return@addOnSuccessListener
					}

					viewModel.loginWithGoogle(idToken, flow = GoogleAuthFlow.LOGIN) { success, message ->
						isGoogleLoading = false
						if (success) {
							onLoginSuccess()
						} else {
							errorMessage = message
						}
					}
				}
				.addOnFailureListener {
					isGoogleLoading = false
					errorMessage = "Unable to verify account. Please try again."
				}
		} catch (_: ApiException) {
			isGoogleLoading = false
			errorMessage = "Google sign-in cancelled or failed"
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
				.offset(x = offsetX.dp),
			verticalArrangement = Arrangement.spacedBy(spacing.lg),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			BeloraLogo(
				size = 88.dp,
				sharedTransitionScope = sharedTransitionScope,
				animatedContentScope = animatedContentScope
			)

			Column(horizontalAlignment = Alignment.CenterHorizontally) {
				Text(
					text = "Welcome back",
					style = MaterialTheme.typography.displaySmall,
					color = MaterialTheme.colorScheme.onBackground
				)
				Text(
					text = "Sign in to reunite items with their owners.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}

			AnimatedVisibility(
				visible = !errorMessage.isNullOrBlank(),
				enter = fadeIn(),
				exit = fadeOut()
			) {
				errorMessage?.let {
					BeloraFeedback(message = it, type = FeedbackType.Error)
				}
			}

			if (!errorMessage.isNullOrBlank() && errorMessage!!.contains("suspended", ignoreCase = true)) {
				Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
					Text(
						text = "Need ",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					Text(
						text = "help",
						style = MaterialTheme.typography.labelLarge,
						color = MaterialTheme.colorScheme.primary,
						modifier = Modifier.clickable {
							uriHandler.openUri("https://rscreationstech.vercel.app/contact")
						}
					)
					Text(
						text = "?",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}

			AnimatedVisibility(
				visible = !infoMessage.isNullOrBlank(),
				enter = fadeIn(),
				exit = fadeOut()
			) {
				infoMessage?.let {
					BeloraFeedback(message = it, type = FeedbackType.Success)
				}
			}

			BeloraCard(
				modifier = Modifier.fillMaxWidth()
			) {
				Column(
					verticalArrangement = Arrangement.spacedBy(spacing.md)
				) {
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
						showStrength = false
					)

					BeloraPrimaryButton(
						label = if (isLoading) "Signing in..." else "Sign in",
						isLoading = isLoading,
						onClick = {
							isLoading = true
							errorMessage = null
							infoMessage = null
							showResend = false
							viewModel.login(email, password) { success, message ->
								isLoading = false
								if (success) {
									onLoginSuccess()
								} else {
									errorMessage = message
									showResend = message.contains("verify your email", ignoreCase = true)
								}
							}
						}
					)

					BeloraSecondaryButton(
						label = "Continue with Google",
						isLoading = isGoogleLoading,
						enabled = !isLoading,
						leadingIcon = { GoogleBadgeIcon() },
						onClick = {
							if (isGoogleLoading) return@BeloraSecondaryButton
							if (googleSignInClient == null) {
								errorMessage = "Google Sign-In is not configured in Firebase yet."
								return@BeloraSecondaryButton
							}
							errorMessage = null
							infoMessage = null
							showResend = false
							isGoogleLoading = true
							GoogleSessionManager.signOut(context, webClientId) {
								googleLauncher.launch(googleSignInClient.signInIntent)
							}
						}
					)

					AnimatedVisibility(visible = showResend) {
						TextButton(
							onClick = {
								isResending = true
								infoMessage = null
								viewModel.resendVerificationEmail(email, password) { success, message ->
									isResending = false
									if (success) {
										errorMessage = null
										infoMessage = message
										showResend = false
									} else {
										errorMessage = message
									}
								}
							},
							enabled = !isResending
						) {
							Text(if (isResending) "Sending..." else "Resend verification email")
						}
					}
				}
			}

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.Center,
				verticalAlignment = Alignment.CenterVertically
			) {
				Text(
					text = "New here?",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				TextButton(onClick = onNavigateToRegister) {
					Text("Create account", style = MaterialTheme.typography.labelLarge)
				}
			}
		}
	}
}
