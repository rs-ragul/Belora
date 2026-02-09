package com.rs.campusconnect

import android.content.Context

object UserOnboardingPrefs {

	private const val PREFS_NAME = "belora_onboarding"
	private const val HOME_TUTORIAL_PREFIX = "home_tutorial_shown_"

	private fun keyForHomeTutorial(uid: String): String = "$HOME_TUTORIAL_PREFIX$uid"

	fun shouldShowHomeTutorial(context: Context, uid: String): Boolean {
		if (uid.isBlank()) return false
		val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
		return !prefs.getBoolean(keyForHomeTutorial(uid), false)
	}

	fun markHomeTutorialShown(context: Context, uid: String) {
		if (uid.isBlank()) return
		val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
		prefs.edit().putBoolean(keyForHomeTutorial(uid), true).apply()
	}
}
