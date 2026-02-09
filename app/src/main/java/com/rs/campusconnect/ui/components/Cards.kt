package com.rs.campusconnect.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.animations.hoverElevation
import com.rs.campusconnect.ui.animations.pressScale
import com.rs.campusconnect.ui.theme.LocalElevation
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.ui.theme.PrimaryGradient

@Composable
fun BeloraCard(
	modifier: Modifier = Modifier,
	cornerRadius: Dp = 20.dp,
	elevated: Boolean = true,
	tonal: Boolean = true,
	containerColor: Color? = null,
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit
) {
	val spacing = LocalSpacing.current
	val elevations = LocalElevation.current
	val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
	val shape = RoundedCornerShape(cornerRadius)
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val scale = pressScale(isPressed)
	val elevation = hoverElevation(
		base = if (elevated) elevations.level1 else elevations.level0,
		target = if (elevated) elevations.level3 else elevations.level0,
		isPressed = isPressed
	)
	val shadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
	val spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

	val surfaceModifier = modifier
		.graphicsLayer(scaleX = scale, scaleY = scale)
		.shadow(
			elevation = elevation,
			shape = shape,
			ambientColor = shadowColor,
			spotColor = spotColor,
			clip = false
		)
		.clip(shape)

	val surfaceColor = containerColor ?: if (tonal) {
		if (isLight) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.84f) else MaterialTheme.colorScheme.surface
	} else {
		MaterialTheme.colorScheme.surfaceVariant
	}
	val tonalElevation = if (containerColor == null && tonal) elevations.level1 else elevations.level0

	if (onClick != null) {
		Surface(
			onClick = onClick,
			modifier = surfaceModifier,
			shape = shape,
			color = surfaceColor,
			tonalElevation = tonalElevation,
			shadowElevation = 0.dp,
			interactionSource = interactionSource
		) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(spacing.lg)
			) {
				content()
			}
		}
	} else {
		Surface(
			modifier = surfaceModifier,
			shape = shape,
			color = surfaceColor,
			tonalElevation = tonalElevation,
			shadowElevation = 0.dp
		) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(spacing.lg)
			) {
				content()
			}
		}
	}
}

@Composable
fun BeloraGradientCard(
	modifier: Modifier = Modifier,
	cornerRadius: Dp = 24.dp,
	brush: Brush = Brush.linearGradient(PrimaryGradient),
	overlayColor: Color = Color.White.copy(alpha = 0.03f),
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit
) {
	val spacing = LocalSpacing.current
	val shape = RoundedCornerShape(cornerRadius)
	val shadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
	val spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

	val gradientModifier = modifier
		.shadow(8.dp, shape = shape, ambientColor = shadowColor, spotColor = spotColor, clip = false)
		.clip(shape)

	if (onClick != null) {
		Surface(
			onClick = onClick,
			modifier = gradientModifier,
			shape = shape,
			color = Color.Transparent,
			tonalElevation = 0.dp,
			shadowElevation = 0.dp,
			interactionSource = remember { MutableInteractionSource() }
		) {
			Box(
				modifier = Modifier
					.background(brush = brush)
					.fillMaxWidth()
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(overlayColor)
				)
				Column(modifier = Modifier.padding(spacing.lg)) {
					content()
				}
			}
		}
	} else {
		Surface(
			modifier = gradientModifier,
			shape = shape,
			color = Color.Transparent,
			tonalElevation = 0.dp,
			shadowElevation = 0.dp
		) {
			Box(
				modifier = Modifier
					.background(brush = brush)
					.fillMaxWidth()
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(overlayColor)
				)
				Column(modifier = Modifier.padding(spacing.lg)) {
					content()
				}
			}
		}
	}
}
