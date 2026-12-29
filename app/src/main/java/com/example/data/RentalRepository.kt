package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RentalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String?): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    private fun Map<String, Any?>.clean(): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        for ((k, v) in this) {
            if (v != null) out[k] = v
        }
        return out
    }

    // ---- Admin Registry & User Profile ----

    suspend fun checkAdminAccess(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            false
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users", auth.currentUser?.uid)

    suspend fun createUserProfile(
        uid: String,
        email: String,
        fullName: String,
        phone: String,
        city: String,
        role: UserRole
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cannot create profile for another user." }
            val trimmedName = fullName.trim()
            val trimmedPhone = phone.trim()
            val trimmedCity = city.trim()
            require(trimmedName.length in 2..80) { "Full name must be between 2 and 80 characters." }
            require(trimmedPhone.length in 6..30) { "Enter a valid Sierra Leone phone number (e.g. +23273089794)." }
            require(email.length in 3..160) { "Email address is missing." }

            val payload = mapOf(
                "userId" to uid,
                "email" to email.trim(),
                "fullName" to trimmedName,
                "phone" to trimmedPhone,
                "city" to trimmedCity.takeIf { it.isNotEmpty() },
                "role" to role.name,
                "accountStatus" to AccountStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).clean()

            db.collection("users").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(uid: String, fullName: String, phone: String, city: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Cannot edit another user's profile." }
            val trimmedName = fullName.trim()
            val trimmedPhone = phone.trim()
            require(trimmedName.length in 2..80) { "Full name must be 2–80 characters." }
            require(trimmedPhone.length in 6..30) { "Phone number must be 6–30 characters." }

            val updates = mapOf(
                "fullName" to trimmedName,
                "phone" to trimmedPhone,
                "city" to city.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUserId: String, status: AccountStatus): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUserId),
                mapOf(
                    "accountStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("notifications").document()
            val label = if (status == AccountStatus.SUSPENDED) "Account Suspended" else "Account Reactivated"
            val body = if (status == AccountStatus.SUSPENDED) {
                "Your account has been suspended by Administration. Please contact +23273089794."
            } else {
                "Your account has been reactivated. You can resume using Me Yone Landlord."
            }
            batch.set(
                notifRef,
                mapOf(
                    "recipientId" to targetUserId,
                    "title" to label,
                    "body" to body,
                    "type" to "ACCOUNT",
                    "referenceId" to targetUserId,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Properties ----

    fun observeApprovedProperties(): Flow<List<PropertyListing>> =
        db.collection("properties")
            .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(PropertyListing::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "properties", auth.currentUser?.uid)

    fun observeLandlordProperties(landlordId: String): Flow<List<PropertyListing>> =
        db.collection("properties")
            .whereEqualTo("landlordId", landlordId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PropertyListing::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "properties", landlordId)

    fun observeAllProperties(): Flow<List<PropertyListing>> =
        db.collection("properties")
            .snapshots()
            .map { snap ->
                snap.toObjects(PropertyListing::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "properties", auth.currentUser?.uid)

    suspend fun createProperty(
        landlordId: String,
        landlordName: String,
        title: String,
        description: String,
        category: PropertyCategory,
        bedrooms: Long,
        bathrooms: Long,
        address: String,
        location: String,
        monthlyRentSle: Long,
        paymentFrequency: RentPeriod = RentPeriod.MONTHLY,
        imageKeys: List<String>
    ): Result<String> {
        var path = "properties"
        return try {
            val uid = requireUserId()
            check(uid == landlordId) { "Signed-in user mismatch." }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanAddr = address.trim()
            val cleanLoc = location.trim()
            require(cleanTitle.length in 3..100) { "Title must be 3–100 characters." }
            require(cleanDesc.length in 10..1500) { "Description must be at least 10 characters." }
            require(cleanAddr.length in 3..200) { "Address must be 3–200 characters." }
            require(cleanLoc.length in 2..100) { "Location must be 2–100 characters." }
            require(monthlyRentSle in 1L..100_000_000L) { "Rent amount must be a positive SLE amount." }
            require(bedrooms in 0L..30L && bathrooms in 0L..30L) { "Bedrooms and bathrooms must be 0–30." }

            val docRef = db.collection("properties").document()
            path = docRef.path
            val safeImages = imageKeys.filter { it.isNotBlank() && it.length <= 300 }.take(10)
            val payload = mapOf(
                "landlordId" to landlordId,
                "landlordName" to landlordName.trim().take(80).ifBlank { "Landlord" },
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.name,
                "bedrooms" to bedrooms,
                "bathrooms" to bathrooms,
                "address" to cleanAddr,
                "location" to cleanLoc,
                "monthlyRentSle" to monthlyRentSle,
                "paymentFrequency" to paymentFrequency.name,
                "imageKeys" to safeImages,
                "availabilityStatus" to AvailabilityStatus.AVAILABLE.name,
                "approvalStatus" to ApprovalStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotificationInternal(
                recipientId = "ADMIN",
                title = "New Property Pending Approval",
                body = "$cleanTitle in $cleanLoc (${formatSle(monthlyRentSle)} / ${paymentFrequency.shortLabel}) awaits review.",
                type = "PROPERTY",
                referenceId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePropertyDetails(
        propertyId: String,
        title: String,
        description: String,
        category: PropertyCategory,
        bedrooms: Long,
        bathrooms: Long,
        address: String,
        location: String,
        monthlyRentSle: Long,
        paymentFrequency: RentPeriod = RentPeriod.MONTHLY,
        imageKeys: List<String>,
        resubmitForApproval: Boolean
    ): Result<Unit> {
        val path = "properties/$propertyId"
        return try {
            requireUserId()
            require(title.trim().length in 3..100) { "Title must be 3–100 characters." }
            require(description.trim().length in 10..1500) { "Description must be at least 10 characters." }
            require(monthlyRentSle in 1L..100_000_000L) { "Rent amount must be positive." }

            val updates = mutableMapOf<String, Any>(
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category.name,
                "bedrooms" to bedrooms.coerceIn(0L, 30L),
                "bathrooms" to bathrooms.coerceIn(0L, 30L),
                "address" to address.trim().take(200),
                "location" to location.trim().take(100),
                "monthlyRentSle" to monthlyRentSle,
                "paymentFrequency" to paymentFrequency.name,
                "imageKeys" to imageKeys.filter { it.isNotBlank() && it.length <= 300 }.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resubmitForApproval) {
                updates["approvalStatus"] = ApprovalStatus.PENDING.name
            }
            db.collection("properties").document(propertyId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePropertyAvailability(
        propertyId: String,
        availability: AvailabilityStatus
    ): Result<Unit> {
        val path = "properties/$propertyId"
        return try {
            requireUserId()
            db.collection("properties").document(propertyId).update(
                mapOf(
                    "availabilityStatus" to availability.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateProperty(
        property: PropertyListing,
        approval: ApprovalStatus,
        rejectionReason: String?
    ): Result<Unit> {
        val path = "properties/${property.id}"
        return try {
            requireUserId()
            val updates = mapOf(
                "approvalStatus" to approval.name,
                "rejectionReason" to rejectionReason?.trim()?.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            ).clean()
            val batch = db.batch()
            batch.update(db.collection("properties").document(property.id), updates)
            val notifTitle = when (approval) {
                ApprovalStatus.APPROVED -> "Property Approved"
                ApprovalStatus.REJECTED -> "Property Rejected"
                ApprovalStatus.PENDING -> "Property Returned to Review"
            }
            val notifBody = when (approval) {
                ApprovalStatus.APPROVED -> "\"${property.title}\" is now live for tenants."
                ApprovalStatus.REJECTED -> "\"${property.title}\" was rejected. ${rejectionReason.orEmpty()}"
                ApprovalStatus.PENDING -> "\"${property.title}\" is under review."
            }
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "recipientId" to property.landlordId,
                    "title" to notifTitle,
                    "body" to notifBody.trim().take(480),
                    "type" to "PROPERTY",
                    "referenceId" to property.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Rental Requests & Agreements ----

    fun observeTenantRequests(tenantId: String): Flow<List<RentalRequestRecord>> =
        db.collection("rental_requests")
            .whereEqualTo("tenantId", tenantId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalRequestRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_requests", tenantId)

    fun observeLandlordRequests(landlordId: String): Flow<List<RentalRequestRecord>> =
        db.collection("rental_requests")
            .whereEqualTo("landlordId", landlordId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalRequestRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_requests", landlordId)

    fun observeAllRequests(): Flow<List<RentalRequestRecord>> =
        db.collection("rental_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalRequestRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_requests", auth.currentUser?.uid)

    suspend fun submitRentalRequest(
        property: PropertyListing,
        tenant: UserProfile,
        preferredMoveInDate: String,
        notes: String
    ): Result<String> {
        var path = "rental_requests"
        return try {
            val uid = requireUserId()
            check(uid == tenant.userId) { "Signed-in user mismatch." }
            require(preferredMoveInDate.trim().length in 4..40) { "Enter a valid preferred move-in date." }
            require(property.parsedApproval == ApprovalStatus.APPROVED && property.parsedAvailability == AvailabilityStatus.AVAILABLE) {
                "Only approved, available properties accept applications."
            }
            val docRef = db.collection("rental_requests").document()
            path = docRef.path
            val payload = mapOf(
                "propertyId" to property.id,
                "propertyTitle" to property.title,
                "propertyLocation" to property.location,
                "monthlyRentSle" to property.monthlyRentSle,
                "paymentFrequency" to property.parsedRentPeriod.name,
                "tenantId" to tenant.userId,
                "tenantName" to tenant.fullName,
                "landlordId" to property.landlordId,
                "landlordName" to property.landlordName,
                "preferredMoveInDate" to preferredMoveInDate.trim(),
                "notes" to notes.trim().take(600).takeIf { it.isNotEmpty() },
                "status" to RentalRequestStatus.SUBMITTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).clean()
            docRef.set(payload).await()
            sendNotificationInternal(
                recipientId = "ADMIN",
                title = "New Rental Application",
                body = "${tenant.fullName} applied for ${property.title}.",
                type = "APPLICATION",
                referenceId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRentalRequestStatus(
        request: RentalRequestRecord,
        status: RentalRequestStatus,
        adminNotes: String
    ): Result<Unit> {
        val path = "rental_requests/${request.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("rental_requests").document(request.id),
                mapOf(
                    "status" to status.name,
                    "adminDecisionNotes" to adminNotes.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Property is NOT marked rented before agreement is finalized!
            val notifBody = "Application for ${request.propertyTitle} is now ${status.label}."
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "recipientId" to request.tenantId,
                    "title" to "Application Update",
                    "body" to notifBody,
                    "type" to "APPLICATION",
                    "referenceId" to request.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "recipientId" to request.landlordId,
                    "title" to "Application Update",
                    "body" to notifBody,
                    "type" to "APPLICATION",
                    "referenceId" to request.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTenantAgreements(tenantId: String): Flow<List<RentalAgreementRecord>> =
        db.collection("rental_agreements")
            .whereEqualTo("tenantId", tenantId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalAgreementRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_agreements", tenantId)

    fun observeLandlordAgreements(landlordId: String): Flow<List<RentalAgreementRecord>> =
        db.collection("rental_agreements")
            .whereEqualTo("landlordId", landlordId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalAgreementRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_agreements", landlordId)

    fun observeAllAgreements(): Flow<List<RentalAgreementRecord>> =
        db.collection("rental_agreements")
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalAgreementRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "rental_agreements", auth.currentUser?.uid)

    suspend fun finalizeAgreement(
        request: RentalRequestRecord,
        rentAmountSle: Long,
        paymentFrequency: String,
        startDate: String,
        endDate: String,
        terms: String
    ): Result<String> {
        var path = "rental_agreements"
        return try {
            requireUserId()
            require(rentAmountSle > 0L) { "Rent amount must be positive." }
            require(startDate.trim().length in 4..40 && endDate.trim().length in 4..40) {
                "Start and end dates are required."
            }
            require(terms.trim().length in 5..2000) { "Agreement terms must be at least 5 characters." }

            val docRef = db.collection("rental_agreements").document()
            path = docRef.path
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "requestId" to request.id,
                    "propertyId" to request.propertyId,
                    "propertyTitle" to request.propertyTitle,
                    "propertyLocation" to request.propertyLocation,
                    "tenantId" to request.tenantId,
                    "tenantName" to request.tenantName,
                    "landlordId" to request.landlordId,
                    "landlordName" to request.landlordName,
                    "rentAmountSle" to rentAmountSle,
                    "currency" to "SLE",
                    "paymentFrequency" to paymentFrequency,
                    "startDate" to startDate.trim(),
                    "endDate" to endDate.trim(),
                    "terms" to terms.trim(),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Approve application AND mark property RENTED atomically ONLY when agreement is finalized
            batch.update(
                db.collection("rental_requests").document(request.id),
                mapOf(
                    "status" to RentalRequestStatus.APPROVED.name,
                    "adminDecisionNotes" to "Rental agreement finalized.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("properties").document(request.propertyId),
                mapOf(
                    "availabilityStatus" to AvailabilityStatus.RENTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Offline Payments & 10% Commission Ledger ----

    fun observeLandlordPayments(landlordId: String): Flow<List<PaymentRecord>> =
        db.collection("payment_records")
            .whereEqualTo("landlordId", landlordId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "payment_records", landlordId)

    fun observeTenantPayments(tenantId: String): Flow<List<PaymentRecord>> =
        db.collection("payment_records")
            .whereEqualTo("tenantId", tenantId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "payment_records", tenantId)

    fun observeAllPayments(): Flow<List<PaymentRecord>> =
        db.collection("payment_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "payment_records", auth.currentUser?.uid)

    fun observeLandlordCommissions(landlordId: String): Flow<List<CommissionRecord>> =
        db.collection("commission_records")
            .whereEqualTo("landlordId", landlordId)
            .snapshots()
            .map { snap ->
                snap.toObjects(CommissionRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "commission_records", landlordId)

    fun observeAllCommissions(): Flow<List<CommissionRecord>> =
        db.collection("commission_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommissionRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "commission_records", auth.currentUser?.uid)

    suspend fun recordOfflinePayment(
        agreement: RentalAgreementRecord,
        amountSle: Long,
        method: PaymentMethod,
        paymentPeriod: String,
        paymentDate: String,
        reference: String
    ): Result<String> {
        var path = "payment_records"
        return try {
            val uid = requireUserId()
            check(uid == agreement.landlordId) { "Only the property landlord can log received rent." }
            require(amountSle in 1L..100_000_000L) { "Amount must be a positive SLE figure." }
            require(paymentPeriod.trim().length in 3..60) { "Payment period is required (e.g. Jan 2027)." }
            require(paymentDate.trim().length in 4..40) { "Payment date is required." }
            require(reference.trim().length in 2..120) { "Receipt or reference details are required." }

            val docRef = db.collection("payment_records").document()
            path = docRef.path
            val payload = mapOf(
                "propertyId" to agreement.propertyId,
                "propertyTitle" to agreement.propertyTitle,
                "tenantId" to agreement.tenantId,
                "tenantName" to agreement.tenantName,
                "landlordId" to agreement.landlordId,
                "landlordName" to agreement.landlordName,
                "amountSle" to amountSle,
                "currency" to "SLE",
                "paymentMethod" to method.name,
                "paymentPeriod" to paymentPeriod.trim(),
                "paymentDate" to paymentDate.trim(),
                "reference" to reference.trim(),
                "verificationStatus" to PaymentVerificationStatus.PENDING_VERIFICATION.name,
                "commissionAmountSle" to 0L,
                "landlordNetAmountSle" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotificationInternal(
                recipientId = "ADMIN",
                title = "Offline Payment Pending Verification",
                body = "${agreement.landlordName} recorded ${formatSle(amountSle)} for ${agreement.propertyTitle}.",
                type = "PAYMENT",
                referenceId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyOfflinePayment(
        payment: PaymentRecord,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "payment_records/${payment.id}"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val payRef = db.collection("payment_records").document(payment.id)
            if (approve) {
                val breakdown = CommissionCalculator.calculate(payment.amountSle)
                batch.update(
                    payRef,
                    mapOf(
                        "verificationStatus" to PaymentVerificationStatus.VERIFIED.name,
                        "commissionAmountSle" to breakdown.commissionAmountSle,
                        "landlordNetAmountSle" to breakdown.landlordNetAmountSle,
                        "adminNote" to adminNote.trim().take(500).ifBlank { "Verified by Administration." },
                        "verifiedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val commRef = db.collection("commission_records").document(payment.id)
                batch.set(
                    commRef,
                    mapOf(
                        "paymentId" to payment.id,
                        "propertyId" to payment.propertyId,
                        "propertyTitle" to payment.propertyTitle,
                        "landlordId" to payment.landlordId,
                        "landlordName" to payment.landlordName,
                        "tenantId" to payment.tenantId,
                        "verifiedRentSle" to breakdown.verifiedRentSle,
                        "commissionRatePercent" to 10L,
                        "commissionAmountSle" to breakdown.commissionAmountSle,
                        "landlordNetAmountSle" to breakdown.landlordNetAmountSle,
                        "recordedByUid" to adminUid,
                        "note" to adminNote.trim().take(400).ifBlank { "10% commission recorded on verified payment." },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientId" to payment.landlordId,
                        "title" to "Payment Verified",
                        "body" to "${formatSle(breakdown.verifiedRentSle)} verified. 10% commission: ${formatSle(breakdown.commissionAmountSle)}. Net: ${formatSle(breakdown.landlordNetAmountSle)}.",
                        "type" to "PAYMENT",
                        "referenceId" to payment.id,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientId" to payment.tenantId,
                        "title" to "Rent Payment Verified",
                        "body" to "Your ${payment.paymentPeriod} offline payment of ${formatSle(payment.amountSle)} was verified.",
                        "type" to "PAYMENT",
                        "referenceId" to payment.id,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    payRef,
                    mapOf(
                        "verificationStatus" to PaymentVerificationStatus.REJECTED.name,
                        "commissionAmountSle" to 0L,
                        "landlordNetAmountSle" to 0L,
                        "adminNote" to adminNote.trim().take(500).ifBlank { "Payment rejected. Contact Administration." },
                        "verifiedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientId" to payment.landlordId,
                        "title" to "Payment Rejected",
                        "body" to "${formatSle(payment.amountSle)} for ${payment.propertyTitle} was rejected. ${adminNote.trim()}",
                        "type" to "PAYMENT",
                        "referenceId" to payment.id,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Maintenance Requests (Tenant -> Administration only) ----

    fun observeTenantMaintenance(tenantId: String): Flow<List<MaintenanceRecord>> =
        db.collection("maintenance_requests")
            .whereEqualTo("tenantId", tenantId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MaintenanceRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "maintenance_requests", tenantId)

    fun observeAllMaintenance(): Flow<List<MaintenanceRecord>> =
        db.collection("maintenance_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(MaintenanceRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "maintenance_requests", auth.currentUser?.uid)

    suspend fun submitMaintenanceRequest(
        agreement: RentalAgreementRecord,
        category: MaintenanceCategory,
        description: String,
        imageKeys: List<String>
    ): Result<String> {
        var path = "maintenance_requests"
        return try {
            val uid = requireUserId()
            check(uid == agreement.tenantId) { "Signed-in user mismatch." }
            require(description.trim().length in 5..1200) { "Describe the issue (5–1200 characters)." }

            val docRef = db.collection("maintenance_requests").document()
            path = docRef.path
            val payload = mapOf(
                "propertyId" to agreement.propertyId,
                "propertyTitle" to agreement.propertyTitle,
                "tenantId" to agreement.tenantId,
                "tenantName" to agreement.tenantName,
                "landlordId" to agreement.landlordId,
                "category" to category.name,
                "description" to description.trim(),
                "imageKeys" to imageKeys.filter { it.isNotBlank() && it.length <= 300 }.take(5),
                "status" to MaintenanceStatus.SUBMITTED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotificationInternal(
                recipientId = "ADMIN",
                title = "New Maintenance Request",
                body = "${category.label} issue reported at ${agreement.propertyTitle}.",
                type = "MAINTENANCE",
                referenceId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMaintenanceStatus(
        record: MaintenanceRecord,
        status: MaintenanceStatus,
        adminNotes: String
    ): Result<Unit> {
        val path = "maintenance_requests/${record.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("maintenance_requests").document(record.id),
                mapOf(
                    "status" to status.name,
                    "adminNotes" to adminNotes.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "recipientId" to record.tenantId,
                    "title" to "Maintenance Update",
                    "body" to "${record.category} request at ${record.propertyTitle} is now ${status.label}.",
                    "type" to "MAINTENANCE",
                    "referenceId" to record.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Strict Mediated Messaging (NO Tenant <-> Landlord!) ----

    fun conversationIdFor(uid: String, role: UserRole): String = when (role) {
        UserRole.TENANT -> "tenant_$uid"
        UserRole.LANDLORD -> "landlord_$uid"
        UserRole.ADMIN -> error("Conversations are anchored to a tenant or landlord participant.")
    }

    fun observeOwnConversationMessages(uid: String, role: UserRole): Flow<List<ChatMessage>> {
        val convId = conversationIdFor(uid, role)
        return db.collection("conversations").document(convId).collection("messages")
            .whereEqualTo("participantId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations/$convId/messages", uid)
    }

    fun observeAllConversations(): Flow<List<ConversationThread>> =
        db.collection("conversations")
            .snapshots()
            .map { snap ->
                snap.toObjects(ConversationThread::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations", auth.currentUser?.uid)

    fun observeAdminConversationMessages(conversationId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations/$conversationId/messages", auth.currentUser?.uid)

    suspend fun sendMessageToAdmin(user: UserProfile, text: String): Result<Unit> {
        val role = user.parsedRole
        require(role == UserRole.TENANT || role == UserRole.LANDLORD) { "Only tenants and landlords use this channel." }
        val convId = conversationIdFor(user.userId, role)
        val channelType = if (role == UserRole.TENANT) "TENANT_ADMIN" else "LANDLORD_ADMIN"
        val cleanText = text.trim()
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "Signed-in user mismatch." }
            require(cleanText.length in 1..1500) { "Message cannot be empty." }

            val convRef = db.collection("conversations").document(convId)
            val exists = convRef.get().await().exists()
            if (!exists) {
                convRef.set(
                    mapOf(
                        "participantId" to user.userId,
                        "participantName" to user.fullName,
                        "participantRole" to role.name,
                        "channelType" to channelType,
                        "lastMessage" to cleanText.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                convRef.update(
                    mapOf(
                        "lastMessage" to cleanText.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val msgRef = convRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "participantId" to user.userId,
                    "channelType" to channelType,
                    "senderId" to uid,
                    "senderName" to user.fullName,
                    "senderRole" to role.name,
                    "body" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotificationInternal(
                recipientId = "ADMIN",
                title = "New ${role.label} Message",
                body = "${user.fullName}: ${cleanText.take(120)}",
                type = "MESSAGE",
                referenceId = convId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun sendAdminReply(
        conversation: ConversationThread,
        adminName: String,
        text: String
    ): Result<Unit> {
        val convId = conversation.id
        val cleanText = text.trim()
        return try {
            val adminUid = requireUserId()
            require(cleanText.length in 1..1500) { "Reply cannot be empty." }

            val convRef = db.collection("conversations").document(convId)
            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                convRef.collection("messages").document(),
                mapOf(
                    "participantId" to conversation.participantId,
                    "channelType" to conversation.channelType,
                    "senderId" to adminUid,
                    "senderName" to adminName.ifBlank { "Administration" },
                    "senderRole" to "ADMIN",
                    "body" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "recipientId" to conversation.participantId,
                    "title" to "Message from Administration",
                    "body" to cleanText.take(180),
                    "type" to "MESSAGE",
                    "referenceId" to convId,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    // ---- Property Reviews ----

    fun observeApprovedReviews(): Flow<List<PropertyReview>> =
        db.collection("property_reviews")
            .whereEqualTo("moderationStatus", "APPROVED")
            .snapshots()
            .map { snap ->
                snap.toObjects(PropertyReview::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "property_reviews", auth.currentUser?.uid)

    fun observeAllReviews(): Flow<List<PropertyReview>> =
        db.collection("property_reviews")
            .snapshots()
            .map { snap ->
                snap.toObjects(PropertyReview::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "property_reviews", auth.currentUser?.uid)

    suspend fun submitReview(
        property: PropertyListing,
        author: UserProfile,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var path = "property_reviews"
        return try {
            val uid = requireUserId()
            check(uid == author.userId) { "Signed-in user mismatch." }
            require(comment.trim().length in 5..600) { "Review comment must be 5–600 characters." }
            val ref = db.collection("property_reviews").document()
            path = ref.path
            ref.set(
                mapOf(
                    "propertyId" to property.id,
                    "propertyTitle" to property.title,
                    "authorId" to uid,
                    "authorName" to author.fullName,
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim(),
                    "moderationStatus" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateReview(reviewId: String, status: String): Result<Unit> {
        val path = "property_reviews/$reviewId"
        return try {
            requireUserId()
            db.collection("property_reviews").document(reviewId).update(
                mapOf(
                    "moderationStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Notifications & App Config ----

    fun observeNotifications(recipientId: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", recipientId)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", auth.currentUser?.uid)

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("readFlag" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }

    suspend fun broadcastAnnouncement(title: String, body: String, userIds: List<String>): Result<Unit> =
        try {
            requireUserId()
            require(title.trim().length in 2..120 && body.trim().length in 2..500) {
                "Announcement title and body are required."
            }
            val batch = db.batch()
            batch.set(
                db.collection("app_config").document("platform"),
                mapOf(
                    "supportPhone" to ADMIN_SUPPORT_PHONE,
                    "supportEmail" to ADMIN_BOOTSTRAP_EMAIL,
                    "commissionPercent" to 10L,
                    "currency" to "SLE",
                    "announcement" to "${title.trim()}: ${body.trim()}".take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            userIds.take(400).forEach { uid ->
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientId" to uid,
                        "title" to title.trim(),
                        "body" to body.trim(),
                        "type" to "ANNOUNCEMENT",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/platform")
            Result.failure(e)
        }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("platform")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AppConfig::class.java, ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
                else AppConfig()
            }
            .logFirestoreErrors(OperationType.GET, "app_config/platform", auth.currentUser?.uid)

    private suspend fun sendNotificationInternal(
        recipientId: String,
        title: String,
        body: String,
        type: String,
        referenceId: String? = null
    ) {
        try {
            val payload = mapOf(
                "recipientId" to recipientId,
                "title" to title.take(120),
                "body" to body.take(500),
                "type" to type,
                "referenceId" to referenceId,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).clean()
            db.collection("notifications").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }
}
