package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.ai.configureAppCheck
import com.example.data.GuestSessionManager
import com.example.ui.GameScreen
import com.example.ui.components.AuthGateScreen
import com.example.ui.components.attemptAutoSignIn
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.WhackAPeakTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var incomingDeepLinkUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchIntent = intent
        incomingDeepLinkUri = launchIntent?.dataString
        setContent {
            WhackAPeakTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MeadowDarkGreen
                ) {
                    AppContent(
                        activity = this,
                        launchIntent = launchIntent,
                        incomingDeepLinkUri = incomingDeepLinkUri,
                        onDeepLinkConsumed = { incomingDeepLinkUri = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let { incomingDeepLinkUri = it }
    }
}

@Composable
fun AppContent(
    activity: ComponentActivity,
    launchIntent: Intent? = null,
    incomingDeepLinkUri: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val appContext = activity.applicationContext
    val coroutineScope = rememberCoroutineScope()
    var isBootstrapReady by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var isGuestMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Yield until Frame #0 commits cleanly to SurfaceFlinger before starting Firebase/Prefs IO
        withFrameNanos { }
        val (initialUser, savedGuest) = withContext(Dispatchers.IO) {
            configureAppCheck(appContext, launchIntent)
            val user = try {
                Firebase.auth.currentUser
            } catch (_: Throwable) {
                null
            }
            val guest = if (user != null) {
                GuestSessionManager.exitGuestSession(appContext)
                false
            } else {
                GuestSessionManager.isGuestSession(appContext)
            }
            user to guest
        }
        currentUser = initialUser
        isGuestMode = savedGuest
        isBootstrapReady = true

        if (initialUser == null && !savedGuest) {
            val credentialManager = withContext(Dispatchers.IO) {
                CredentialManager.create(activity)
            }
            attemptAutoSignIn(
                context = activity,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    GuestSessionManager.exitGuestSession(appContext)
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = { /* Keep interactive sign-in & guest option visible */ },
                scope = coroutineScope
            )
        }
    }

    DisposableEffect(isBootstrapReady) {
        if (!isBootstrapReady) {
            return@DisposableEffect onDispose { }
        }
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            if (user != null) {
                GuestSessionManager.exitGuestSession(appContext)
                isGuestMode = false
            }
            currentUser = user
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (!isBootstrapReady) {
        LaunchShell()
    } else if (currentUser == null && !isGuestMode) {
        AuthGateScreen(
            onAuthSuccess = {
                GuestSessionManager.exitGuestSession(appContext)
                isGuestMode = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueAsGuest = {
                GuestSessionManager.enterGuestSession(appContext)
                isGuestMode = true
            }
        )
    } else {
        val sessionKey = currentUser?.uid ?: "guest"
        key(sessionKey) {
            val viewModel: GameViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                key = sessionKey,
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return GameViewModel(
                            context = appContext,
                            deferWarmUp = true
                        ) as T
                    }
                }
            )
            val uiState by viewModel.uiState.collectAsState()
            LaunchedEffect(incomingDeepLinkUri, uiState.isStartupReady) {
                if (uiState.isStartupReady && !incomingDeepLinkUri.isNullOrBlank()) {
                    viewModel.handleIncomingDeepLink(incomingDeepLinkUri)
                    onDeepLinkConsumed()
                }
            }
            if (!uiState.isStartupReady) {
                LaunchShell()
            } else {
                GameScreen(
                    viewModel = viewModel,
                    onUpgradeToGoogle = {
                        GuestSessionManager.exitGuestSession(appContext)
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onExitGuest = {
                        GuestSessionManager.exitGuestSession(appContext)
                        isGuestMode = false
                    }
                )
            }
        }
    }
}

@Composable
private fun LaunchShell() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0D2513),
                        MeadowDarkGreen,
                        Color(0xFF0B190E)
                    )
                )
            )
            .testTag("launch_shell"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = BurrowDirtLight,
                shadowElevation = 6.dp,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "👑", fontSize = 44.sp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Whack-A-Peak",
                color = GoldAccent,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(
                color = GoldAccent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
