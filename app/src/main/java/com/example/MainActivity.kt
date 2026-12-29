package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.RentalRepository
import com.example.data.UserRole
import com.example.ui.components.BrandLogoMark
import com.example.ui.screens.AdminDashboard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LandlordDashboard
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SuspendedAccountScreen
import com.example.ui.screens.TenantDashboard
import com.example.ui.theme.MeYoneLandlordTheme
import com.example.viewmodel.AppSessionViewModel
import com.example.viewmodel.SessionUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeYoneLandlordTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MeYoneLandlordApp()
                }
            }
        }
    }
}

@Composable
private fun MeYoneLandlordApp() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                user = user,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    user: FirebaseUser,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: AppSessionViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AppSessionViewModel(
                    repository = RentalRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty(),
                    emailVerified = user.isEmailVerified
                )
            }
        }
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val properties by viewModel.properties.collectAsStateWithLifecycle()
    val requests by viewModel.rentalRequests.collectAsStateWithLifecycle()
    val agreements by viewModel.rentalAgreements.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val commissions by viewModel.commissions.collectAsStateWithLifecycle()
    val maintenance by viewModel.maintenanceRequests.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val ownMessages by viewModel.ownMessages.collectAsStateWithLifecycle()
    val adminConversations by viewModel.adminConversations.collectAsStateWithLifecycle()
    val selectedConvId by viewModel.selectedAdminConversationId.collectAsStateWithLifecycle()
    val selectedMessages by viewModel.selectedAdminMessages.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val handleSignOut: () -> Unit = {
        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = sessionState) {
            SessionUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BrandLogoMark(size = 68.dp)
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator()
                    Spacer(Modifier.height(10.dp))
                    Text("Loading Me Yone Landlord...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            is SessionUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Unable to load account", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = handleSignOut) { Text("Sign Out & Retry") }
                }
            }
            SessionUiState.NeedsOnboarding -> {
                OnboardingScreen(
                    email = user.email.orEmpty(),
                    initialName = user.displayName.orEmpty(),
                    isBusy = isBusy,
                    onSubmit = { name, phone, city, role ->
                        viewModel.completeOnboarding(name, phone, city, role)
                    },
                    onSignOut = handleSignOut
                )
            }
            is SessionUiState.Suspended -> {
                SuspendedAccountScreen(profile = state.profile, onSignOut = handleSignOut)
            }
            is SessionUiState.Ready -> {
                val profile = state.profile
                when (profile.parsedRole) {
                    UserRole.TENANT -> TenantDashboard(
                        profile = profile,
                        appConfig = appConfig,
                        properties = properties,
                        requests = requests,
                        agreements = agreements,
                        payments = payments,
                        maintenanceRequests = maintenance,
                        reviews = reviews,
                        messages = ownMessages,
                        notifications = notifications,
                        onApplyProperty = { prop, date, notes ->
                            viewModel.applyForProperty(prop, profile, date, notes)
                        },
                        onSubmitMaintenance = { ag, cat, desc ->
                            viewModel.submitMaintenance(ag, cat, desc, emptyList())
                        },
                        onSubmitReview = { prop, rating, comment ->
                            viewModel.submitReview(prop, profile, rating, comment)
                        },
                        onSendMessage = { viewModel.sendMessageToAdmin(profile, it) },
                        onUpdateProfile = viewModel::updateProfile,
                        onMarkNotificationRead = viewModel::markNotificationRead,
                        onSignOut = handleSignOut
                    )
                    UserRole.LANDLORD -> LandlordDashboard(
                        profile = profile,
                        appConfig = appConfig,
                        properties = properties,
                        requests = requests,
                        agreements = agreements,
                        payments = payments,
                        commissions = commissions,
                        messages = ownMessages,
                        notifications = notifications,
                        onCreateProperty = { title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images ->
                            viewModel.createProperty(profile, title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images)
                        },
                        onUpdateProperty = { id, title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images, resubmit ->
                            viewModel.updateProperty(id, title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images, resubmit)
                        },
                        onUpdateAvailability = viewModel::updateAvailability,
                        onRecordOfflinePayment = viewModel::recordOfflinePayment,
                        onSendMessage = { viewModel.sendMessageToAdmin(profile, it) },
                        onUpdateProfile = viewModel::updateProfile,
                        onMarkNotificationRead = viewModel::markNotificationRead,
                        onSignOut = handleSignOut
                    )
                    UserRole.ADMIN -> AdminDashboard(
                        profile = profile,
                        users = allUsers,
                        properties = properties,
                        requests = requests,
                        agreements = agreements,
                        payments = payments,
                        commissions = commissions,
                        maintenanceRequests = maintenance,
                        reviews = reviews,
                        conversations = adminConversations,
                        selectedConversationId = selectedConvId,
                        selectedMessages = selectedMessages,
                        notifications = notifications,
                        onSetUserStatus = viewModel::setUserStatus,
                        onModerateProperty = viewModel::moderateProperty,
                        onUpdateRequestStatus = viewModel::updateRequestStatus,
                        onFinalizeAgreement = viewModel::finalizeAgreement,
                        onVerifyPayment = viewModel::verifyPayment,
                        onUpdateMaintenance = viewModel::updateMaintenance,
                        onModerateReview = viewModel::moderateReview,
                        onSelectConversation = viewModel::selectAdminConversation,
                        onSendAdminReply = { conv, text -> viewModel.sendAdminReply(conv, profile.fullName, text) },
                        onBroadcastAnnouncement = viewModel::broadcastAnnouncement,
                        onMarkNotificationRead = viewModel::markNotificationRead,
                        onSignOut = handleSignOut
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )
    }
}
