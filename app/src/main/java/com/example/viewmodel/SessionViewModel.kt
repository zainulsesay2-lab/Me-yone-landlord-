package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.ApprovalStatus
import com.example.data.AvailabilityStatus
import com.example.data.ChatMessage
import com.example.data.CommissionRecord
import com.example.data.ConversationThread
import com.example.data.MaintenanceCategory
import com.example.data.MaintenanceRecord
import com.example.data.MaintenanceStatus
import com.example.data.NotificationItem
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PropertyCategory
import com.example.data.PropertyListing
import com.example.data.PropertyReview
import com.example.data.RentPeriod
import com.example.data.RentalAgreementRecord
import com.example.data.RentalRepository
import com.example.data.RentalRequestRecord
import com.example.data.RentalRequestStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object NeedsOnboarding : SessionUiState
    data class Suspended(val profile: UserProfile) : SessionUiState
    data class Ready(val profile: UserProfile) : SessionUiState
    data class Error(val message: String) : SessionUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppSessionViewModel(
    private val repository: RentalRepository,
    val currentUserId: String,
    val userEmail: String,
    val displayName: String,
    private val emailVerified: Boolean
) : ViewModel() {

    private val _isAdminVerified = MutableStateFlow(
        emailVerified && userEmail.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
    )
    private val _adminCheckDone = MutableStateFlow(
        emailVerified && userEmail.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
    )

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        if (!_adminCheckDone.value) {
            viewModelScope.launch {
                _isAdminVerified.value = repository.checkAdminAccess(currentUserId, userEmail, emailVerified)
                _adminCheckDone.value = true
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showFeedback(message: String) {
        _feedback.value = message
    }

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            _feedback.value = (fsError ?: error).friendlyMessage()
            emit(initial)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val sessionState: StateFlow<SessionUiState> = _adminCheckDone.flatMapLatest { done ->
        if (!done) {
            flowOf(SessionUiState.Loading)
        } else {
            repository.observeUserProfile(currentUserId).map { profile ->
                val isAdmin = _isAdminVerified.value
                when {
                    profile != null && profile.parsedAccountStatus == AccountStatus.SUSPENDED && !isAdmin ->
                        SessionUiState.Suspended(profile)
                    profile != null -> {
                        val effectiveProfile = if (isAdmin && profile.parsedRole != UserRole.ADMIN) {
                            profile.copy(role = UserRole.ADMIN.name)
                        } else profile
                        SessionUiState.Ready(effectiveProfile)
                    }
                    isAdmin -> {
                        SessionUiState.Ready(
                            UserProfile(
                                id = currentUserId,
                                userId = currentUserId,
                                email = userEmail.ifBlank { ADMIN_BOOTSTRAP_EMAIL },
                                fullName = displayName.ifBlank { "Administration" },
                                phone = "+23273089794",
                                city = "Freetown",
                                role = UserRole.ADMIN.name,
                                accountStatus = AccountStatus.ACTIVE.name
                            )
                        )
                    }
                    else -> SessionUiState.NeedsOnboarding
                }
            }
        }
    }.catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emit(SessionUiState.Error((fsError ?: error).friendlyMessage()))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SessionUiState.Loading
    )

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig().safeState(AppConfig())

    // ---- Role-Scoped Data Streams ----
    private val activeProfileFlow: Flow<UserProfile?> = sessionState.map {
        (it as? SessionUiState.Ready)?.profile
    }

    val properties: StateFlow<List<PropertyListing>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.TENANT -> repository.observeApprovedProperties()
            UserRole.LANDLORD -> repository.observeLandlordProperties(currentUserId)
            UserRole.ADMIN -> repository.observeAllProperties()
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val rentalRequests: StateFlow<List<RentalRequestRecord>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.TENANT -> repository.observeTenantRequests(currentUserId)
            UserRole.LANDLORD -> repository.observeLandlordRequests(currentUserId)
            UserRole.ADMIN -> repository.observeAllRequests()
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val rentalAgreements: StateFlow<List<RentalAgreementRecord>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.TENANT -> repository.observeTenantAgreements(currentUserId)
            UserRole.LANDLORD -> repository.observeLandlordAgreements(currentUserId)
            UserRole.ADMIN -> repository.observeAllAgreements()
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val payments: StateFlow<List<PaymentRecord>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.TENANT -> repository.observeTenantPayments(currentUserId)
            UserRole.LANDLORD -> repository.observeLandlordPayments(currentUserId)
            UserRole.ADMIN -> repository.observeAllPayments()
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val commissions: StateFlow<List<CommissionRecord>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.LANDLORD -> repository.observeLandlordCommissions(currentUserId)
            UserRole.ADMIN -> repository.observeAllCommissions()
            else -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val maintenanceRequests: StateFlow<List<MaintenanceRecord>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.TENANT -> repository.observeTenantMaintenance(currentUserId)
            UserRole.ADMIN -> repository.observeAllMaintenance()
            else -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val reviews: StateFlow<List<PropertyReview>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.ADMIN -> repository.observeAllReviews()
            UserRole.TENANT, UserRole.LANDLORD -> repository.observeApprovedReviews()
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val notifications: StateFlow<List<NotificationItem>> = activeProfileFlow.flatMapLatest { profile ->
        when (profile?.parsedRole) {
            UserRole.ADMIN -> repository.observeNotifications("ADMIN")
            UserRole.TENANT, UserRole.LANDLORD -> repository.observeNotifications(currentUserId)
            null -> flowOf(emptyList())
        }
    }.safeState(emptyList())

    val allUsers: StateFlow<List<UserProfile>> = activeProfileFlow.flatMapLatest { profile ->
        if (profile?.parsedRole == UserRole.ADMIN) repository.observeAllUsers()
        else flowOf(emptyList())
    }.safeState(emptyList())

    val ownMessages: StateFlow<List<ChatMessage>> = activeProfileFlow.flatMapLatest { profile ->
        if (profile != null && (profile.parsedRole == UserRole.TENANT || profile.parsedRole == UserRole.LANDLORD)) {
            repository.observeOwnConversationMessages(currentUserId, profile.parsedRole)
        } else flowOf(emptyList())
    }.safeState(emptyList())

    val adminConversations: StateFlow<List<ConversationThread>> = activeProfileFlow.flatMapLatest { profile ->
        if (profile?.parsedRole == UserRole.ADMIN) repository.observeAllConversations()
        else flowOf(emptyList())
    }.safeState(emptyList())

    private val _selectedAdminConversationId = MutableStateFlow<String?>(null)
    val selectedAdminConversationId: StateFlow<String?> = _selectedAdminConversationId.asStateFlow()

    val selectedAdminMessages: StateFlow<List<ChatMessage>> = _selectedAdminConversationId.flatMapLatest { convId ->
        if (convId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeAdminConversationMessages(convId)
    }.safeState(emptyList())

    fun selectAdminConversation(conversationId: String?) {
        _selectedAdminConversationId.value = conversationId
    }

    // ---- Actions ----

    private fun runMutation(successMessage: String, block: suspend () -> Result<*>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    _feedback.value = successMessage
                }.onFailure { err ->
                    _feedback.value = err.friendlyMessage()
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun completeOnboarding(fullName: String, phone: String, city: String, role: UserRole) {
        require(role == UserRole.TENANT || role == UserRole.LANDLORD) { "Only Tenant or Landlord registration is public." }
        runMutation("Welcome to Me Yone Landlord!") {
            repository.createUserProfile(currentUserId, userEmail, fullName, phone, city, role)
        }
    }

    fun updateProfile(fullName: String, phone: String, city: String) {
        runMutation("Profile updated successfully.") {
            repository.updateOwnProfile(currentUserId, fullName, phone, city)
        }
    }

    fun setUserStatus(targetUid: String, status: AccountStatus) {
        runMutation("Account set to ${status.label}.") {
            repository.setUserAccountStatus(targetUid, status)
        }
    }

    fun createProperty(
        profile: UserProfile,
        title: String,
        description: String,
        category: PropertyCategory,
        bedrooms: Long,
        bathrooms: Long,
        address: String,
        location: String,
        monthlyRentSle: Long,
        paymentFrequency: RentPeriod,
        imageKeys: List<String>
    ) {
        runMutation("Property submitted for Administration approval.") {
            repository.createProperty(
                profile.userId, profile.fullName, title, description, category,
                bedrooms, bathrooms, address, location, monthlyRentSle, paymentFrequency, imageKeys
            )
        }
    }

    fun updateProperty(
        propertyId: String,
        title: String,
        description: String,
        category: PropertyCategory,
        bedrooms: Long,
        bathrooms: Long,
        address: String,
        location: String,
        monthlyRentSle: Long,
        paymentFrequency: RentPeriod,
        imageKeys: List<String>,
        resubmit: Boolean
    ) {
        runMutation(if (resubmit) "Property updated & resubmitted for review." else "Property updated.") {
            repository.updatePropertyDetails(
                propertyId, title, description, category, bedrooms, bathrooms,
                address, location, monthlyRentSle, paymentFrequency, imageKeys, resubmit
            )
        }
    }

    fun updateAvailability(propertyId: String, availability: AvailabilityStatus) {
        runMutation("Availability updated to ${availability.label}.") {
            repository.updatePropertyAvailability(propertyId, availability)
        }
    }

    fun moderateProperty(property: PropertyListing, approval: ApprovalStatus, reason: String?) {
        runMutation("Property marked ${approval.label}.") {
            repository.moderateProperty(property, approval, reason)
        }
    }

    fun applyForProperty(property: PropertyListing, tenant: UserProfile, moveInDate: String, notes: String) {
        runMutation("Rental application sent to Administration.") {
            repository.submitRentalRequest(property, tenant, moveInDate, notes)
        }
    }

    fun updateRequestStatus(request: RentalRequestRecord, status: RentalRequestStatus, notes: String) {
        runMutation("Application marked ${status.label}.") {
            repository.updateRentalRequestStatus(request, status, notes)
        }
    }

    fun finalizeAgreement(
        request: RentalRequestRecord,
        rentAmountSle: Long,
        frequency: String,
        startDate: String,
        endDate: String,
        terms: String
    ) {
        runMutation("Agreement finalized. Property is now marked Rented.") {
            repository.finalizeAgreement(request, rentAmountSle, frequency, startDate, endDate, terms)
        }
    }

    fun recordOfflinePayment(
        agreement: RentalAgreementRecord,
        amountSle: Long,
        method: PaymentMethod,
        period: String,
        date: String,
        reference: String
    ) {
        runMutation("Offline payment recorded and sent for Admin verification.") {
            repository.recordOfflinePayment(agreement, amountSle, method, period, date, reference)
        }
    }

    fun verifyPayment(payment: PaymentRecord, approve: Boolean, note: String) {
        val msg = if (approve) "Payment verified & 10% commission recorded." else "Payment rejected."
        runMutation(msg) {
            repository.verifyOfflinePayment(payment, approve, note)
        }
    }

    fun submitMaintenance(
        agreement: RentalAgreementRecord,
        category: MaintenanceCategory,
        description: String,
        imageKeys: List<String>
    ) {
        runMutation("Maintenance request sent to Administration.") {
            repository.submitMaintenanceRequest(agreement, category, description, imageKeys)
        }
    }

    fun updateMaintenance(record: MaintenanceRecord, status: MaintenanceStatus, notes: String) {
        runMutation("Maintenance status updated to ${status.label}.") {
            repository.updateMaintenanceStatus(record, status, notes)
        }
    }

    fun sendMessageToAdmin(user: UserProfile, text: String) {
        if (text.isBlank()) return
        runMutation("Message sent to Administration.") {
            repository.sendMessageToAdmin(user, text)
        }
    }

    fun sendAdminReply(conversation: ConversationThread, adminName: String, text: String) {
        if (text.isBlank()) return
        runMutation("Reply sent.") {
            repository.sendAdminReply(conversation, adminName, text)
        }
    }

    fun submitReview(property: PropertyListing, author: UserProfile, rating: Int, comment: String) {
        runMutation("Review submitted for Administration moderation.") {
            repository.submitReview(property, author, rating, comment)
        }
    }

    fun moderateReview(reviewId: String, status: String) {
        runMutation("Review marked $status.") {
            repository.moderateReview(reviewId, status)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun broadcastAnnouncement(title: String, body: String) {
        val recipientIds = allUsers.value.map { it.userId }.filter { it.isNotBlank() }
        runMutation("Announcement published.") {
            repository.broadcastAnnouncement(title, body, recipientIds)
        }
    }
}
