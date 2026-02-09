package com.rs.campusconnect

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions

object GoogleSessionManager {
	fun signOut(
		context: Context,
		webClientId: String? = null,
		onDone: () -> Unit = {}
	) {
		val optionsBuilder = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
			.requestEmail()
		if (!webClientId.isNullOrBlank()) {
			optionsBuilder.requestIdToken(webClientId)
		}
		val client = GoogleSignIn.getClient(context, optionsBuilder.build())
		client.signOut()
			.addOnCompleteListener {
				client.revokeAccess()
					.addOnCompleteListener { onDone() }
					.addOnFailureListener { onDone() }
			}
			.addOnFailureListener { onDone() }
	}
}
