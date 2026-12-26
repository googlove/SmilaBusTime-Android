package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.repository.BusRepository
import com.example.ui.screens.MainScreen
import com.example.ui.theme.SmilaBusTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = BusRepository(applicationContext)
        val prefs = getSharedPreferences("smilabus_theme", Context.MODE_PRIVATE)

        setContent {
            val context = LocalContext.current
            val systemDark = isSystemInDarkTheme()
            val initialDark = remember { prefs.getBoolean("dark_theme", systemDark) }
            var isDarkTheme by remember { mutableStateOf(initialDark) }

            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val credentialManager = remember(context) { CredentialManager.create(context) }

            // Attempt silent Google sign-in once on startup for returning passengers
            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = this
                )
            }

            SmilaBusTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
                ) {
                    MainScreen(
                        repository = repository,
                        currentUser = currentUser,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            val newTheme = !isDarkTheme
                            isDarkTheme = newTheme
                            prefs.edit().putBoolean("dark_theme", newTheme).apply()
                        }
                    )
                }
            }
        }
    }
}
