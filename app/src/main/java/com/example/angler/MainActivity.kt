package com.example.angler

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.auth.displayNameOrFallback
import com.example.angler.localization.AppLocale
import com.example.angler.ui.auth.AuthScreen
import com.example.angler.ui.auth.AuthSessionState
import com.example.angler.ui.auth.AuthViewModel
import com.example.angler.ui.catches.AddCatchEvent
import com.example.angler.ui.catches.AddCatchViewModel
import com.example.angler.ui.catches.CameraScreen
import com.example.angler.ui.catches.CatchDetailScreen
import com.example.angler.ui.catches.EditCatchViewModel
import com.example.angler.ui.catches.ReviewCatchScreen
import com.example.angler.ui.home.HomeScreen
import com.example.angler.ui.library.LibraryEvent
import com.example.angler.ui.library.LibraryScreen
import com.example.angler.ui.library.LibraryViewModel
import com.example.angler.ui.map.MapScreen
import com.example.angler.ui.navigation.AppBottomBar
import com.example.angler.ui.navigation.AppTab
import com.example.angler.ui.profile.ProfileScreen
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.Background

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val addCatchViewModel: AddCatchViewModel by viewModels()
    private val libraryViewModel: LibraryViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocale(AppLocale.locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnglerTheme {
                AnglerApp(authViewModel, addCatchViewModel, libraryViewModel)
            }
        }
    }
}

@Composable
fun AnglerApp(
    authViewModel: AuthViewModel,
    addCatchViewModel: AddCatchViewModel,
    libraryViewModel: LibraryViewModel
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val fallbackName = stringResource(R.string.profile_fallback_name)

    // The single reset point for session-scoped state. Resetting only on a real
    // SignedIn -> SignedOut transition keeps the first launch on the register form.
    LaunchedEffect(authViewModel, addCatchViewModel, libraryViewModel) {
        var wasSignedIn = false
        authViewModel.authState.collect { state ->
            when (state) {
                is AuthSessionState.SignedIn -> wasSignedIn = true
                AuthSessionState.SignedOut -> {
                    if (wasSignedIn) {
                        wasSignedIn = false
                        authViewModel.resetSession()
                        addCatchViewModel.resetSession()
                        libraryViewModel.resetSession()
                    }
                }
                AuthSessionState.Loading -> Unit
            }
        }
    }

    when (val session = authState) {
        AuthSessionState.Loading -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        AuthSessionState.SignedOut -> AuthScreen(viewModel = authViewModel)

        is AuthSessionState.SignedIn -> SignedInApp(
            displayName = displayNameOrFallback(
                displayName = session.user.displayName,
                email = session.user.email,
                fallback = fallbackName
            ),
            userId = session.user.uid,
            addCatchViewModel = addCatchViewModel,
            libraryViewModel = libraryViewModel,
            onLogout = authViewModel::logout
        )
    }
}

@Composable
private fun SignedInApp(
    displayName: String,
    userId: String,
    addCatchViewModel: AddCatchViewModel,
    libraryViewModel: LibraryViewModel,
    onLogout: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var catchDestination by rememberSaveable { mutableStateOf<CatchDestination?>(null) }
    var detailCatchId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(addCatchViewModel) {
        addCatchViewModel.events.collect { event ->
            when (event) {
                AddCatchEvent.NavigateHome -> catchDestination = null
                is AddCatchEvent.ShowMessage -> snackbarHostState.showSnackbar(
                    resources.getString(event.messageRes)
                )
            }
        }
    }

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.events.collect { event ->
            when (event) {
                LibraryEvent.CatchDeleted -> {
                    detailCatchId = null
                    snackbarHostState.showSnackbar(resources.getString(R.string.catch_deleted))
                }

                LibraryEvent.DeleteFailed -> snackbarHostState.showSnackbar(
                    resources.getString(R.string.catch_delete_failed)
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val openCatchId = detailCatchId
        when {
            openCatchId != null -> CatchDetailDestination(
                userId = userId,
                catchId = openCatchId,
                libraryViewModel = libraryViewModel,
                onBack = { detailCatchId = null }
            )

            catchDestination == CatchDestination.CAMERA -> CameraScreen(
                onPhotoCaptured = { path ->
                    addCatchViewModel.onPhotoCaptured(path)
                    catchDestination = CatchDestination.REVIEW
                },
                onClose = {
                    addCatchViewModel.onDiscard()
                    catchDestination = null
                }
            )

            catchDestination == CatchDestination.REVIEW -> ReviewCatchScreen(
                viewModel = addCatchViewModel,
                userId = userId,
                onBack = {
                    addCatchViewModel.onDiscard()
                    catchDestination = null
                },
                onRetake = {
                    addCatchViewModel.onRetake()
                    catchDestination = CatchDestination.CAMERA
                }
            )

            else -> Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Background,
                bottomBar = {
                    AppBottomBar(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                }
            ) { innerPadding ->
                when (selectedTab) {
                    AppTab.Home -> HomeScreen(
                        displayName = displayName,
                        userId = userId,
                        onAddCatchClick = {
                            addCatchViewModel.onDiscard()
                            catchDestination = CatchDestination.CAMERA
                        },
                        onOpenLibrary = { selectedTab = AppTab.Library },
                        onOpenCatch = { detailCatchId = it },
                        modifier = Modifier.padding(innerPadding)
                    )
                    AppTab.Map -> MapScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                    AppTab.Library -> LibraryScreen(
                        viewModel = libraryViewModel,
                        onOpenCatch = { detailCatchId = it },
                        modifier = Modifier.padding(innerPadding)
                    )
                    AppTab.Profile -> ProfileScreen(
                        displayName = displayName,
                        onLogout = onLogout,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

/**
 * Keeps the edit ViewModel alive only while the detail destination is on screen: the store is
 * cleared when the composable leaves, so nothing survives after the user goes back.
 */
@Composable
private fun CatchDetailDestination(
    userId: String,
    catchId: String,
    libraryViewModel: LibraryViewModel,
    onBack: () -> Unit
) {
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val owner = remember(catchId) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }

    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        val viewModel: EditCatchViewModel = viewModel(
            key = catchId,
            factory = EditCatchViewModel.factory(userId, catchId)
        )
        CatchDetailScreen(
            viewModel = viewModel,
            isDeleting = libraryState.isDeleting,
            onDelete = { libraryViewModel.deleteCatch(catchId) },
            onBack = onBack
        )
    }
}

private enum class CatchDestination {
    CAMERA,
    REVIEW
}
