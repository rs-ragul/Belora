package com.rs.campusconnect.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.theme.LocalSpacing

@Composable
fun BeloraTextField(
	value: String,
	onValueChange: (String) -> Unit,
	label: String,
	modifier: Modifier = Modifier,
	placeholder: String? = null,
	leadingIcon: (@Composable (() -> Unit))? = null,
	trailingIcon: (@Composable (() -> Unit))? = null,
	isError: Boolean = false,
	errorMessage: String? = null,
	singleLine: Boolean = true,
	supportingText: (@Composable (() -> Unit))? = null,
	textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
	visualTransformation: VisualTransformation = VisualTransformation.None,
	keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
	interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
	val spacing = LocalSpacing.current
	Column(modifier = modifier.fillMaxWidth()) {
	OutlinedTextField(
		value = value,
		onValueChange = onValueChange,
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 56.dp)
			.padding(vertical = spacing.xs),
		singleLine = singleLine,
		isError = isError,
		label = { Text(label) },
		placeholder = { placeholder?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
		textStyle = textStyle,
		leadingIcon = leadingIcon,
		trailingIcon = trailingIcon,
		visualTransformation = visualTransformation,
		keyboardOptions = keyboardOptions,
		interactionSource = interactionSource,
		shape = MaterialTheme.shapes.large,
		colors = OutlinedTextFieldDefaults.colors(
			focusedContainerColor = MaterialTheme.colorScheme.surface,
			unfocusedContainerColor = MaterialTheme.colorScheme.surface,
			focusedBorderColor = MaterialTheme.colorScheme.primary,
			unfocusedBorderColor = MaterialTheme.colorScheme.outline,
			errorBorderColor = MaterialTheme.colorScheme.error,
			focusedLabelColor = MaterialTheme.colorScheme.primary,
			unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
			cursorColor = MaterialTheme.colorScheme.primary
		)
	)
		when {
			isError && !errorMessage.isNullOrBlank() -> {
				Text(
					text = errorMessage,
					color = MaterialTheme.colorScheme.error,
					style = MaterialTheme.typography.bodySmall,
					modifier = Modifier.padding(horizontal = spacing.xs)
				)
			}
			supportingText != null -> supportingText()
		}
	}
}

enum class PasswordStrength(val label: String) {
	Weak("Weak"),
	Medium("Medium"),
	Strong("Strong")
}

private fun evaluatePasswordStrength(password: String): PasswordStrength {
	val hasUpper = password.any { it.isUpperCase() }
	val hasLower = password.any { it.isLowerCase() }
	val hasDigit = password.any { it.isDigit() }
	val hasSymbol = password.any { !it.isLetterOrDigit() }

	val score = listOf(hasUpper, hasLower, hasDigit, hasSymbol).count { it } + (password.length / 4)
	return when {
		score >= 5 -> PasswordStrength.Strong
		score >= 3 -> PasswordStrength.Medium
		else -> PasswordStrength.Weak
	}
}

@Composable
fun BeloraPasswordField(
	value: String,
	onValueChange: (String) -> Unit,
	label: String,
	modifier: Modifier = Modifier,
	isError: Boolean = false,
	errorMessage: String? = null,
	showStrength: Boolean = true
) {
	var isVisible by remember { mutableStateOf(false) }
	val spacing = LocalSpacing.current
	val strength = evaluatePasswordStrength(value)
	val strengthColor = when (strength) {
		PasswordStrength.Weak -> MaterialTheme.colorScheme.error
		PasswordStrength.Medium -> MaterialTheme.colorScheme.tertiary
		PasswordStrength.Strong -> MaterialTheme.colorScheme.secondary
	}

	Column(modifier = modifier.fillMaxWidth()) {
		BeloraTextField(
			value = value,
			onValueChange = onValueChange,
			label = label,
			isError = isError,
			errorMessage = errorMessage,
			singleLine = true,
			supportingText = if (showStrength) {
				{
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = spacing.xs),
						horizontalArrangement = Arrangement.SpaceBetween
					) {
						Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
							repeat(3) { index ->
								val active = when (strength) {
									PasswordStrength.Strong -> true
									PasswordStrength.Medium -> index < 2
									PasswordStrength.Weak -> index == 0
								}
								val barColor = if (active) strengthColor else MaterialTheme.colorScheme.surfaceVariant
								Box(
									modifier = Modifier
										.height(6.dp)
										.weight(1f)
										.padding(end = if (index < 2) spacing.xs else 0.dp)
										.background(barColor, RoundedCornerShape(12.dp))
								)
							}
						}
						Text(
							text = strength.label,
							style = MaterialTheme.typography.labelMedium,
							color = strengthColor
						)
					}
				}
			} else null,
			textStyle = MaterialTheme.typography.bodyLarge,
			trailingIcon = {
				IconButton(onClick = { isVisible = !isVisible }) {
					Icon(
						imageVector = if (isVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
						contentDescription = if (isVisible) "Hide password" else "Show password"
					)
				}
			},
			visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
			keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password)
		)
	}
}
