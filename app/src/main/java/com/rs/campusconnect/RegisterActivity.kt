package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import com.rs.campusconnect.ui.screens.RegisterScreen
import com.rs.campusconnect.ui.theme.BeloraTheme

@OptIn(ExperimentalSharedTransitionApi::class)
class RegisterActivity : ComponentActivity() {

	private val registrationManager = RegistrationManager()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContent {
			BeloraTheme {
				RegisterScreen(
					onNavigateToLogin = {
						startActivity(Intent(this, LoginActivity::class.java))
						finish()
					},
					onRegisterSuccess = { message ->
						if (!message.isNullOrBlank()) {
							Toast.makeText(this, message, Toast.LENGTH_LONG).show()
						}
						startActivity(Intent(this, LoginActivity::class.java))
						finish()
					},
					onGoogleSignInSuccess = {
						ProfileRouting.routeAuthenticatedUser(this)
					},
					onOpenTerms = {
						startActivity(Intent(this, TermsAndConditionsActivity::class.java))
					},
					onRegister = { name, username, email, password, confirmPassword, onResult ->
						registrationManager.register(name, username, email, password, confirmPassword, onResult)
					}
				)
			}
		}
	}
}
