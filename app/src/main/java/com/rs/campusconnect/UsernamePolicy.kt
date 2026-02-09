package com.rs.campusconnect

data class UsernameValidation(
	val isValid: Boolean,
	val errorMessage: String? = null
)

object UsernamePolicy {

	private const val MIN_LENGTH = 4
	private const val MAX_LENGTH = 20

	fun validate(raw: String): UsernameValidation {
		val username = raw.trim()

		if (username.isBlank()) {
			return UsernameValidation(false, "Username is required")
		}

		if (username.length < MIN_LENGTH || username.length > MAX_LENGTH) {
			return UsernameValidation(
				false,
				"Invalid username. Use 4-20 characters."
			)
		}

		if (!username.first().isLetter()) {
			return UsernameValidation(
				false,
				"Invalid username. It must start with a letter."
			)
		}

		if (!username.all { it.isLetterOrDigit() || it == '_' }) {
			return UsernameValidation(
				false,
				"Invalid username. Use only letters, numbers, and underscore."
			)
		}

		return UsernameValidation(true, null)
	}
}
