package com.rs.campusconnect.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rs.campusconnect.ui.screens.*
import com.rs.campusconnect.viewmodel.MainViewModel

@Composable
fun NavGraph(mainViewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val isLoggedIn by mainViewModel.isLoggedIn.collectAsState()

    val startDestination = if (isLoggedIn) "home" else "auth"

    NavHost(navController = navController, startDestination = startDestination) {
        composable("auth") { 
            AuthScreen(navController = navController)
        }
        composable("home") { 
            HomeScreen(navController = navController)
        }
        composable("profile") { 
            ProfileScreen(navController = navController)
        }
        composable("lost_posts") {
            LostPostsScreen(navController = navController)
        }
        composable("found_posts") {
            FoundPostsScreen(navController = navController)
        }
        composable("create_post") {
            CreatePostScreen(navController = navController)
        }
        composable("my_posts") {
            MyPostsScreen(navController = navController)
        }
        composable("qr_info") {
            QRInfoScreen(navController = navController)
        }
        composable("chat_requests") {
            ChatRequestsScreen(navController = navController)
        }
        composable(
            route = "chat/{chatId}",
            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            ChatScreen(navController = navController, chatId = chatId)
        }
        composable(
            route = "post_details/{postId}",
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            val postId = backStackEntry.arguments?.getString("postId") ?: ""
            PostDetailsScreen(navController = navController, postId = postId)
        }
        composable(
            route = "qr_request/{username}",
            arguments = listOf(navArgument("username") { type = NavType.StringType })
        ) { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            QRRequestScreen(navController = navController, username = username)
        }
    }
}
