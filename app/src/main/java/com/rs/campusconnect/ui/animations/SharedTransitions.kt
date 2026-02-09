package com.rs.campusconnect.ui.animations

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.beloraSharedElement(
	key: String,
	sharedTransitionScope: SharedTransitionScope?,
	animatedContentScope: AnimatedContentScope?
): Modifier {
	if (sharedTransitionScope == null || animatedContentScope == null) return this
	return with(sharedTransitionScope) {
		val sharedState = rememberSharedContentState(key)
		this@beloraSharedElement.sharedElement(sharedState, animatedContentScope)
	}
}
