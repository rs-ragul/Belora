package com.rs.campusconnect.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.rs.campusconnect.ui.theme.SurfaceGradientDark
import com.rs.campusconnect.ui.theme.SurfaceGradientLight

@Composable
fun BeloraBackground(
	modifier: Modifier = Modifier,
	content: @Composable BoxScope.() -> Unit
) {
	val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
	val gradient = if (isDark) SurfaceGradientDark else SurfaceGradientLight
	val glow = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.24f)
	val glowSecondary = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.16f else 0.2f)

	Box(
		modifier = modifier
			.fillMaxSize()
			.background(Brush.linearGradient(gradient))
			.background(
				Brush.radialGradient(
					colors = listOf(glow, Color.Transparent),
					center = Offset(220f, 220f),
					radius = 680f
				)
			)
			.background(
				Brush.radialGradient(
					colors = listOf(glowSecondary, Color.Transparent),
					center = Offset(900f, 1200f),
					radius = 820f
				)
			),
		content = content
	)
}
