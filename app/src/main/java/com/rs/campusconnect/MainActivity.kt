package com.rs.campusconnect

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import com.google.firebase.auth.FirebaseAuth
import com.rs.campusconnect.ui.theme.BeloraTheme

class MainActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		requestNotificationPermissionIfNeeded()
		val activity = this

		setContent {
			BeloraTheme {
				val registrationManager = remember { RegistrationManager() }
				val isAuthenticated = FirebaseAuth.getInstance().currentUser != null

				NavGraph(
					isAuthenticated = isAuthenticated,
					onNavigateToHome = {
						ProfileRouting.routeAuthenticatedUser(activity)
					},
					registrationManager = registrationManager
				)
			}
		}
	}

	private fun requestNotificationPermissionIfNeeded() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
			checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
		) {
			requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
		}
	}
}
