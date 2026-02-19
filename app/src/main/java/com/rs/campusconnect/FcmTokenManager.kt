package com.rs.campusconnect

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

object FcmTokenManager {
	private const val PREFS_NAME = "belora_fcm"
	private const val KEY_TOKEN = "fcm_token"

	fun register(context: Context) {
		val user = FirebaseAuth.getInstance().currentUser ?: return
		FirebaseMessaging.getInstance().token
			.addOnSuccessListener { token ->
				if (token.isNullOrBlank()) return@addOnSuccessListener
				val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
				val oldToken = prefs.getString(KEY_TOKEN, null)
				if (oldToken != null && oldToken != token) {
					deleteToken(user.uid, oldToken)
				}
				saveToken(user.uid, token)
				prefs.edit().putString(KEY_TOKEN, token).apply()
			}
			.addOnFailureListener { e ->
				Log.w("FcmTokenManager", "Token fetch failed", e)
			}
	}

	fun unregister(context: Context) {
		val user = FirebaseAuth.getInstance().currentUser ?: return
		val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
		val token = prefs.getString(KEY_TOKEN, null) ?: return
		deleteToken(user.uid, token)
		prefs.edit().remove(KEY_TOKEN).apply()
	}

	fun onNewToken(context: Context, token: String) {
		val user = FirebaseAuth.getInstance().currentUser ?: return
		if (token.isBlank()) return
		val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
		val oldToken = prefs.getString(KEY_TOKEN, null)
		if (oldToken != null && oldToken != token) {
			deleteToken(user.uid, oldToken)
		}
		saveToken(user.uid, token)
		prefs.edit().putString(KEY_TOKEN, token).apply()
	}

	private fun saveToken(userId: String, token: String) {
		val db = FirebaseFirestore.getInstance()
		db.collection("users").document(userId)
			.collection("fcmTokens").document(token)
			.set(
				hashMapOf(
					"token" to token,
					"platform" to "android",
					"updatedAt" to FieldValue.serverTimestamp(),
					"appVersion" to BuildConfig.VERSION_NAME
				)
			)
			.addOnFailureListener { e ->
				Log.w("FcmTokenManager", "Failed to save token", e)
			}
	}

	private fun deleteToken(userId: String, token: String) {
		val db = FirebaseFirestore.getInstance()
		db.collection("users").document(userId)
			.collection("fcmTokens").document(token)
			.delete()
			.addOnFailureListener { e ->
				Log.w("FcmTokenManager", "Failed to delete token", e)
			}
	}
}
