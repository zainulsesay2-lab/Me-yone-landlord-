package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.ApprovalStatus
import com.example.data.AvailabilityStatus
import com.example.data.ChatMessage
import com.example.data.CommissionCalculator
import com.example.data.CommissionRecord
import com.example.data.NotificationItem
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentVerificationStatus
import com.example.data.PropertyCategory
import com.example.data.PropertyListing
import com.example.data.RentPeriod
import com.example.data.RentalAgreementRecord
import com.example.data.RentalRequestRecord
import com.example.data.UserProfile
import com.example.data.formatSle
import com.example.data.formatTimestamp
import com.example.ui.components.AdminContactCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricCard
import com.example.ui.components.PRESET_PROPERTY_PHOTOS
import com.example.ui.components.PropertyCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold600
import com.example.ui.theme.Gold700

private enum class LandlordTab(val label: String) {
    HOME("Home"),
    PROPERTIES("Listings"),
    PAYMENTS("Payments"),
    CHAT("Admin"),
    PROFILE("Profile")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandlordDashboard(
    profile: UserProfile,
    appConfig: AppConfig,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>,
    commissions: List<CommissionRecord>,
    messages: List<ChatMessage>,
    notifications: List<NotificationItem>,
    onCreateProperty: (String, String, PropertyCategory, Long, Long, String, String, Long, RentPeriod, List<String>) -> Unit,
    onUpdateProperty: (String, String, String, PropertyCategory, Long, Long, String, String, Long, RentPeriod, List<String>, Boolean) -> Unit,
    onUpdateAvailability: (String, AvailabilityStatus) -> Unit,
    onRecordOfflinePayment: (RentalAgreementRecord, Long, PaymentMethod, String, String, String) -> Unit,
    onSendMessage: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by remember { mutableStateOf(LandlordTab.HOME) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showPropertyForm by remember { mutableStateOf(false) }
    var editingProperty by remember { mutableStateOf<PropertyListing?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }

    if (activeTab != LandlordTab.HOME) {
        BackHandler { activeTab = LandlordTab.HOME }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoMark(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("ME YONE LANDLORD", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                "Landlord Portal · ${profile.fullName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showNotificationsSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = Gold600) { Text("$unreadCount", color = Color.White) }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                windowInsets = WindowInsets.statusBars
            )
        },
        floatingActionButton = {
            when (activeTab) {
                LandlordTab.PROPERTIES -> FloatingActionButton(
                    onClick = { editingProperty = null; showPropertyForm = true },
                    containerColor = Emerald800,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_property_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add property")
                }
                LandlordTab.PAYMENTS -> if (agreements.isNotEmpty()) {
                    FloatingActionButton(
                        onClick = { showPaymentDialog = true },
                        containerColor = Gold600,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("record_payment_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Record offline rent payment")
                    }
                }
                else -> {}
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                LandlordTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    LandlordTab.HOME -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
                                    LandlordTab.PROPERTIES -> if (selected) Icons.Filled.Apartment else Icons.Outlined.Apartment
                                    LandlordTab.PAYMENTS -> if (selected) Icons.Filled.Payments else Icons.Outlined.Payments
                                    LandlordTab.CHAT -> if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                                    LandlordTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("landlord_tab_${tab.name.lowercase()}")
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
                LandlordTab.HOME -> LandlordHomeTab(
                    appConfig = appConfig,
                    properties = properties,
                    requests = requests,
                    agreements = agreements,
                    commissions = commissions,
                    onAddProperty = { editingProperty = null; showPropertyForm = true },
                    onRecordPayment = { showPaymentDialog = true }
                )
                LandlordTab.PROPERTIES -> LandlordPropertiesTab(
                    properties = properties,
                    onAdd = { editingProperty = null; showPropertyForm = true },
                    onEdit = { editingProperty = it; showPropertyForm = true },
                    onChangeAvailability = onUpdateAvailability
                )
                LandlordTab.PAYMENTS -> LandlordPaymentsTab(
                    agreements = agreements,
                    payments = payments,
                    commissions = commissions,
                    onRecordPayment = { showPaymentDialog = true }
                )
                LandlordTab.CHAT -> MediatedChatPanel(
                    currentUser = profile,
                    messages = messages,
                    onSendMessage = onSendMessage
                )
                LandlordTab.PROFILE -> ProfileAndContactTab(
                    profile = profile,
                    onUpdateProfile = onUpdateProfile,
                    onSignOut = onSignOut
                )
            }
        }
    }

    if (showPropertyForm) {
        PropertyEditorSheet(
            existing = editingProperty,
            onDismiss = { showPropertyForm = false; editingProperty = null },
            onSave = { title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images, resubmit ->
                val target = editingProperty
                if (target == null) {
                    onCreateProperty(title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images)
                } else {
                    onUpdateProperty(target.id, title, desc, cat, beds, baths, addr, loc, rent, rentPeriod, images, resubmit)
                }
                showPropertyForm = false
                editingProperty = null
            }
        )
    }

    if (showPaymentDialog && agreements.isNotEmpty()) {
        RecordOfflinePaymentDialog(
            agreements = agreements,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { ag, amt, method, period, date, ref ->
                onRecordOfflinePayment(ag, amt, method, period, date, ref)
                showPaymentDialog = false
            }
        )
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Box(modifier = Modifier.height(480.dp)) {
                NotificationsListScreen(
                    notifications = notifications,
                    onMarkRead = onMarkNotificationRead
                )
            }
        }
    }
}

@Composable
private fun LandlordHomeTab(
    appConfig: AppConfig,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    commissions: List<CommissionRecord>,
    onAddProperty: () -> Unit,
    onRecordPayment: () -> Unit
) {
    val approvedCount = properties.count { it.parsedApproval == ApprovalStatus.APPROVED }
    val totalNetSle = commissions.sumOf { it.landlordNetAmountSle }
    val totalCommSle = commissions.sumOf { it.commissionAmountSle }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("My Properties", "${properties.size}", Icons.Filled.Apartment, modifier = Modifier.weight(1f))
                MetricCard("Approved Live", "$approvedCount", Icons.Filled.CheckCircle, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    "Net Rent Verified",
                    formatSle(totalNetSle),
                    Icons.Filled.AccountBalanceWallet,
                    accentColor = Emerald800,
                    containerColor = Emerald100,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    "10% Admin Fee",
                    formatSle(totalCommSle),
                    Icons.Filled.Percent,
                    accentColor = Gold700,
                    containerColor = Gold100,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onAddProperty,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Listing")
                }
                OutlinedButton(
                    onClick = onRecordPayment,
                    enabled = agreements.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Log Offline Rent")
                }
            }
        }
        item {
            AdminContactCard(
                phone = appConfig.supportPhone,
                email = appConfig.supportEmail
            )
        }
        item {
            SectionHeader("Rental Applications (${requests.size})", subtitle = "Coordinated through Administration")
        }
        if (requests.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No applications received yet. Submit properties for approval to start receiving tenant inquiries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(requests, key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.propertyTitle, style = MaterialTheme.typography.titleSmall)
                            Text("Applicant: ${req.tenantName} · Move-in ${req.preferredMoveInDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(req.parsedStatus.label, BadgeTone.TEAL)
                    }
                }
            }
        }
    }
}

@Composable
private fun LandlordPropertiesTab(
    properties: List<PropertyListing>,
    onAdd: () -> Unit,
    onEdit: (PropertyListing) -> Unit,
    onChangeAvailability: (String, AvailabilityStatus) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("My Property Listings", subtitle = "Submit listings for Admin approval")
        }
        if (properties.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Apartment,
                    title = "No Properties Listed",
                    subtitle = "Add your first house, apartment, or room listing to submit it for Administration review.",
                    actionLabel = "Add Property",
                    onAction = onAdd
                )
            }
        } else {
            items(properties, key = { it.id }) { prop ->
                val approvalTone = when (prop.parsedApproval) {
                    ApprovalStatus.APPROVED -> BadgeTone.GREEN
                    ApprovalStatus.PENDING -> BadgeTone.AMBER
                    ApprovalStatus.REJECTED -> BadgeTone.RED
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        PropertyCoverImage(
                            imageKey = prop.imageKeys.firstOrNull(),
                            contentDescription = prop.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(prop.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusBadge(prop.parsedApproval.label, approvalTone)
                            }
                            Text("${prop.location} · ${formatSle(prop.monthlyRentSle)} / ${prop.parsedRentPeriod.shortLabel}", style = MaterialTheme.typography.bodySmall, color = Emerald800)
                            if (!prop.rejectionReason.isNullOrBlank() && prop.parsedApproval == ApprovalStatus.REJECTED) {
                                Text("Admin reason: ${prop.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Text("Availability", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AvailabilityStatus.entries.forEach { avail ->
                                    FilterChip(
                                        selected = prop.parsedAvailability == avail,
                                        onClick = { onChangeAvailability(prop.id, avail) },
                                        label = { Text(avail.label) }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onEdit(prop) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Details")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandlordPaymentsTab(
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>,
    commissions: List<CommissionRecord>,
    onRecordPayment: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = Gold100,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Gold600.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Offline Rent Only: Record cash, bank transfer, or mobile money received outside the app. Administration verifies every record and records the 10% commission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Emerald900,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        item {
            SectionHeader(
                title = "Payment Records (${payments.size})",
                trailing = {
                    if (agreements.isNotEmpty()) {
                        TextButton(onClick = onRecordPayment) { Text("+ Record") }
                    }
                }
            )
        }
        if (payments.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Payments,
                    title = "No Payments Logged",
                    subtitle = if (agreements.isEmpty())
                        "Once Administration finalizes a rental agreement for your property, you can log offline rent received here."
                    else "Tap below to record an offline rent payment for verification.",
                    actionLabel = if (agreements.isNotEmpty()) "Record Offline Payment" else null,
                    onAction = if (agreements.isNotEmpty()) onRecordPayment else null
                )
            }
        } else {
            items(payments, key = { it.id }) { pay ->
                val tone = when (pay.parsedVerificationStatus) {
                    PaymentVerificationStatus.VERIFIED -> BadgeTone.GREEN
                    PaymentVerificationStatus.PENDING_VERIFICATION -> BadgeTone.AMBER
                    PaymentVerificationStatus.REJECTED -> BadgeTone.RED
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pay.propertyTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusBadge(pay.parsedVerificationStatus.label, tone)
                        }
                        Text("${formatSle(pay.amountSle)} · ${pay.parsedMethod.label} · ${pay.paymentPeriod}", style = MaterialTheme.typography.bodySmall)
                        Text("Ref: ${pay.reference} · Date: ${pay.paymentDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (pay.parsedVerificationStatus == PaymentVerificationStatus.VERIFIED) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "10% Commission: ${formatSle(pay.commissionAmountSle)}  ·  Net Amount: ${formatSle(pay.landlordNetAmountSle)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald800
                            )
                        }
                    }
                }
            }
        }

        if (commissions.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader("10% Commission Deductions")
            }
            items(commissions, key = { it.id }) { c ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.propertyTitle, style = MaterialTheme.typography.titleSmall)
                            Text("Verified: ${formatSle(c.verifiedRentSle)} · ${formatTimestamp(c.createdAt)}", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("-${formatSle(c.commissionAmountSle)}", style = MaterialTheme.typography.titleSmall, color = Gold700)
                            Text("Net: ${formatSle(c.landlordNetAmountSle)}", style = MaterialTheme.typography.labelSmall, color = Emerald800)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PropertyEditorSheet(
    existing: PropertyListing?,
    onDismiss: () -> Unit,
    onSave: (String, String, PropertyCategory, Long, Long, String, String, Long, RentPeriod, List<String>, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember { mutableStateOf(existing?.parsedCategory ?: PropertyCategory.HOUSE) }
    var bedrooms by remember { mutableStateOf((existing?.bedrooms ?: 2L).toString()) }
    var bathrooms by remember { mutableStateOf((existing?.bathrooms ?: 1L).toString()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var location by remember { mutableStateOf(existing?.location ?: "Hill Station, Freetown") }
    var rent by remember { mutableStateOf(existing?.monthlyRentSle?.takeIf { it > 0 }?.toString().orEmpty()) }
    var paymentFrequency by remember { mutableStateOf(existing?.parsedRentPeriod ?: RentPeriod.MONTHLY) }
    val selectedImages = remember {
        mutableStateListOf<String>().apply {
            addAll(existing?.imageKeys?.ifEmpty { listOf("hillstation") } ?: listOf("hillstation"))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && selectedImages.size < 10) {
            selectedImages.add(uri.toString())
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (existing == null) "Add Property Listing" else "Edit Property",
                style = MaterialTheme.typography.headlineSmall
            )
            Text("Photos (select preset gallery art or pick from device)", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PRESET_PROPERTY_PHOTOS) { preset ->
                    val chosen = selectedImages.contains(preset.key)
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (chosen && selectedImages.size > 1) selectedImages.remove(preset.key)
                                else if (!chosen) selectedImages.add(preset.key)
                            }
                    ) {
                        PropertyCoverImage(preset.key, preset.label, modifier = Modifier.fillMaxSize())
                        if (chosen) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = Gold600,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.height(74.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                            Text("Gallery", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Property Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (min 10 chars)") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())

            Text("Category", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PropertyCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bedrooms,
                    onValueChange = { bedrooms = it.filter(Char::isDigit) },
                    label = { Text("Bedrooms") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bathrooms,
                    onValueChange = { bathrooms = it.filter(Char::isDigit) },
                    label = { Text("Bathrooms") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Rent Period", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RentPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = paymentFrequency == period,
                        onClick = { paymentFrequency = period },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("rent_period_${period.name.lowercase()}")
                    )
                }
            }
            OutlinedTextField(
                value = rent,
                onValueChange = { rent = it.filter(Char::isDigit) },
                label = { Text("Rent Amount (SLE / ${paymentFrequency.label})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Area / District (e.g. Lumley, Freetown)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Street Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            val parsedRent = rent.toLongOrNull() ?: 0L
            val isValid = title.trim().length >= 3 && description.trim().length >= 10 &&
                address.trim().length >= 3 && location.trim().length >= 2 && parsedRent > 0L

            Button(
                onClick = {
                    onSave(
                        title, description, category,
                        bedrooms.toLongOrNull() ?: 1L,
                        bathrooms.toLongOrNull() ?: 1L,
                        address, location, parsedRent, paymentFrequency,
                        selectedImages.toList(),
                        existing?.parsedApproval == ApprovalStatus.REJECTED
                    )
                },
                enabled = isValid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_property_button")
            ) {
                Text(if (existing == null) "Submit for Admin Approval" else "Save Changes")
            }
        }
    }
}

@Composable
private fun RecordOfflinePaymentDialog(
    agreements: List<RentalAgreementRecord>,
    onDismiss: () -> Unit,
    onSubmit: (RentalAgreementRecord, Long, PaymentMethod, String, String, String) -> Unit
) {
    var selectedAg by remember { mutableStateOf(agreements.first()) }
    var amountText by remember { mutableStateOf(agreements.first().rentAmountSle.toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var period by remember { mutableStateOf("January 2027") }
    var date by remember { mutableStateOf("2027-01-05") }
    var reference by remember { mutableStateOf("") }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val preview = if (parsedAmount > 0) CommissionCalculator.calculate(parsedAmount) else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Offline Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Lease: ${selectedAg.propertyTitle} (${selectedAg.tenantName})", style = MaterialTheme.typography.titleSmall)
                if (agreements.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        agreements.forEach { ag ->
                            FilterChip(selected = selectedAg.id == ag.id, onClick = { selectedAg = ag; amountText = ag.rentAmountSle.toString() }, label = { Text(ag.propertyTitle) })
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Amount Received (SLE)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (preview != null) {
                    Surface(color = Gold100, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Est. 10% Commission: ${formatSle(preview.commissionAmountSle)}  ·  Net: ${formatSle(preview.landlordNetAmountSle)}\n(Calculated officially upon Admin verification.)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald900,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                    }
                }
                OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Payment Period (e.g. Jan 2027)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Payment Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("Receipt / Reference Details") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedAg, parsedAmount, method, period, date, reference) },
                enabled = parsedAmount > 0L && period.trim().length >= 3 && reference.trim().length >= 2
            ) {
                Text("Submit for Verification")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
