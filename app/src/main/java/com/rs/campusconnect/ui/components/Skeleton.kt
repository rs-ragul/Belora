package com.rs.campusconnect.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rs.campusconnect.ui.animations.shimmerBrush
import com.rs.campusconnect.ui.theme.LocalSpacing

@Composable
fun BeloraSkeleton(
	modifier: Modifier = Modifier,
	height: Dp = 16.dp,
	cornerRadius: Dp = 12.dp,
	widthFraction: Float = 1f
) {
	val colors = MaterialTheme.colorScheme
	val brush = shimmerBrush(
		baseColor = colors.surfaceVariant.copy(alpha = 0.5f),
		highlightColor = colors.onSurface.copy(alpha = 0.1f)
	)

	Spacer(
		modifier = modifier
			.fillMaxWidth(widthFraction)
			.height(height)
			.clip(RoundedCornerShape(cornerRadius))
			.background(brush)
	)
}

@Composable
fun BeloraCardSkeleton(modifier: Modifier = Modifier) {
	val spacing = LocalSpacing.current
	BeloraCard(
		modifier = modifier.fillMaxWidth(),
		elevated = false,
		tonal = true
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(spacing.md)
		) {
			BeloraSkeleton(height = 18.dp, widthFraction = 0.7f)
			BeloraSkeleton(height = 14.dp, widthFraction = 0.45f)
			BeloraSkeleton(height = 12.dp, widthFraction = 0.55f)
		}
	}
}
