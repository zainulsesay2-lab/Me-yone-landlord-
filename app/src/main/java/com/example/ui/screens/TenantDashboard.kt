package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AvailabilityStatus
import com.example.data.ChatMessage
import com.example.data.MaintenanceCategory
import com.example.data.MaintenanceRecord
import com.example.data.MaintenanceStatus
import com.example.data.NotificationItem
import com.example.data.PaymentRecord
import com.example.data.PaymentVerificationStatus
import com.example.data.PropertyCategory
import com.example.data.PropertyListing
import com.example.data.PropertyReview
import com.example.data.RentalAgreementRecord
import com.example.data.RentalRequestRecord
import com.example.data.RentalRequestStatus
import com.example.data.UserProfile
import com.example.data.formatSle
import com.example.data.formatTimestamp
import com.example.ui.components.AdminContactCard
import com.example.ui.components.BadgeTone
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PropertyCoverImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold600

private enum class TenantTab(val label: String) {
    BROWSE("Browse"),
    LEASE("My Lease"),
    CARE("Care"),
    CHAT("Admin"),
    PROFILE("Profile")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantDashboard(
    profile: UserProfile,
    appConfig: AppConfig,
    properties: List<PropertyListing>,
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>,
    maintenanceRequests: List<MaintenanceRecord>,
    reviews: List<PropertyReview>,
    messages: List<ChatMessage>,
    notifications: List<NotificationItem>,
    onApplyProperty: (PropertyListing, String, String) -> Unit,
    onSubmitMaintenance: (RentalAgreementRecord, MaintenanceCategory, String) -> Unit,
    onSubmitReview: (PropertyListing, Int, String) -> Unit,
    onSendMessage: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var activeTab by remember { mutableStateOf(TenantTab.BROWSE) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var selectedProperty by remember { mutableStateOf<PropertyListing?>(null) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }

    if (activeTab != TenantTab.BROWSE) {
        BackHandler { activeTab = TenantTab.BROWSE }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandLogoMark(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "ME YONE LANDLORD",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Tenant Portal · ${profile.fullName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("tenant_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = Gold600) {
                                        Text("$unreadCount", color = Color.White)
                                    }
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
            if (activeTab == TenantTab.CARE && agreements.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showMaintenanceDialog = true },
                    containerColor = Emerald800,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("new_maintenance_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Submit maintenance request")
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                TenantTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    TenantTab.BROWSE -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                    TenantTab.LEASE -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
                                    TenantTab.CARE -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
                                    TenantTab.CHAT -> if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                                    TenantTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier.testTag("tenant_tab_${tab.name.lowercase()}")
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
                TenantTab.BROWSE -> TenantBrowseTab(
                    appConfig = appConfig,
                    properties = properties,
                    onPropertyClick = { selectedProperty = it }
                )
                TenantTab.LEASE -> TenantLeaseTab(
                    requests = requests,
                    agreements = agreements,
                    payments = payments
                )
                TenantTab.CARE -> TenantMaintenanceTab(
                    agreements = agreements,
                    maintenanceRequests = maintenanceRequests,
                    onNewRequest = { showMaintenanceDialog = true }
                )
                TenantTab.CHAT -> MediatedChatPanel(
                    currentUser = profile,
                    messages = messages,
                    onSendMessage = onSendMessage
                )
                TenantTab.PROFILE -> ProfileAndContactTab(
                    profile = profile,
                    onUpdateProfile = onUpdateProfile,
                    onSignOut = onSignOut
                )
            }
        }
    }

    selectedProperty?.let { property ->
        val propReviews = reviews.filter { it.propertyId == property.id }
        PropertyDetailSheet(
            property = property,
            reviews = propReviews,
            alreadyApplied = requests.any {
                it.propertyId == property.id && it.parsedStatus != RentalRequestStatus.REJECTED
            },
            onDismiss = { selectedProperty = null },
            onApply = { date, notes ->
                onApplyProperty(property, date, notes)
                selectedProperty = null
            },
            onSubmitReview = { rating, comment ->
                onSubmitReview(property, rating, comment)
            }
        )
    }

    if (showMaintenanceDialog && agreements.isNotEmpty()) {
        SubmitMaintenanceDialog(
            agreements = agreements,
            onDismiss = { showMaintenanceDialog = false },
            onSubmit = { agreement, category, desc ->
                onSubmitMaintenance(agreement, category, desc)
                showMaintenanceDialog = false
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
private fun TenantBrowseTab(
    appConfig: AppConfig,
    properties: List<PropertyListing>,
    onPropertyClick: (PropertyListing) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PropertyCategory?>(null) }
    var availableOnly by remember { mutableStateOf(false) }

    val filtered = remember(properties, searchQuery, selectedCategory, availableOnly) {
        properties.filter { prop ->
            val matchesQuery = searchQuery.isBlank() ||
                prop.title.contains(searchQuery, ignoreCase = true) ||
                prop.location.contains(searchQuery, ignoreCase = true) ||
                prop.address.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == null || prop.parsedCategory == selectedCategory
            val matchesAvail = !availableOnly || prop.parsedAvailability == AvailabilityStatus.AVAILABLE
            matchesQuery && matchesCat && matchesAvail
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Welcome Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(150.dp)) {
                    PropertyCoverImage(
                        imageKey = "hero_freetown",
                        contentDescription = "Freetown Sierra Leone homes",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Emerald900.copy(alpha = 0.9f), Emerald800.copy(alpha = 0.35f))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.CenterStart),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusBadge("VERIFIED RENTALS", BadgeTone.GOLD)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Find Your Next Home",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                "Every listing is reviewed by Administration\nbefore going live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        if (appConfig.announcement.isNotBlank()) {
            item {
                Surface(
                    color = Gold100,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Gold600.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = appConfig.announcement,
                        style = MaterialTheme.typography.bodySmall,
                        color = Emerald900,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Search & Filters
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Hill Station, Lumley, Bo, Kenema...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tenant_property_search")
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = availableOnly,
                    onClick = { availableOnly = !availableOnly },
                    label = { Text("Available Only") }
                )
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") }
                )
                PropertyCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.label) }
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Approved Listings",
                subtitle = "${filtered.size} propert${if (filtered.size == 1) "y" else "ies"} found"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Home,
                    title = "No Listings Available Yet",
                    subtitle = "Once landlords submit properties and Administration approves them, they will appear here for you to browse and apply."
                )
            }
        } else {
            items(filtered, key = { it.id }) { prop ->
                TenantPropertyCard(property = prop, onClick = { onPropertyClick(prop) })
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            AdminContactCard(
                phone = appConfig.supportPhone,
                email = appConfig.supportEmail
            )
        }
    }
}

@Composable
private fun TenantPropertyCard(property: PropertyListing, onClick: () -> Unit) {
    val availTone = when (property.parsedAvailability) {
        AvailabilityStatus.AVAILABLE -> BadgeTone.GREEN
        AvailabilityStatus.RESERVED -> BadgeTone.AMBER
        AvailabilityStatus.RENTED -> BadgeTone.TEAL
        AvailabilityStatus.UNAVAILABLE -> BadgeTone.RED
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("property_card_${property.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                PropertyCoverImage(
                    imageKey = property.imageKeys.firstOrNull(),
                    contentDescription = property.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusBadge(property.parsedAvailability.label, availTone)
                    StatusBadge(property.parsedCategory.label, BadgeTone.NEUTRAL)
                }
                Surface(
                    color = Emerald900.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${formatSle(property.monthlyRentSle)} / ${property.parsedRentPeriod.shortLabel}",
                        color = Gold600,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    property.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Emerald800,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        property.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bed, contentDescription = null, tint = Emerald800, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${property.bedrooms} Bed", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bathtub, contentDescription = null, tint = Emerald800, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${property.bathrooms} Bath", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PropertyDetailSheet(
    property: PropertyListing,
    reviews: List<PropertyReview>,
    alreadyApplied: Boolean,
    onDismiss: () -> Unit,
    onApply: (moveInDate: String, notes: String) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit
) {
    var moveInDate by remember { mutableStateOf("2027-01-15") }
    var applyNotes by remember { mutableStateOf("") }
    var showApplyForm by remember { mutableStateOf(false) }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    var showReviewForm by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val gallery = property.imageKeys.ifEmpty { listOf("hillstation") }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(gallery) { imgKey ->
                    PropertyCoverImage(
                        imageKey = imgKey,
                        contentDescription = property.title,
                        modifier = Modifier
                            .width(290.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(property.parsedAvailability.label, if (property.parsedAvailability == AvailabilityStatus.AVAILABLE) BadgeTone.GREEN else BadgeTone.AMBER)
                Text(
                    "${formatSle(property.monthlyRentSle)} / ${property.parsedRentPeriod.label}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Emerald800
                )
            }
            Text(property.title, style = MaterialTheme.typography.headlineMedium)
            Text(
                "${property.address} · ${property.location}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(property.description, style = MaterialTheme.typography.bodyMedium)

            Surface(
                color = Emerald100.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "All applications and landlord coordination are securely handled through Administration. Landlord contact numbers remain private.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Emerald900,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (property.parsedAvailability == AvailabilityStatus.AVAILABLE && !alreadyApplied) {
                if (!showApplyForm) {
                    Button(
                        onClick = { showApplyForm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_apply_form_button")
                    ) {
                        Text("Submit Rental Application")
                    }
                } else {
                    OutlinedTextField(
                        value = moveInDate,
                        onValueChange = { moveInDate = it },
                        label = { Text("Preferred Move-in Date") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = applyNotes,
                        onValueChange = { applyNotes = it },
                        label = { Text("Message to Administration (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onApply(moveInDate, applyNotes) },
                        enabled = moveInDate.trim().length >= 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_rental_application_button")
                    ) {
                        Text("Send Application to Admin")
                    }
                }
            } else if (alreadyApplied) {
                StatusBadge("Application already submitted", BadgeTone.TEAL)
            }

            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Approved Reviews (${reviews.size})",
                trailing = {
                    TextButton(onClick = { showReviewForm = !showReviewForm }) {
                        Text(if (showReviewForm) "Cancel" else "Write Review")
                    }
                }
            )
            if (showReviewForm) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { reviewRating = star }) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= reviewRating) Gold600 else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reviewComment,
                    onValueChange = { reviewComment = it },
                    label = { Text("Your review (moderated by Admin)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (reviewComment.trim().length >= 5) {
                            onSubmitReview(reviewRating, reviewComment)
                            reviewComment = ""
                            showReviewForm = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit Review")
                }
            }
            reviews.forEach { review ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                            Text("★ ${review.rating}/5", color = Gold600, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(review.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun TenantLeaseTab(
    requests: List<RentalRequestRecord>,
    agreements: List<RentalAgreementRecord>,
    payments: List<PaymentRecord>
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("My Rental Applications") }
        if (requests.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Description,
                    title = "No Applications Yet",
                    subtitle = "Browse approved homes and submit an application through Administration."
                )
            }
        } else {
            items(requests, key = { it.id }) { req ->
                val tone = when (req.parsedStatus) {
                    RentalRequestStatus.SUBMITTED -> BadgeTone.AMBER
                    RentalRequestStatus.UNDER_REVIEW -> BadgeTone.TEAL
                    RentalRequestStatus.APPROVED -> BadgeTone.GREEN
                    RentalRequestStatus.REJECTED -> BadgeTone.RED
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.propertyTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(req.parsedStatus.label, tone)
                        }
                        Text("${req.propertyLocation} · ${formatSle(req.monthlyRentSle)} / ${req.parsedRentPeriod.shortLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("Preferred move-in: ${req.preferredMoveInDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!req.adminDecisionNotes.isNullOrBlank()) {
                            Text("Admin note: ${req.adminDecisionNotes}", style = MaterialTheme.typography.bodySmall, color = Emerald800)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(6.dp)); SectionHeader("Active Rental Agreements") }
        if (agreements.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Agreements appear here once Administration approves your application and finalizes the lease.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(agreements, key = { it.id }) { ag ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald100.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, Emerald800.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ag.propertyTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(ag.status, BadgeTone.GREEN)
                        }
                        Text("${formatSle(ag.rentAmountSle)} · ${ag.parsedRentPeriod.label}", style = MaterialTheme.typography.titleSmall, color = Emerald800)
                        Text("Term: ${ag.startDate} to ${ag.endDate}", style = MaterialTheme.typography.bodySmall)
                        Text("Terms: ${ag.terms}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader("My Payment Records", subtitle = "All rent payments are settled offline outside this app.")
        }
        if (payments.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No offline payment records yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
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
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pay.propertyTitle, style = MaterialTheme.typography.titleSmall)
                            Text("${pay.paymentPeriod} · ${pay.parsedMethod.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Ref: ${pay.reference} · ${pay.paymentDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatSle(pay.amountSle), style = MaterialTheme.typography.titleSmall, color = Emerald800)
                            Spacer(Modifier.height(4.dp))
                            StatusBadge(pay.parsedVerificationStatus.label, tone)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TenantMaintenanceTab(
    agreements: List<RentalAgreementRecord>,
    maintenanceRequests: List<MaintenanceRecord>,
    onNewRequest: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Maintenance Requests",
                subtitle = "Sent directly to Administration — never direct to landlords."
            )
        }
        if (agreements.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Build,
                    title = "No Active Lease Found",
                    subtitle = "Once you have a finalized rental agreement, you can submit maintenance requests here for Administration to coordinate."
                )
            }
        } else if (maintenanceRequests.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Build,
                    title = "Everything Looks Great",
                    subtitle = "Need plumbing, electrical, or security repairs? Submit a ticket to Administration.",
                    actionLabel = "Report an Issue",
                    onAction = onNewRequest
                )
            }
        } else {
            items(maintenanceRequests, key = { it.id }) { m ->
                val tone = when (m.parsedStatus) {
                    MaintenanceStatus.SUBMITTED -> BadgeTone.AMBER
                    MaintenanceStatus.UNDER_REVIEW, MaintenanceStatus.ASSIGNED -> BadgeTone.TEAL
                    MaintenanceStatus.IN_PROGRESS -> BadgeTone.GOLD
                    MaintenanceStatus.COMPLETED -> BadgeTone.GREEN
                    MaintenanceStatus.REJECTED -> BadgeTone.RED
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${m.parsedCategory.label} · ${m.propertyTitle}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusBadge(m.parsedStatus.label, tone)
                        }
                        Text(m.description, style = MaterialTheme.typography.bodySmall)
                        Text("Submitted ${formatTimestamp(m.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!m.adminNotes.isNullOrBlank()) {
                            Text("Admin update: ${m.adminNotes}", style = MaterialTheme.typography.bodySmall, color = Emerald800)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmitMaintenanceDialog(
    agreements: List<RentalAgreementRecord>,
    onDismiss: () -> Unit,
    onSubmit: (RentalAgreementRecord, MaintenanceCategory, String) -> Unit
) {
    var selectedAgreement by remember { mutableStateOf(agreements.first()) }
    var selectedCategory by remember { mutableStateOf(MaintenanceCategory.PLUMBING) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Maintenance Issue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Property: ${selectedAgreement.propertyTitle}", style = MaterialTheme.typography.titleSmall)
                if (agreements.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        agreements.forEach { ag ->
                            FilterChip(
                                selected = selectedAgreement.id == ag.id,
                                onClick = { selectedAgreement = ag },
                                label = { Text(ag.propertyTitle, maxLines = 1) }
                            )
                        }
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MaintenanceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe the issue clearly") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedAgreement, selectedCategory, description) },
                enabled = description.trim().length >= 5
            ) {
                Text("Send to Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ProfileAndContactTab(
    profile: UserProfile,
    onUpdateProfile: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var city by remember(profile.city) { mutableStateOf(profile.city) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Emerald100),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        profile.fullName.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Emerald800
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                    Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    StatusBadge(profile.parsedRole.label, BadgeTone.GOLD)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Personal Details", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (private to Admin)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onUpdateProfile(fullName, phone, city) },
                    enabled = fullName.trim().length >= 2 && phone.trim().length >= 6,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Changes")
                }
            }
        }

        AdminContactCard()

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
        }
    }
}
