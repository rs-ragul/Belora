package com.rs.campusconnect.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.rs.campusconnect.ui.components.AppTextField
import com.rs.campusconnect.ui.components.GradientButton
import com.rs.campusconnect.viewmodel.AuthViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AuthScreen(navController: NavController, authViewModel: AuthViewModel = viewModel()) {
    var isLogin by rememberSaveable { mutableStateOf(true) }

    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val authState = authViewModel.authState.collectAsState().value
    val context = LocalContext.current

    LaunchedEffect(authState) {
        if (authState is AuthViewModel.AuthState.LoggedIn) {
            navController.navigate("home") {
                popUpTo("auth") { inclusive = true }
            }
        }
        if (authState is AuthViewModel.AuthState.Error) {
            Toast.makeText(context, authState.message, Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isLogin) "Welcome to Belora" else "Create Account",
                style = MaterialTheme.typography.headlineLarge
            )
            Spacer(modifier = Modifier.height(32.dp))

            if (!isLogin) {
                AppTextField(value = name, onValueChange = { name = it }, label = "Full Name")
                Spacer(modifier = Modifier.height(16.dp))
                AppTextField(value = username, onValueChange = { username = it }, label = "Username")
                Spacer(modifier = Modifier.height(16.dp))
            }

            AppTextField(value = email, onValueChange = { email = it }, label = "Email")
            Spacer(modifier = Modifier.height(16.dp))
            AppTextField(value = password, onValueChange = { password = it }, label = "Password", isPasswordField = true)
            Spacer(modifier = Modifier.height(16.dp))

            if (!isLogin) {
                AppTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = "Confirm Password", isPasswordField = true)
                Spacer(modifier = Modifier.height(16.dp))
            }

            GradientButton(text = if (isLogin) "Login" else "Register") {
                if (isLogin) {
                    authViewModel.login(email, password)
                } else {
                    authViewModel.register(name, username, email, password)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (isLogin) "Don\'t have an account? Register" else "Already have an account? Login",
                modifier = Modifier.clickable { isLogin = !isLogin },
                textDecoration = TextDecoration.Underline
            )
        }

        if (authState is AuthViewModel.AuthState.Loading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        Text(
            text = "from RS Creations Tech", 
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}
