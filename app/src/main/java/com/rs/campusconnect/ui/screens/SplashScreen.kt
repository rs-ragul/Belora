package com.rs.campusconnect.ui.screens

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.rs.campusconnect.R
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraLogo
import com.rs.campusconnect.ui.theme.LocalSpacing
import androidx.compose.animation.SharedTransitionScope
import kotlinx.coroutines.delay

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SplashScreen(
	onFinished: () -> Unit,
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedContentScope: AnimatedContentScope? = null
) {
	val spacing = LocalSpacing.current
	var contentVisible by remember { mutableStateOf(false) }
	var taglineVisible by remember { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		contentVisible = true
		delay(320)
		taglineVisible = true
		delay(1280)
		onFinished()
	}

	BeloraBackground {
		Column(
			modifier = Modifier.fillMaxSize(),
			verticalArrangement = Arrangement.Center,
			horizontalAlignment = Alignment.CenterHorizontally
		) columnScope@{
			val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.belora_pulse))
			val progress by animateLottieCompositionAsState(
				composition = composition,
				iterations = LottieConstants.IterateForever
			)

			Box(contentAlignment = Alignment.Center) {
				LottieAnimation(
					composition = composition,
					progress = { progress },
					modifier = Modifier.size(180.dp).alpha(0.18f)
				)
				this@columnScope.AnimatedVisibility(
					visible = contentVisible,
					enter = fadeIn(animationSpec = tween(700)) + scaleIn(animationSpec = tween(700), initialScale = 0.92f),
					exit = fadeOut(animationSpec = tween(300))
				) {
					BeloraLogo(
						size = 96.dp,
						sharedTransitionScope = sharedTransitionScope,
						animatedContentScope = animatedContentScope
					)
				}
			}

			Spacer(modifier = Modifier.height(spacing.lg))

			AnimatedVisibility(
				visible = contentVisible,
				enter = fadeIn(animationSpec = tween(600)) + slideInVertically(animationSpec = tween(600)) { it / 4 },
				exit = fadeOut(animationSpec = tween(300))
			) {
				Text(
					text = "Belora",
					style = MaterialTheme.typography.displaySmall,
					color = MaterialTheme.colorScheme.onBackground
				)
			}

			Spacer(modifier = Modifier.height(spacing.sm))

			AnimatedVisibility(
				visible = taglineVisible,
				enter = fadeIn(animationSpec = tween(600)) + slideInVertically(animationSpec = tween(600)) { it / 5 },
				exit = fadeOut(animationSpec = tween(300)) + slideOutVertically(animationSpec = tween(300)) { it / 6 }
			) {
				Text(
					text = "Lost and found, resolved with trust.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}
