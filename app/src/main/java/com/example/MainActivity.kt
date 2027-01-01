package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LanguagePreferences
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.data.AiRepository
import com.example.data.EduMindRepository
import com.example.ui.screens.AuthenticatedAppShell
import com.example.ui.screens.LandingAndAuthScreen
import com.example.ui.theme.EduMindTheme
import com.example.viewmodel.EduMindViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge layout
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val langPrefs = remember(context) { LanguagePreferences(context.applicationContext) }
            val appLanguage by langPrefs.appLanguageFlow.collectAsStateWithLifecycle(initialValue = "EN")

            val auth = remember { Firebase.auth }
            val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
            val credentialManager = remember(context) { CredentialManager.create(context) }

            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
            }

            val onLanguageChange: (String) -> Unit = { newLang ->
                scope.launch { langPrefs.setAppLanguage(newLang) }
            }
            val onAiLanguageChange: (String) -> Unit = { newAiLang ->
                scope.launch { langPrefs.setAiLanguage(newAiLang) }
            }

            EduMindTheme(appLanguage = appLanguage) {
                val user = currentUser
                if (user == null) {
                    LandingAndAuthScreen(
                        appLanguage = appLanguage,
                        onLanguageChange = onLanguageChange,
                        onAuthSuccess = {}
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        val vm: EduMindViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    EduMindViewModel(
                                        repo = EduMindRepository(db),
                                        aiRepo = AiRepository(),
                                        currentUserId = uid,
                                        initialEmail = user.email,
                                        initialDisplayName = user.displayName,
                                        initialAppLanguage = appLanguage
                                    )
                                }
                            }
                        )
                        AuthenticatedAppShell(
                            viewModel = vm,
                            appLanguage = appLanguage,
                            onLanguageChange = onLanguageChange,
                            onAiLanguageLocalChange = onAiLanguageChange,
                            onSignedOut = {}
                        )
                    }
                }
            }
        }
    }
}
