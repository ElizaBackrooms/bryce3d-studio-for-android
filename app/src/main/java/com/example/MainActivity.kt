package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudSceneStore
import com.example.data.LocalSceneStore
import com.example.data.SceneRepository
import com.example.data.authStateFlow
import com.example.ui.AuthScreen
import com.example.ui.StudioScreen
import com.example.ui.theme.BryceStudioTheme
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BryceStudioTheme {
                BryceStudioRoot()
            }
        }
    }
}

@Composable
private fun BryceStudioRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isOfflineMode by rememberSaveable { mutableStateOf(false) }
    val user = currentUser

    when {
        user != null -> {
            // Authenticated Cloud Mode: strictly keyed by UID with named Firestore database
            val uid = user.uid
            key("cloud_$uid") {
                val studioViewModel: StudioViewModel = viewModel(
                    key = "cloud_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            StudioViewModel(
                                sceneStore = CloudSceneStore(SceneRepository(db), uid)
                            )
                        }
                    }
                )
                StudioScreen(
                    viewModel = studioViewModel,
                    userEmail = user.email
                )
            }
        }
        isOfflineMode -> {
            // 100% Offline Local Mode: zero Firestore calls, on-device JSON scene library
            key("offline_local") {
                val studioViewModel: StudioViewModel = viewModel(
                    key = "offline_local",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            StudioViewModel(
                                sceneStore = LocalSceneStore(app)
                            )
                        }
                    }
                )
                StudioScreen(
                    viewModel = studioViewModel,
                    userEmail = null,
                    onSwitchToSignIn = { isOfflineMode = false }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { isOfflineMode = false },
                onContinueOffline = { isOfflineMode = true }
            )
        }
    }
}
