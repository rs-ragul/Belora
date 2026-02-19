package com.rs.campusconnect.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.animations.pressScale
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.ui.theme.PrimaryGradient

enum class ButtonVariant { Primary, Secondary, Tertiary, Danger }

@Composable
fun BeloraPrimaryButton(
	label: String,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	isLoading: Boolean = false,
	leadingIcon: (@Composable (() -> Unit))? = null,
	trailingIcon: (@Composable (() -> Unit))? = null,
	onClick: () -> Unit
) {
	BeloraButton(
		label = label,
		modifier = modifier,
		enabled = enabled,
		isLoading = isLoading,
		leadingIcon = leadingIcon,
		trailingIcon = trailingIcon,
		onClick = onClick,
		variant = ButtonVariant.Primary
	)
}

@Composable
fun BeloraSecondaryButton(
	label: String,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	isLoading: Boolean = false,
	leadingIcon: (@Composable (() -> Unit))? = null,
	trailingIcon: (@Composable (() -> Unit))? = null,
	onClick: () -> Unit
) {
	BeloraButton(
		label = label,
		modifier = modifier,
		enabled = enabled,
		isLoading = isLoading,
		leadingIcon = leadingIcon,
		trailingIcon = trailingIcon,
		onClick = onClick,
		variant = ButtonVariant.Secondary
	)
}

@Composable
fun BeloraTertiaryButton(
	label: String,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	isLoading: Boolean = false,
	leadingIcon: (@Composable (() -> Unit))? = null,
	trailingIcon: (@Composable (() -> Unit))? = null,
	onClick: () -> Unit
) {
	BeloraButton(
		label = label,
		modifier = modifier,
		enabled = enabled,
		isLoading = isLoading,
		leadingIcon = leadingIcon,
		trailingIcon = trailingIcon,
		onClick = onClick,
		variant = ButtonVariant.Tertiary
	)
}

@Composable
fun BeloraDangerButton(
	label: String,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	isLoading: Boolean = false,
	leadingIcon: (@Composable (() -> Unit))? = null,
	trailingIcon: (@Composable (() -> Unit))? = null,
	onClick: () -> Unit
) {
	BeloraButton(
		label = label,
		modifier = modifier,
		enabled = enabled,
		isLoading = isLoading,
		leadingIcon = leadingIcon,
		trailingIcon = trailingIcon,
		onClick = onClick,
		variant = ButtonVariant.Danger
	)
}

@Composable
private fun BeloraButton(
	label: String,
	modifier: Modifier = Modifier,
	enabled: Boolean,
	isLoading: Boolean,
	leadingIcon: (@Composable (() -> Unit))?,
	trailingIcon: (@Composable (() -> Unit))?,
	variant: ButtonVariant,
	onClick: () -> Unit
) {
	val spacing = LocalSpacing.current
	val shape = MaterialTheme.shapes.large
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val scale = pressScale(isPressed)

	val colors = MaterialTheme.colorScheme
	val containerColor: Color
	val contentColor: Color
	val disabledContainer: Color
	val disabledContent: Color

	when (variant) {
		ButtonVariant.Primary -> {
			containerColor = colors.primary
			contentColor = Color.White
			disabledContainer = colors.primary.copy(alpha = 0.4f)
			disabledContent = Color.White.copy(alpha = 0.6f)
		}
		ButtonVariant.Secondary -> {
			containerColor = colors.secondaryContainer
			contentColor = colors.onSecondaryContainer
			disabledContainer = colors.secondaryContainer.copy(alpha = 0.5f)
			disabledContent = colors.onSecondaryContainer.copy(alpha = 0.6f)
		}
		ButtonVariant.Tertiary -> {
			containerColor = colors.surfaceVariant
			contentColor = colors.onSurfaceVariant
			disabledContainer = colors.surfaceVariant.copy(alpha = 0.5f)
			disabledContent = colors.onSurfaceVariant.copy(alpha = 0.6f)
		}
		ButtonVariant.Danger -> {
			containerColor = colors.error
			contentColor = colors.onError
			disabledContainer = colors.error.copy(alpha = 0.4f)
			disabledContent = colors.onError.copy(alpha = 0.7f)
		}
	}

	val isEnabled = enabled && !isLoading
	val backgroundBrush: Brush = if (variant == ButtonVariant.Primary && isEnabled) {
		Brush.linearGradient(PrimaryGradient)
	} else {
		SolidColor(if (isEnabled) containerColor else disabledContainer)
	}

	Button(
		onClick = onClick,
		enabled = isEnabled,
		modifier = modifier
			.fillMaxWidth()
			.height(56.dp)
			.graphicsLayer(scaleX = scale, scaleY = scale),
		shape = shape,
		colors = ButtonDefaults.buttonColors(
			containerColor = Color.Transparent,
			contentColor = if (isEnabled) contentColor else disabledContent,
			disabledContainerColor = Color.Transparent,
			disabledContentColor = disabledContent
		),
		contentPadding = PaddingValues(0.dp),
		elevation = ButtonDefaults.buttonElevation(
			defaultElevation = if (variant == ButtonVariant.Primary) 4.dp else 0.dp,
			pressedElevation = if (variant == ButtonVariant.Primary) 8.dp else 2.dp,
			disabledElevation = 0.dp
		),
		interactionSource = interactionSource
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.clip(shape)
				.background(backgroundBrush)
				.padding(horizontal = spacing.xl, vertical = spacing.sm),
			contentAlignment = Alignment.Center
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.Center
			) {
				leadingIcon?.let {
					Row(modifier = Modifier.padding(end = spacing.xs)) { it() }
				}
			if (isLoading) {
				CircularProgressIndicator(
					modifier = Modifier.size(20.dp),
					strokeWidth = 2.dp,
					color = if (isEnabled) contentColor else disabledContent
				)
			} else {
					Text(
						text = label,
						style = MaterialTheme.typography.labelLarge,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis
					)
				}
				trailingIcon?.let {
					Row(modifier = Modifier.padding(start = spacing.xs)) { it() }
				}
			}
		}
	}
}
