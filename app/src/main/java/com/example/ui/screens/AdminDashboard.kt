package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.ADMIN_SUPPORT_PHONE
import com.example.data.AccountStatus
import com.example.data.ApprovalStatus
import com.example.data.ChatMessage
import com.example.data.CommissionCalculator
import com.example.data.CommissionRecord
import com.example.data.ConversationThread
import com.example.data.MaintenanceRecord
import com.example.data.MaintenanceStatus
import com.example.data.NotificationItem
import com.example.data.PaymentRecord
import com.example.data.PaymentVerificationStatus
import com.example.data.PropertyListing
import com.example.data.PropertyReview
import com.example.data.RentPeriod
import com.example.data.RentalAgreementRecord
import com.example.data.RentalRequestRecord
import com.example.data.RentalRequestStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatSle
import com.example.data.formatTimestamp
import com.example.ui.components.BadgeTone
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricCard
import com.example.ui.components.PropertyCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.launchDialer
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold600
import com.example.ui.theme.Gold700
import com.example.ui.theme.StatusRedFg

private enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    MANAGE("Manage"),
    FINANCE("Finance"),
    INBOX("Inbox"),
    ALERTS("Alerts")
}

private enum class AdminManageSection(val label: String) {
    USERS("Users"),
    LISTINGS("Listings"),
    APPLICATIONS("Apps"),
    MAINTENANCE("Care"),
    REVIEWS("Reviews")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(
    profile: UserProfile,
    users: List<UserProfile>,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>,
    commissions: List<CommissionRecord>,
    maintenanceRequests: List<MaintenanceRecord>,
    reviews: List<PropertyReview>,
    conversations: List<ConversationThread>,
    selectedConversationId: String?,
    selectedMessages: List<ChatMessage>,
    notifications: List<NotificationItem>,
    onSetUserStatus: (String, AccountStatus) -> Unit,
    onModerateProperty: (PropertyListing, ApprovalStatus, String?) -> Unit,
    onUpdateRequestStatus: (RentalRequestRecord, RentalRequestStatus, String) -> Unit,
    onFinalizeAgreement: (RentalRequestRecord, Long, String, String, String, String) -> Unit,
    onVerifyPayment: (PaymentRecord, Boolean, String) -> Unit,
    onUpdateMaintenance: (MaintenanceRecord, MaintenanceStatus, String) -> Unit,
    onModerateReview: (String, String) -> Unit,
    onSelectConversation: (String?) -> Unit,
    onSendAdminReply: (ConversationThread, String) -> Unit,
    onBroadcastAnnouncement: (String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var manageSection by remember { mutableStateOf(AdminManageSection.LISTINGS) }
    var rejectTargetProperty by remember { mutableStateOf<PropertyListing?>(null) }
    var agreementTargetRequest by remember { mutableStateOf<RentalRequestRecord?>(null) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }

    if (activeTab == AdminTab.INBOX && selectedConversationId != null) {
        BackHandler { onSelectConversation(null) }
    } else if (activeTab != AdminTab.OVERVIEW) {
        BackHandler { activeTab = AdminTab.OVERVIEW }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoMark(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("ADMINISTRATION", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "ME YONE LANDLORD · Control Console",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showAnnouncementDialog = true }) {
                        Icon(Icons.Filled.Campaign, contentDescription = "Broadcast announcement", tint = Gold700)
                    }
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                windowInsets = WindowInsets.statusBars
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                AdminTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = {
                            val icon = when (tab) {
                                AdminTab.OVERVIEW -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
                                AdminTab.MANAGE -> if (selected) Icons.Filled.ManageAccounts else Icons.Outlined.ManageAccounts
                                AdminTab.FINANCE -> if (selected) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance
                                AdminTab.INBOX -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
                                AdminTab.ALERTS -> if (selected) Icons.Filled.Notifications else Icons.Outlined.Notifications
                            }
                            if (tab == AdminTab.ALERTS && unreadCount > 0) {
                                BadgedBox(badge = { Badge(containerColor = Gold600) { Text("$unreadCount", color = Color.White) } }) {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(icon, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                AdminTab.OVERVIEW -> AdminOverviewTab(
                    users = users,
                    properties = properties,
                    requests = requests,
                    agreements = agreements,
                    payments = payments,
                    commissions = commissions,
                    maintenanceRequests = maintenanceRequests,
                    onJumpToListings = {
                        manageSection = AdminManageSection.LISTINGS
                        activeTab = AdminTab.MANAGE
                    },
                    onJumpToFinance = { activeTab = AdminTab.FINANCE },
                    onBroadcast = { showAnnouncementDialog = true }
                )
                AdminTab.MANAGE -> AdminManageTab(
                    section = manageSection,
                    onSectionChange = { manageSection = it },
                    users = users,
                    properties = properties,
                    requests = requests,
                    maintenanceRequests = maintenanceRequests,
                    reviews = reviews,
                    onSetUserStatus = onSetUserStatus,
                    onApproveProperty = { onModerateProperty(it, ApprovalStatus.APPROVED, null) },
                    onRejectProperty = { rejectTargetProperty = it },
                    onUpdateRequestStatus = onUpdateRequestStatus,
                    onOpenFinalizeAgreement = { agreementTargetRequest = it },
                    onUpdateMaintenance = onUpdateMaintenance,
                    onModerateReview = onModerateReview
                )
                AdminTab.FINANCE -> AdminFinanceTab(
                    payments = payments,
                    commissions = commissions,
                    onVerifyPayment = onVerifyPayment
                )
                AdminTab.INBOX -> AdminConversationsPanel(
                    adminName = profile.fullName.ifBlank { "Administration" },
                    conversations = conversations,
                    selectedConversationId = selectedConversationId,
                    messages = selectedMessages,
                    onSelectConversation = onSelectConversation,
                    onSendReply = onSendAdminReply
                )
                AdminTab.ALERTS -> Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = Emerald900,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Platform Settings", style = MaterialTheme.typography.titleSmall, color = Gold600)
                            Spacer(Modifier.height(4.dp))
                            Text("Support Phone: $ADMIN_SUPPORT_PHONE", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("Admin Email: $ADMIN_BOOTSTRAP_EMAIL", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("Commission Rate: 10% (Immutable rule-enforced) · Currency: SLE", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        NotificationsListScreen(notifications = notifications, onMarkRead = onMarkNotificationRead)
                    }
                }
            }
        }
    }

    rejectTargetProperty?.let { prop ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTargetProperty = null },
            title = { Text("Reject Property") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for landlord") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onModerateProperty(prop, ApprovalStatus.REJECTED, reason.ifBlank { "Listing does not meet requirements." })
                        rejectTargetProperty = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRedFg)
                ) { Text("Reject") }
            },
            dismissButton = { TextButton(onClick = { rejectTargetProperty = null }) { Text("Cancel") } }
        )
    }

    agreementTargetRequest?.let { req ->
        FinalizeAgreementDialog(
            request = req,
            onDismiss = { agreementTargetRequest = null },
            onConfirm = { rent, freq, start, end, terms ->
                onFinalizeAgreement(req, rent, freq, start, end, terms)
                agreementTargetRequest = null
            }
        )
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Announcement body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBroadcastAnnouncement(title, body)
                        showAnnouncementDialog = false
                    },
                    enabled = title.trim().length >= 2 && body.trim().length >= 2
                ) { Text("Broadcast") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>,
    commissions: List<CommissionRecord>,
    maintenanceRequests: List<MaintenanceRecord>,
    onJumpToListings: () -> Unit,
    onJumpToFinance: () -> Unit,
    onBroadcast: () -> Unit
) {
    val tenants = users.count { it.parsedRole == UserRole.TENANT }
    val landlords = users.count { it.parsedRole == UserRole.LANDLORD }
    val approvedProps = properties.count { it.parsedApproval == ApprovalStatus.APPROVED }
    val pendingProps = properties.count { it.parsedApproval == ApprovalStatus.PENDING }
    val verifiedPayments = payments.count { it.parsedVerificationStatus == PaymentVerificationStatus.VERIFIED }
    val pendingPayments = payments.count { it.parsedVerificationStatus == PaymentVerificationStatus.PENDING_VERIFICATION }
    val totalCommissionSle = commissions.sumOf { it.commissionAmountSle }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald900),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    StatusBadge("TOTAL 10% COMMISSION EARNED", BadgeTone.GOLD)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        formatSle(totalCommissionSle),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$verifiedPayments verified offline payments · $pendingPayments awaiting verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onJumpToFinance,
                            colors = ButtonDefaults.buttonColors(containerColor = Gold600, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) { Text("Verify Payments") }
                        OutlinedButton(
                            onClick = onBroadcast,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) { Text("Announce") }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Total Tenants", "$tenants", Icons.Filled.Groups, modifier = Modifier.weight(1f))
                MetricCard("Total Landlords", "$landlords", Icons.Filled.Groups, accentColor = Gold700, containerColor = Gold100, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Total Properties", "${properties.size}", Icons.Filled.Apartment, modifier = Modifier.weight(1f))
                MetricCard("Approved Live", "$approvedProps", Icons.Filled.Verified, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Pending Approvals", "$pendingProps", Icons.Filled.Apartment, accentColor = Gold700, containerColor = Gold100, modifier = Modifier.weight(1f))
                MetricCard("Applications", "${requests.size}", Icons.Filled.Description, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Active Leases", "${agreements.size}", Icons.Filled.Description, modifier = Modifier.weight(1f))
                MetricCard("Maintenance Tickets", "${maintenanceRequests.size}", Icons.Filled.Build, modifier = Modifier.weight(1f))
            }
        }
        if (pendingProps > 0) {
            item {
                Button(onClick = onJumpToListings, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Review $pendingProps Pending Property Listing${if (pendingProps == 1) "" else "s"}")
                }
            }
        }
    }
}

@Composable
private fun AdminManageTab(
    section: AdminManageSection,
    onSectionChange: (AdminManageSection) -> Unit,
    users: List<UserProfile>,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    maintenanceRequests: List<MaintenanceRecord>,
    reviews: List<PropertyReview>,
    onSetUserStatus: (String, AccountStatus) -> Unit,
    onApproveProperty: (PropertyListing) -> Unit,
    onRejectProperty: (PropertyListing) -> Unit,
    onUpdateRequestStatus: (RentalRequestRecord, RentalRequestStatus, String) -> Unit,
    onOpenFinalizeAgreement: (RentalRequestRecord) -> Unit,
    onUpdateMaintenance: (MaintenanceRecord, MaintenanceStatus, String) -> Unit,
    onModerateReview: (String, String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminManageSection.entries.forEach { s ->
                FilterChip(
                    selected = section == s,
                    onClick = { onSectionChange(s) },
                    label = { Text(s.label) },
                    modifier = Modifier.testTag("admin_manage_${s.name.lowercase()}")
                )
            }
        }

        if (section == AdminManageSection.USERS || section == AdminManageSection.LISTINGS) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search records...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (section) {
                AdminManageSection.USERS -> {
                    val filtered = users.filter {
                        search.isBlank() || it.fullName.contains(search, true) ||
                            it.email.contains(search, true) || it.phone.contains(search, true)
                    }
                    if (filtered.isEmpty()) {
                        item { EmptyStatePanel(Icons.Filled.Groups, "No Users Found", "Registered tenants and landlords appear here with their private contact numbers.") }
                    } else {
                        items(filtered, key = { it.id }) { u ->
                            val isSuspended = u.parsedAccountStatus == AccountStatus.SUSPENDED
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusBadge(u.parsedRole.label, if (u.parsedRole == UserRole.LANDLORD) BadgeTone.GOLD else BadgeTone.TEAL)
                                    }
                                    Text("Email: ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Phone: ${u.phone}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Emerald800)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                        OutlinedButton(onClick = { launchDialer(context, u.phone) }) {
                                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call")
                                        }
                                        if (u.parsedRole != UserRole.ADMIN) {
                                            Button(
                                                onClick = {
                                                    onSetUserStatus(u.userId, if (isSuspended) AccountStatus.ACTIVE else AccountStatus.SUSPENDED)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isSuspended) Emerald800 else StatusRedFg
                                                )
                                            ) {
                                                Text(if (isSuspended) "Reactivate" else "Suspend")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                AdminManageSection.LISTINGS -> {
                    val filtered = properties.filter {
                        search.isBlank() || it.title.contains(search, true) || it.location.contains(search, true)
                    }
                    if (filtered.isEmpty()) {
                        item { EmptyStatePanel(Icons.Filled.Apartment, "No Listings Yet", "Properties submitted by landlords will appear here for approval.") }
                    } else {
                        items(filtered, key = { it.id }) { prop ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    PropertyCoverImage(prop.imageKeys.firstOrNull(), prop.title, Modifier.fillMaxWidth().height(120.dp))
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(prop.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            StatusBadge(
                                                prop.parsedApproval.label,
                                                when (prop.parsedApproval) {
                                                    ApprovalStatus.APPROVED -> BadgeTone.GREEN
                                                    ApprovalStatus.PENDING -> BadgeTone.AMBER
                                                    ApprovalStatus.REJECTED -> BadgeTone.RED
                                                }
                                            )
                                        }
                                        Text("${prop.landlordName} · ${prop.location} · ${formatSle(prop.monthlyRentSle)} / ${prop.parsedRentPeriod.shortLabel}", style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onApproveProperty(prop) }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Approve")
                                            }
                                            OutlinedButton(onClick = { onRejectProperty(prop) }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Reject")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                AdminManageSection.APPLICATIONS -> {
                    if (requests.isEmpty()) {
                        item { EmptyStatePanel(Icons.Filled.Description, "No Rental Applications", "Tenant applications appear here for review and agreement finalization.") }
                    } else {
                        items(requests, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(req.propertyTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusBadge(req.parsedStatus.label, BadgeTone.TEAL)
                                    }
                                    Text("Tenant: ${req.tenantName}  ·  Landlord: ${req.landlordName}", style = MaterialTheme.typography.bodySmall)
                                    Text("Rent: ${formatSle(req.monthlyRentSle)} / ${req.parsedRentPeriod.shortLabel} · Move-in: ${req.preferredMoveInDate}", style = MaterialTheme.typography.bodySmall)
                                    if (!req.notes.isNullOrBlank()) Text("Notes: ${req.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (req.parsedStatus != RentalRequestStatus.APPROVED && req.parsedStatus != RentalRequestStatus.REJECTED) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onOpenFinalizeAgreement(req) }, modifier = Modifier.weight(1f)) {
                                                Text("Finalize Lease")
                                            }
                                            OutlinedButton(onClick = { onUpdateRequestStatus(req, RentalRequestStatus.REJECTED, "Declined after review.") }) {
                                                Text("Reject")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                AdminManageSection.MAINTENANCE -> {
                    if (maintenanceRequests.isEmpty()) {
                        item { EmptyStatePanel(Icons.Filled.Build, "No Maintenance Tickets", "Tenant maintenance requests appear here for Admin coordination.") }
                    } else {
                        items(maintenanceRequests, key = { it.id }) { m ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${m.parsedCategory.label} · ${m.propertyTitle}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusBadge(m.parsedStatus.label, BadgeTone.AMBER)
                                    }
                                    Text("Tenant: ${m.tenantName}", style = MaterialTheme.typography.labelSmall)
                                    Text(m.description, style = MaterialTheme.typography.bodySmall)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MaintenanceStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = m.parsedStatus == st,
                                                onClick = { onUpdateMaintenance(m, st, "Updated to ${st.label} by Administration.") },
                                                label = { Text(st.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                AdminManageSection.REVIEWS -> {
                    if (reviews.isEmpty()) {
                        item { EmptyStatePanel(Icons.Filled.Verified, "No Reviews", "Tenant property reviews await moderation here.") }
                    } else {
                        items(reviews, key = { it.id }) { rv ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${rv.propertyTitle} (★ ${rv.rating}/5)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusBadge(rv.moderationStatus, if (rv.moderationStatus == "APPROVED") BadgeTone.GREEN else BadgeTone.AMBER)
                                    }
                                    Text("${rv.authorName}: ${rv.comment}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onModerateReview(rv.id, "APPROVED") }, modifier = Modifier.weight(1f)) { Text("Approve") }
                                        OutlinedButton(onClick = { onModerateReview(rv.id, "REJECTED") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFinanceTab(
    payments: List<PaymentRecord>,
    commissions: List<CommissionRecord>,
    onVerifyPayment: (PaymentRecord, Boolean, String) -> Unit
) {
    val pending = payments.filter { it.parsedVerificationStatus == PaymentVerificationStatus.PENDING_VERIFICATION }
    val totalComm = commissions.sumOf { it.commissionAmountSle }
    val totalGross = commissions.sumOf { it.verifiedRentSle }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Verified Rent", formatSle(totalGross), Icons.Filled.Payments, modifier = Modifier.weight(1f))
                MetricCard("10% Earned", formatSle(totalComm), Icons.Filled.Percent, accentColor = Gold700, containerColor = Gold100, modifier = Modifier.weight(1f))
            }
        }
        item {
            SectionHeader(
                "Pending Verification (${pending.size})",
                subtitle = "Exact 10% commission is computed only upon verification."
            )
        }
        if (pending.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Payments,
                    title = "No Pending Payments",
                    subtitle = "When landlords record offline cash, bank transfer, or mobile money rent, verify them here."
                )
            }
        } else {
            items(pending, key = { it.id }) { pay ->
                val calc = CommissionCalculator.calculate(pay.amountSle)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, Gold600.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(pay.propertyTitle, style = MaterialTheme.typography.titleMedium)
                        Text("Landlord: ${pay.landlordName} · Tenant: ${pay.tenantName}", style = MaterialTheme.typography.bodySmall)
                        Text("${formatSle(pay.amountSle)} · ${pay.parsedMethod.label} · ${pay.paymentPeriod}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Ref: ${pay.reference} · Date: ${pay.paymentDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(color = Gold100, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Upon verify → Commission (10%): ${formatSle(calc.commissionAmountSle)}  ·  Landlord Net: ${formatSle(calc.landlordNetAmountSle)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald900,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onVerifyPayment(pay, true, "Verified by Administration.") },
                                modifier = Modifier.weight(1f).testTag("verify_payment_${pay.id}")
                            ) {
                                Text("Verify & Record 10%")
                            }
                            OutlinedButton(
                                onClick = { onVerifyPayment(pay, false, "Unable to confirm offline receipt.") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRedFg)
                            ) {
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        if (commissions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader("Immutable Commission Ledger (${commissions.size})")
            }
            items(commissions, key = { it.id }) { c ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.propertyTitle} (${c.landlordName})", style = MaterialTheme.typography.titleSmall)
                            Text("Verified: ${formatSle(c.verifiedRentSle)} · ${formatTimestamp(c.createdAt)}", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("+${formatSle(c.commissionAmountSle)}", style = MaterialTheme.typography.titleSmall, color = Gold700)
                            Text("Net: ${formatSle(c.landlordNetAmountSle)}", style = MaterialTheme.typography.labelSmall, color = Emerald800)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinalizeAgreementDialog(
    request: RentalRequestRecord,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, String, String, String) -> Unit
) {
    var rentText by remember { mutableStateOf(request.monthlyRentSle.toString()) }
    var frequency by remember { mutableStateOf(request.parsedRentPeriod.name) }
    var startDate by remember { mutableStateOf(request.preferredMoveInDate) }
    var endDate by remember { mutableStateOf("2028-01-15") }
    var terms by remember { mutableStateOf("Standard Sierra Leone residential tenancy terms. Offline rent payments verified by Me Yone Landlord Administration with a 10% platform commission.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finalize Rental Agreement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${request.propertyTitle} · ${request.tenantName}", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = rentText,
                    onValueChange = { rentText = it.filter(Char::isDigit) },
                    label = { Text("Agreed Rent (SLE)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RentPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = frequency == period.name,
                            onClick = { frequency = period.name },
                            label = { Text(period.label) }
                        )
                    }
                }
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Agreement Terms") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(rentText.toLongOrNull() ?: request.monthlyRentSle, frequency, startDate, endDate, terms) },
                enabled = (rentText.toLongOrNull() ?: 0L) > 0L && terms.trim().length >= 5
            ) {
                Text("Finalize & Mark Rented")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
