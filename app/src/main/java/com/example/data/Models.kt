package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

const val ADMIN_BOOTSTRAP_EMAIL = "zainulsesay2@gmail.com"
const val ADMIN_SUPPORT_PHONE = "+23273089794"
const val COMMISSION_RATE_PERCENT = 10

enum class UserRole(val label: String) {
    TENANT("Tenant"),
    LANDLORD("Landlord"),
    ADMIN("Administration");

    companion object {
        fun fromRaw(raw: String?): UserRole = entries.firstOrNull { it.name == raw } ?: TENANT
    }
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): AccountStatus = entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class PropertyCategory(val label: String) {
    HOUSE("House"),
    APARTMENT("Apartment"),
    SELF_CONTAINED("Self-Contained"),
    DUPLEX("Duplex"),
    ROOM("Single Room"),
    COMMERCIAL("Commercial");

    companion object {
        fun fromRaw(raw: String?): PropertyCategory = entries.firstOrNull { it.name == raw } ?: HOUSE
    }
}

enum class AvailabilityStatus(val label: String) {
    AVAILABLE("Available"),
    RESERVED("Reserved"),
    RENTED("Rented"),
    UNAVAILABLE("Unavailable");

    companion object {
        fun fromRaw(raw: String?): AvailabilityStatus = entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class RentPeriod(val label: String, val shortLabel: String) {
    MONTHLY("1 Month", "mo"),
    QUARTERLY("3 Months", "3 mo"),
    SEMI_ANNUAL("6 Months", "6 mo"),
    ANNUAL("1 Year", "yr"),
    WEEKLY("1 Week", "wk");

    companion object {
        fun fromRaw(raw: String?): RentPeriod = entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class RentalRequestStatus(val label: String) {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): RentalRequestStatus = entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK_TRANSFER("Bank Transfer"),
    MOBILE_MONEY("Mobile Money"),
    OTHER("Other Offline");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod = entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentVerificationStatus(val label: String) {
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Verified"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): PaymentVerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class MaintenanceCategory(val label: String) {
    PLUMBING("Plumbing"),
    ELECTRICAL("Electrical"),
    ROOFING("Roofing & Leaks"),
    SECURITY("Locks & Security"),
    APPLIANCE("Appliances"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): MaintenanceCategory = entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class MaintenanceStatus(val label: String) {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): MaintenanceStatus = entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val phone: String = "",
    val city: String = "",
    val role: String = UserRole.TENANT.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedAccountStatus: AccountStatus get() = AccountStatus.fromRaw(accountStatus)
}

@Keep
@IgnoreExtraProperties
data class PropertyListing(
    @DocumentId val id: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = PropertyCategory.HOUSE.name,
    val bedrooms: Long = 1L,
    val bathrooms: Long = 1L,
    val address: String = "",
    val location: String = "",
    val monthlyRentSle: Long = 0L,
    val paymentFrequency: String = RentPeriod.MONTHLY.name,
    val imageKeys: List<String> = emptyList(),
    val availabilityStatus: String = AvailabilityStatus.AVAILABLE.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val rejectionReason: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedCategory: PropertyCategory get() = PropertyCategory.fromRaw(category)
    val parsedAvailability: AvailabilityStatus get() = AvailabilityStatus.fromRaw(availabilityStatus)
    val parsedApproval: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
    val parsedRentPeriod: RentPeriod get() = RentPeriod.fromRaw(paymentFrequency)
}

@Keep
@IgnoreExtraProperties
data class RentalRequestRecord(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val propertyLocation: String = "",
    val monthlyRentSle: Long = 0L,
    val paymentFrequency: String = RentPeriod.MONTHLY.name,
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val preferredMoveInDate: String = "",
    val notes: String? = null,
    val status: String = RentalRequestStatus.SUBMITTED.name,
    val adminDecisionNotes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedStatus: RentalRequestStatus get() = RentalRequestStatus.fromRaw(status)
    val parsedRentPeriod: RentPeriod get() = RentPeriod.fromRaw(paymentFrequency)
}

@Keep
@IgnoreExtraProperties
data class RentalAgreementRecord(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val propertyLocation: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val rentAmountSle: Long = 0L,
    val currency: String = "SLE",
    val paymentFrequency: String = "MONTHLY",
    val startDate: String = "",
    val endDate: String = "",
    val terms: String = "",
    val status: String = "ACTIVE",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedRentPeriod: RentPeriod get() = RentPeriod.fromRaw(paymentFrequency)
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val amountSle: Long = 0L,
    val currency: String = "SLE",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentPeriod: String = "",
    val paymentDate: String = "",
    val reference: String = "",
    val verificationStatus: String = PaymentVerificationStatus.PENDING_VERIFICATION.name,
    val commissionAmountSle: Long = 0L,
    val landlordNetAmountSle: Long = 0L,
    val adminNote: String? = null,
    val verifiedByUid: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val parsedVerificationStatus: PaymentVerificationStatus
        get() = PaymentVerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class CommissionRecord(
    @DocumentId val id: String = "",
    val paymentId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val tenantId: String = "",
    val verifiedRentSle: Long = 0L,
    val commissionRatePercent: Long = 10L,
    val commissionAmountSle: Long = 0L,
    val landlordNetAmountSle: Long = 0L,
    val recordedByUid: String = "",
    val note: String? = null,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaintenanceRecord(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val category: String = MaintenanceCategory.OTHER.name,
    val description: String = "",
    val imageKeys: List<String> = emptyList(),
    val status: String = MaintenanceStatus.SUBMITTED.name,
    val adminNotes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedCategory: MaintenanceCategory get() = MaintenanceCategory.fromRaw(category)
    val parsedStatus: MaintenanceStatus get() = MaintenanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ConversationThread(
    @DocumentId val id: String = "",
    val participantId: String = "",
    val participantName: String = "",
    val participantRole: String = UserRole.TENANT.name,
    val channelType: String = "TENANT_ADMIN",
    val lastMessage: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val participantId: String = "",
    val channelType: String = "TENANT_ADMIN",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "TENANT",
    val body: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PropertyReview(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val moderationStatus: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val referenceId: String? = null,
    val readFlag: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val supportPhone: String = ADMIN_SUPPORT_PHONE,
    val supportEmail: String = ADMIN_BOOTSTRAP_EMAIL,
    val commissionPercent: Long = 10L,
    val currency: String = "SLE",
    val announcement: String = "",
    val updatedAt: Timestamp? = null
)

data class CommissionBreakdown(
    val verifiedRentSle: Long,
    val commissionAmountSle: Long,
    val landlordNetAmountSle: Long,
    val ratePercent: Int = COMMISSION_RATE_PERCENT
)

object CommissionCalculator {
    /**
     * Exact integer half-up rounding matching firestore.rules `int((amountSle + 5) / 10)`.
     * Example: SLE 1,000 -> Commission SLE 100, Landlord Net SLE 900.
     */
    fun calculate(verifiedRentSle: Long): CommissionBreakdown {
        require(verifiedRentSle > 0L) { "Verified rent must be greater than zero." }
        val commission = (verifiedRentSle + 5L) / 10L
        val net = verifiedRentSle - commission
        return CommissionBreakdown(
            verifiedRentSle = verifiedRentSle,
            commissionAmountSle = commission,
            landlordNetAmountSle = net
        )
    }
}

fun formatSle(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    return "SLE ${formatter.format(amount)}"
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Just now"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
}

fun formatTimeShort(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Now"
    return SimpleDateFormat("HH:mm · dd MMM", Locale.US).format(date)
}
