package com.rs.campusconnect

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rs.campusconnect.ui.screens.LoginScreen
import com.rs.campusconnect.ui.screens.RegisterScreen
import com.rs.campusconnect.ui.screens.SplashScreen
import android.widget.Toast

const val DURATION_NORMAL = 300

fun screenEnterFadeUp() = fadeIn(animationSpec = tween(durationMillis = DURATION_NORMAL, easing = FastOutSlowInEasing)) +
	slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(DURATION_NORMAL))

fun screenExitFadeDown() = fadeOut(animationSpec = tween(durationMillis = DURATION_NORMAL, easing = FastOutSlowInEasing)) +
	slideOutVertically(targetOffsetY = { it / 6 }, animationSpec = tween(DURATION_NORMAL))

fun screenEnterFromRight() = fadeIn(animationSpec = tween(DURATION_NORMAL)) +
	slideInHorizontally(initialOffsetX = { it / 4 }, animationSpec = tween(DURATION_NORMAL))

fun screenExitToLeft() = fadeOut(animationSpec = tween(DURATION_NORMAL)) +
	slideOutHorizontally(targetOffsetX = { -(it / 4) }, animationSpec = tween(DURATION_NORMAL))

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NavGraph(
	navController: NavHostController = rememberNavController(),
	isAuthenticated: Boolean,
	onNavigateToHome: () -> Unit,
	registrationManager: RegistrationManager
) {
	val context = LocalContext.current
	SharedTransitionLayout {
		val sharedTransitionScope = this
		NavHost(
			navController = navController,
			startDestination = Routes.SPLASH,
			enterTransition = { screenEnterFadeUp() },
			exitTransition = { screenExitFadeDown() },
			popEnterTransition = { screenEnterFromRight() },
			popExitTransition = { screenExitToLeft() }
		) {
			composable(
				route = Routes.SPLASH,
				enterTransition = { screenEnterFadeUp() },
				exitTransition = { screenExitFadeDown() }
			) {
				SplashScreen(
					onFinished = {
						if (isAuthenticated) {
							onNavigateToHome()
						} else {
							navController.navigate(Routes.LOGIN) {
								popUpTo(Routes.SPLASH) { inclusive = true }
							}
						}
					},
					sharedTransitionScope = sharedTransitionScope,
					animatedContentScope = this
				)
			}
			composable(
				route = Routes.LOGIN,
				enterTransition = { screenEnterFadeUp() },
				exitTransition = { screenExitFadeDown() }
			) {
				LoginScreen(
					onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
					onLoginSuccess = onNavigateToHome,
					sharedTransitionScope = sharedTransitionScope,
					animatedContentScope = this
				)
			}
			composable(
				route = Routes.REGISTER,
				enterTransition = { screenEnterFadeUp() },
				exitTransition = { screenExitFadeDown() }
			) {
				RegisterScreen(
					onNavigateToLogin = { navController.popBackStack() },
					onRegisterSuccess = { message ->
						if (!message.isNullOrBlank()) {
							Toast.makeText(context, message, Toast.LENGTH_LONG).show()
						}
						navController.navigate(Routes.LOGIN) {
							popUpTo(Routes.REGISTER) { inclusive = true }
						}
					},
					onGoogleSignInSuccess = onNavigateToHome,
					onOpenTerms = {
						context.startActivity(Intent(context, TermsAndConditionsActivity::class.java))
					},
					onRegister = { name, username, email, password, confirmPassword, onResult ->
						registrationManager.register(name, username, email, password, confirmPassword, onResult)
					},
					sharedTransitionScope = sharedTransitionScope,
					animatedContentScope = this
				)
			}
		}
	}
}
