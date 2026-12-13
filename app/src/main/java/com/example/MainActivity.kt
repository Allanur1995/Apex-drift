package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobManager
import com.example.audio.SoundEffectsEngine
import com.example.auth.AuthScreen
import com.example.data.GameRepository
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.model.AppLanguage
import com.example.model.SynthTrack
import com.example.ui.GameViewModel
import com.example.ui.MainAppScaffold
import com.example.ui.theme.ApexDriftTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ApexDriftTheme {
                ApexDriftRoot()
            }
        }
    }
}

@Composable
fun ApexDriftRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefsRepo = remember(context) { PreferencesRepository(context) }
    val userPrefs by prefsRepo.preferences.collectAsState(initial = UserPreferences())

    val soundEngine = remember(context) { SoundEffectsEngine(context) }
    val adMobManager = remember(context) { AdMobManager(context) }

    LaunchedEffect(Unit) {
        adMobManager.initialize()
    }

    LaunchedEffect(userPrefs.soundEnabled, userPrefs.hapticsEnabled, userPrefs.musicEnabled, userPrefs.synthTrackIndex) {
        soundEngine.updateSettings(
            sound = userPrefs.soundEnabled,
            haptics = userPrefs.hapticsEnabled,
            music = userPrefs.musicEnabled,
            track = SynthTrack.byIndex(userPrefs.synthTrackIndex)
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            soundEngine.release()
        }
    }

    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = userPrefs.language,
            onLanguageChange = { lang ->
                scope.launch { prefsRepo.setLanguage(lang) }
            },
            onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: GameViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GameViewModel(
                            repository = GameRepository(db),
                            currentUserId = uid,
                            initialDisplayName = user.displayName
                        )
                    }
                }
            )

            MainAppScaffold(
                currentUserId = uid,
                viewModel = viewModel,
                userPrefs = userPrefs,
                soundEngine = soundEngine,
                adMobManager = adMobManager,
                onToggleSound = { enabled -> scope.launch { prefsRepo.setSoundEnabled(enabled) } },
                onToggleMusic = { enabled -> scope.launch { prefsRepo.setMusicEnabled(enabled) } },
                onToggleHaptics = { enabled -> scope.launch { prefsRepo.setHapticsEnabled(enabled) } },
                onLanguageChange = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
                onWeatherModeChange = { mode -> scope.launch { prefsRepo.setWeatherMode(mode) } },
                onSelectTrack = { track -> scope.launch { prefsRepo.setSynthTrackIndex(track.index) } },
                onHudLayoutChange = { style -> scope.launch { prefsRepo.setHudLayout(style) } },
                onToggleGhost = { enabled -> scope.launch { prefsRepo.setGhostEnabled(enabled) } }
            )
        }
    }
}
