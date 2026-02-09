package com.rs.campusconnect.ui.animations

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp


const val FAST = 150
const val NORMAL = 300
const val SLOW = 500
const val VERY_SLOW = 1000

fun screenEnterFadeUp(): EnterTransition =
	fadeIn(animationSpec = tween(durationMillis = NORMAL, easing = FastOutSlowInEasing)) +
		slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(NORMAL))

fun screenExitFadeDown(): ExitTransition =
	fadeOut(animationSpec = tween(durationMillis = NORMAL, easing = FastOutSlowInEasing)) +
		slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(NORMAL))

fun screenEnterFromRight(): EnterTransition =
	fadeIn(animationSpec = tween(NORMAL)) +
		slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(NORMAL))

fun screenExitToLeft(): ExitTransition =
	fadeOut(animationSpec = tween(NORMAL)) +
		slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(NORMAL))

@Composable
fun pressScale(isPressed: Boolean): Float {
	val target = if (isPressed) 0.97f else 1f
	val scale by animateFloatAsState(
		targetValue = target,
		animationSpec = tween(durationMillis = FAST, easing = FastOutSlowInEasing),
		label = "press-scale"
	)
	return scale
}

@Composable
fun hoverElevation(base: Dp, target: Dp, isPressed: Boolean): Dp {
	val elevation by animateDpAsState(
		targetValue = if (isPressed) target else base,
		animationSpec = tween(durationMillis = NORMAL, easing = FastOutSlowInEasing),
		label = "hover-elevation"
	)
	return elevation
}

@Composable
fun shimmerBrush(
	baseColor: Color,
	highlightColor: Color,
	durationMillis: Int = 1500,
	travelPct: Float = 0.25f
): Brush {
	val transition = rememberInfiniteTransition(label = "shimmer")
	val progress by transition.animateFloat(
		initialValue = -1f,
		targetValue = 1f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = durationMillis, easing = LinearEasing),
			repeatMode = RepeatMode.Restart
		),
		label = "shimmer-progress"
	)
	val shimmerWidth = 800f
	val startX = progress * shimmerWidth
	val endX = startX + shimmerWidth * travelPct

	return Brush.linearGradient(
		colors = listOf(
			baseColor.copy(alpha = 0.6f),
			highlightColor.copy(alpha = 0.9f),
			baseColor.copy(alpha = 0.6f)
		),
		start = Offset(x = startX, y = 0f),
		end = Offset(x = endX, y = 300f)
	)
}

suspend fun Animatable<Float, AnimationVector1D>.shake() {
	animateTo(8f, animationSpec = tween(durationMillis = FAST, easing = FastOutLinearInEasing))
	animateTo(-8f, animationSpec = tween(durationMillis = FAST, easing = FastOutSlowInEasing))
	animateTo(4f, animationSpec = tween(durationMillis = FAST, easing = FastOutSlowInEasing))
	animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
}
