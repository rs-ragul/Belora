package com.rs.campusconnect.ui.components

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.rs.campusconnect.R
import com.rs.campusconnect.ui.animations.beloraSharedElement

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BeloraLogo(
	modifier: Modifier = Modifier,
	size: Dp = 96.dp,
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedContentScope: AnimatedContentScope? = null
) {
	Image(
		painter = painterResource(id = R.drawable.beloralogo),
		contentDescription = "Belora logo",
		modifier = modifier
			.size(size)
			.beloraSharedElement(
				key = "belora-logo",
				sharedTransitionScope = sharedTransitionScope,
				animatedContentScope = animatedContentScope
		)
	)
}

@Composable
fun GoogleBadgeIcon(
	modifier: Modifier = Modifier,
	size: Dp = 20.dp,
	fontSize: TextUnit = 13.sp
) {
	Surface(
		modifier = modifier.size(size),
		shape = CircleShape,
		color = Color.White,
		shadowElevation = 1.dp
	) {
		Box(contentAlignment = Alignment.Center) {
			Text(
				text = "G",
				color = Color(0xFF4285F4),
				style = MaterialTheme.typography.labelLarge.copy(
					fontWeight = FontWeight.Bold,
					fontSize = fontSize
				)
			)
		}
	}
}
