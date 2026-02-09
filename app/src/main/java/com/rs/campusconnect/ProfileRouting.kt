package com.rs.campusconnect

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

object ProfileRouting {

	fun routeToProfileSetup(activity: Activity) {
		activity.startActivity(Intent(activity, ProfileSetupActivity::class.java).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
		})
		activity.finish()
	}

	fun routeAuthenticatedUser(activity: Activity) {
		val currentUser = FirebaseAuth.getInstance().currentUser
		if (currentUser == null) {
			activity.startActivity(Intent(activity, MainActivity::class.java).apply {
				addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
			})
			activity.finish()
			return
		}

		val userRef = FirebaseFirestore.getInstance().collection("users").document(currentUser.uid)
		userRef.get(Source.SERVER)
			.addOnSuccessListener { doc ->
				val needsProfileSetup = ProfileCompletionPolicy.needsSetup(doc)

				val target = if (needsProfileSetup) {
					ProfileSetupActivity::class.java
				} else {
					HomeActivity::class.java
				}
				activity.startActivity(Intent(activity, target).apply {
					addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
				})
				activity.finish()
			}
			.addOnFailureListener { e ->
				Log.w("ProfileRouting", "Server profile check failed, using cached doc", e)
				userRef.get()
					.addOnSuccessListener { cached ->
						if (ProfileCompletionPolicy.needsSetup(cached)) {
							routeToProfileSetup(activity)
						} else {
							activity.startActivity(Intent(activity, HomeActivity::class.java).apply {
								addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
							})
							activity.finish()
						}
					}
					.addOnFailureListener {
						routeToProfileSetup(activity)
					}
			}
	}
}
