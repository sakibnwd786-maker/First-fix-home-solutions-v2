package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirstFixRepository
import com.example.localization.AppLanguage
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.FirstFixAppShell
import com.example.ui.theme.FirstFixTheme
import com.example.ui.theme.NavyDeep
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            FirstFixTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(initialAuth: FirebaseAuth? = null) {
    val context = LocalContext.current
    var resolvedAuth by remember(initialAuth) { mutableStateOf(initialAuth) }
    var initError by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(initialAuth, retryTick) {
        if (resolvedAuth == null) {
            initError = null
            try {
                resolvedAuth = withContext(Dispatchers.IO) {
                    if (FirebaseApp.getApps(context).isEmpty()) {
                        FirebaseApp.initializeApp(context)
                    }
                    Firebase.auth.also { it.currentUser }
                }
            } catch (e: Exception) {
                initError = e.localizedMessage ?: "Failed to initialize app services"
            }
        }
    }

    if (initError != null && resolvedAuth == null) {
        StartupErrorScreen(
            message = initError ?: "Initialization error",
            onRetry = { retryTick++ },
        )
        return
    }

    val activeAuth = resolvedAuth
    if (activeAuth == null) {
        StartupSplashBox()
        return
    }

    val currentUser by activeAuth.authStateFlow().collectAsStateWithLifecycle(initialValue = activeAuth.currentUser)
    var authLanguage by remember { mutableStateOf(AppLanguage.EN) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = authLanguage,
            onToggleLanguage = {
                authLanguage = if (authLanguage == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
            },
            onAuthSuccess = {},
        )
    } else {
        val uid = user.uid
        var resolvedDb by remember(uid) { mutableStateOf<FirebaseFirestore?>(null) }
        var dbError by remember(uid) { mutableStateOf<String?>(null) }
        var dbRetryTick by remember(uid) { mutableIntStateOf(0) }

        LaunchedEffect(uid, dbRetryTick) {
            dbError = null
            try {
                resolvedDb = withContext(Dispatchers.IO) {
                    val databaseId = context.getString(R.string.firestore_database_id)
                    FirebaseFirestore.getInstance(databaseId)
                }
            } catch (e: Exception) {
                dbError = e.localizedMessage ?: "Failed to connect to database"
            }
        }

        val db = resolvedDb
        if (dbError != null && db == null) {
            StartupErrorScreen(
                message = dbError ?: "Database error",
                onRetry = { dbRetryTick++ },
            )
        } else if (db == null) {
            StartupSplashBox()
        } else {
            key(uid) {
                val viewModel: MainViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            MainViewModel(
                                repository = FirstFixRepository(db, activeAuth),
                                currentUserId = uid,
                                auth = activeAuth,
                            )
                        }
                    },
                )
                FirstFixAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun StartupSplashBox() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Color.White)
    }
}

@Composable
private fun StartupErrorScreen(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "FIRST FIX HOME SOLUTIONS",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}
