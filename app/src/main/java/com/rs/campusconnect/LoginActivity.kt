package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import com.rs.campusconnect.ui.screens.LoginScreen
import com.rs.campusconnect.ui.theme.BeloraTheme

@OptIn(ExperimentalSharedTransitionApi::class)
class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BeloraTheme {
                LoginScreen(
                    onNavigateToRegister = {
                        startActivity(Intent(this, RegisterActivity::class.java))
                        finish()
                    },
                    onLoginSuccess = {
                        ProfileRouting.routeAuthenticatedUser(this)
                    }
                )
            }
        }
    }
}
