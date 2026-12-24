package com.example.data

import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

class FirstFixRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun nowTimeString(): String =
        SimpleDateFormat("hh:mm a", Locale.US).format(Date())

    suspend fun isUserAdmin(uid: String): Boolean {
        val email = auth.currentUser?.email
        val emailVerified = auth.currentUser?.isEmailVerified == true
        if (email.equals("sakibnwd786@gmail.com", ignoreCase = true) && emailVerified) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isUserTechnician(uid: String): Boolean {
        return try {
            val doc = db.collection("technicians").document(uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureBootstrapAdminDocument() {
        val user = auth.currentUser ?: return
        if (user.email.equals("sakibnwd786@gmail.com", ignoreCase = true) && user.isEmailVerified) {
            try {
                val adminRef = db.collection("admins").document(user.uid)
                val snap = adminRef.get().await()
                if (!snap.exists()) {
                    adminRef.set(
                        mapOf(
                            "uid" to user.uid,
                            "email" to (user.email ?: "sakibnwd786@gmail.com"),
                            "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "First Fix Admin"),
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "admins/${user.uid}")
            }
        }
    }

    suspend fun ensureDefaultServicesSeeded() {
        try {
            val existing = db.collection("services").limit(1).get().await()
            if (existing.isEmpty) {
                val batch = db.batch()
                ServiceCatalogDefaults.defaultServices.forEach { svc ->
                    val ref = db.collection("services").document(svc.id)
                    batch.set(
                        ref,
                        mapOf(
                            "categoryKey" to svc.categoryKey,
                            "nameEn" to svc.nameEn,
                            "nameHi" to svc.nameHi,
                            "descriptionEn" to svc.descriptionEn,
                            "descriptionHi" to svc.descriptionHi,
                            "basePrice" to svc.basePrice,
                            "inspectionCharge" to svc.inspectionCharge,
                            "estimatedMinutes" to svc.estimatedMinutes,
                            "available" to svc.available,
                            "demoRecord" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "services")
        }
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        isAdminUser: Boolean,
    ) {
        val docRef = db.collection("users").document(uid)
        try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { "Customer" }.take(120),
                        "email" to email.take(160),
                        "mobile" to "",
                        "address" to "Nawada, Bihar",
                        "landmark" to "",
                        "preferredLanguage" to "en",
                        "role" to if (isAdminUser) "admin" else "customer",
                        "demoRecord" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
        }
    }

    // --- Real-Time Snapshot Streams ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> rethrowOrLog(e, OperationType.GET, path, uid) }
        )
    }

    fun observeServices(): Flow<List<ServiceItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("services").snapshots()
                .map { snap ->
                    val list = snap.toObjects(ServiceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) ServiceCatalogDefaults.defaultServices else list
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "services", uid) }
        )
    }

    fun observeCustomerBookings(uid: String): Flow<List<Booking>> = flow {
        requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "bookings", uid) }
        )
    }

    fun observeTechnicianBookings(uid: String): Flow<List<Booking>> = flow {
        requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("technicianUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "bookings", uid) }
        )
    }

    fun observeAllBookings(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings").snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "bookings", uid) }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "users", uid) }
        )
    }

    fun observeTechnicians(isAdmin: Boolean, uid: String): Flow<List<TechnicianProfile>> = flow {
        requireUserId()
        val query = if (isAdmin) {
            db.collection("technicians")
        } else {
            db.collection("technicians").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(TechnicianProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "technicians", uid) }
        )
    }

    fun observeCustomerInvoices(uid: String): Flow<List<Invoice>> = flow {
        requireUserId()
        emitAll(
            db.collection("invoices")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Invoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "invoices", uid) }
        )
    }

    fun observeAllInvoices(): Flow<List<Invoice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("invoices").snapshots()
                .map { snap ->
                    snap.toObjects(Invoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "invoices", uid) }
        )
    }

    fun observeCustomerPayments(uid: String): Flow<List<PaymentRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("payments")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "payments", uid) }
        )
    }

    fun observeAllPayments(): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payments").snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "payments", uid) }
        )
    }

    fun observeExpenses(): Flow<List<Expense>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("expenses").snapshots()
                .map { snap ->
                    snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "expenses", uid) }
        )
    }

    fun observeAttendance(isAdmin: Boolean, uid: String): Flow<List<AttendanceRecord>> = flow {
        requireUserId()
        val query = if (isAdmin) {
            db.collection("attendance")
        } else {
            db.collection("attendance").whereEqualTo("technicianUserId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "attendance", uid) }
        )
    }

    fun observeComplaints(isAdmin: Boolean, uid: String): Flow<List<Complaint>> = flow {
        requireUserId()
        val query = if (isAdmin) {
            db.collection("complaints")
        } else {
            db.collection("complaints").whereEqualTo("customerId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "complaints", uid) }
        )
    }

    fun observeReviews(): Flow<List<Review>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reviews").snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "reviews", uid) }
        )
    }

    fun observeNotifications(isAdmin: Boolean, uid: String): Flow<List<NotificationItem>> = flow {
        requireUserId()
        val query = if (isAdmin) {
            db.collection("notifications")
        } else {
            db.collection("notifications").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> rethrowOrLog(e, OperationType.LIST, "notifications", uid) }
        )
    }

    private fun rethrowOrLog(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Profile Mutations ---

    suspend fun updateUserProfile(
        displayName: String,
        mobile: String,
        address: String,
        landmark: String,
        preferredLanguage: String,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        require(displayName.trim().isNotEmpty()) { "Name is required" }
        require(mobile.trim().length in 6..20) { "Valid mobile number is required" }
        val docRef = db.collection("users").document(uid)
        docRef.update(
            mapOf(
                "displayName" to displayName.trim().take(120),
                "mobile" to mobile.trim().take(20),
                "address" to address.trim().ifBlank { "Nawada, Bihar" }.take(300),
                "landmark" to landmark.trim().take(200),
                "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- Customer Booking & Feedback Mutations ---

    suspend fun createBooking(
        customerName: String,
        customerMobile: String,
        address: String,
        landmark: String,
        service: ServiceItem,
        preferredDate: String,
        preferredTime: String,
        problemDescription: String,
        photoNotes: List<String>,
    ): Result<Booking> = runCatchingMutation(OperationType.CREATE, "bookings") {
        val uid = requireUserId()
        require(customerName.trim().isNotEmpty()) { "Customer name is required" }
        require(customerMobile.trim().length >= 6) { "Valid mobile number is required" }
        require(address.trim().length >= 3) { "Complete address is required" }
        require(problemDescription.trim().isNotEmpty()) { "Please describe the problem" }

        val docRef = db.collection("bookings").document()
        val bookingNo = "FF-${SimpleDateFormat("yyMMdd", Locale.US).format(Date())}-${docRef.id.take(4).uppercase()}"
        val cleanPhotos = photoNotes.take(10).map { it.take(300) }

        val payload = mapOf(
            "bookingNumber" to bookingNo,
            "customerId" to uid,
            "customerName" to customerName.trim().take(120),
            "customerMobile" to customerMobile.trim().take(20),
            "address" to address.trim().take(300),
            "landmark" to landmark.trim().take(200),
            "serviceId" to service.id.ifBlank { service.categoryKey }.take(80),
            "serviceNameEn" to service.nameEn.take(120),
            "serviceNameHi" to service.nameHi.take(160),
            "preferredDate" to preferredDate.trim().take(40),
            "preferredTime" to preferredTime.trim().take(40),
            "problemDescription" to problemDescription.trim().take(1000),
            "photoNotes" to cleanPhotos,
            "status" to "Pending",
            "technicianUserId" to "",
            "technicianId" to "",
            "technicianName" to "",
            "technicianMobile" to "",
            "checklistItems" to emptyList<String>(),
            "beforeAfterNotes" to "",
            "materialsUsed" to "",
            "materialCharges" to 0L,
            "labourCharges" to 0L,
            "otherCharges" to 0L,
            "technicianRemarks" to "",
            "customerSignatureName" to "",
            "estimatedTotal" to service.basePrice,
            "adminVerified" to false,
            "demoRecord" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()

        createNotificationInternal(
            userId = uid,
            titleEn = "Booking Submitted ($bookingNo)",
            titleHi = "बुकिंग प्राप्त हुई ($bookingNo)",
            messageEn = "Your request for ${service.nameEn} is awaiting admin approval.",
            messageHi = "${service.nameHi} के लिए आपकी बुकिंग एडमिन स्वीकृति की प्रतीक्षा में है।",
            type = "booking",
            bookingId = docRef.id,
        )

        Booking(
            id = docRef.id,
            bookingNumber = bookingNo,
            customerId = uid,
            customerName = customerName.trim(),
            customerMobile = customerMobile.trim(),
            address = address.trim(),
            landmark = landmark.trim(),
            serviceId = service.id,
            serviceNameEn = service.nameEn,
            serviceNameHi = service.nameHi,
            preferredDate = preferredDate,
            preferredTime = preferredTime,
            problemDescription = problemDescription.trim(),
            photoNotes = cleanPhotos,
            status = "Pending",
            estimatedTotal = service.basePrice,
        )
    }

    suspend fun cancelPendingBooking(bookingId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "bookings/$bookingId") {
            requireUserId()
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "status" to "Cancelled",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun submitComplaint(
        customerName: String,
        bookingId: String,
        subject: String,
        description: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "complaints") {
        val uid = requireUserId()
        require(subject.trim().isNotEmpty()) { "Subject is required" }
        require(description.trim().isNotEmpty()) { "Description is required" }
        db.collection("complaints").document().set(
            mapOf(
                "customerId" to uid,
                "customerName" to customerName.ifBlank { "Customer" }.take(120),
                "bookingId" to bookingId.take(128),
                "subject" to subject.trim().take(140),
                "description" to description.trim().take(1000),
                "status" to "Open",
                "adminResponse" to "",
                "demoRecord" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun submitReview(
        customerName: String,
        booking: Booking,
        rating: Long,
        comment: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "reviews") {
        val uid = requireUserId()
        require(rating in 1L..5L) { "Rating must be 1 to 5" }
        db.collection("reviews").document().set(
            mapOf(
                "customerId" to uid,
                "customerName" to customerName.ifBlank { booking.customerName }.take(120),
                "bookingId" to booking.id.take(128),
                "serviceName" to booking.serviceNameEn.take(160),
                "technicianName" to booking.technicianName.take(120),
                "rating" to rating,
                "comment" to comment.trim().take(600),
                "demoRecord" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- Technician Job & Attendance Mutations ---

    suspend fun updateTechnicianJob(
        bookingId: String,
        status: String,
        checklistItems: List<String>,
        beforeAfterNotes: String,
        materialsUsed: String,
        materialCharges: Long,
        labourCharges: Long,
        otherCharges: Long,
        technicianRemarks: String,
        customerSignatureName: String,
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "bookings/$bookingId") {
        requireUserId()
        val total = (labourCharges + materialCharges + otherCharges).coerceAtLeast(0L)
        db.collection("bookings").document(bookingId).update(
            mapOf(
                "status" to status,
                "checklistItems" to checklistItems.take(30).map { it.take(200) },
                "beforeAfterNotes" to beforeAfterNotes.trim().take(1000),
                "materialsUsed" to materialsUsed.trim().take(600),
                "materialCharges" to materialCharges.coerceAtLeast(0L),
                "labourCharges" to labourCharges.coerceAtLeast(0L),
                "otherCharges" to otherCharges.coerceAtLeast(0L),
                "technicianRemarks" to technicianRemarks.trim().take(600),
                "customerSignatureName" to customerSignatureName.trim().take(120),
                "estimatedTotal" to total,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun recordAttendance(
        technicianUserId: String,
        technicianName: String,
        status: String,
        notes: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "attendance") {
        requireUserId()
        db.collection("attendance").document().set(
            mapOf(
                "technicianUserId" to technicianUserId.take(128),
                "technicianName" to technicianName.trim().take(120),
                "date" to todayDateString(),
                "status" to status,
                "checkInTime" to nowTimeString(),
                "notes" to notes.trim().take(300),
                "demoRecord" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- Admin Operations ---

    suspend fun adminApproveOrRejectBooking(booking: Booking, approve: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUserId()
            val newStatus = if (approve) "Approved" else "Rejected"
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            createNotificationInternal(
                userId = booking.customerId,
                titleEn = "Booking $newStatus (${booking.bookingNumber})",
                titleHi = "बुकिंग $newStatus (${booking.bookingNumber})",
                messageEn = if (approve) "Your booking has been approved by Admin." else "Your booking was declined by Admin.",
                messageHi = if (approve) "आपकी बुकिंग एडमिन द्वारा स्वीकृत हो गई है।" else "आपकी बुकिंग एडमिन द्वारा अस्वीकार की गई।",
                type = "booking",
                bookingId = booking.id,
            )
        }

    suspend fun adminAssignTechnician(booking: Booking, tech: TechnicianProfile): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUserId()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to "Assigned",
                    "technicianUserId" to tech.userId,
                    "technicianId" to tech.id,
                    "technicianName" to tech.name,
                    "technicianMobile" to tech.mobile,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            createNotificationInternal(
                userId = booking.customerId,
                titleEn = "Technician Assigned (${booking.bookingNumber})",
                titleHi = "तकनीशियन नियुक्त (${booking.bookingNumber})",
                messageEn = "${tech.name} (${tech.mobile}) is assigned to your service.",
                messageHi = "${tech.name} (${tech.mobile}) आपकी सेवा के लिए नियुक्त किए गए हैं।",
                type = "assignment",
                bookingId = booking.id,
            )
        }

    suspend fun adminVerifyCompletionAndGenerateInvoice(booking: Booking): Result<Invoice> =
        runCatchingMutation(OperationType.WRITE, "invoices") {
            requireUserId()
            val labour = booking.labourCharges.takeIf { it > 0 } ?: booking.estimatedTotal.coerceAtLeast(149L)
            val material = booking.materialCharges
            val other = booking.otherCharges
            val total = labour + material + other

            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to "Verified",
                    "adminVerified" to true,
                    "labourCharges" to labour,
                    "estimatedTotal" to total,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val invRef = db.collection("invoices").document()
            val invNo = "INV-FF-${SimpleDateFormat("yyMMdd", Locale.US).format(Date())}-${invRef.id.take(4).uppercase()}"
            val today = todayDateString()
            invRef.set(
                mapOf(
                    "invoiceNumber" to invNo,
                    "bookingId" to booking.id,
                    "customerId" to booking.customerId,
                    "customerName" to booking.customerName,
                    "customerMobile" to booking.customerMobile,
                    "customerAddress" to "${booking.address} (${booking.landmark})",
                    "serviceName" to booking.serviceNameEn,
                    "technicianUserId" to booking.technicianUserId,
                    "technicianName" to booking.technicianName.ifBlank { "First Fix Technician" },
                    "labourCharges" to labour,
                    "materialCharges" to material,
                    "otherCharges" to other,
                    "totalAmount" to total,
                    "amountReceived" to 0L,
                    "pendingAmount" to total,
                    "paymentMethod" to "Pending",
                    "paymentStatus" to "Unpaid",
                    "invoiceDate" to today,
                    "demoRecord" to booking.demoRecord,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            createNotificationInternal(
                userId = booking.customerId,
                titleEn = "Invoice Ready ($invNo)",
                titleHi = "चालान तैयार ($invNo)",
                messageEn = "Invoice for ₹$total is generated. Payment status: Unpaid until verified.",
                messageHi = "₹$total का चालान तैयार है। सत्यापन के बाद भुगतान दर्ज होगा।",
                type = "invoice",
                bookingId = booking.id,
            )

            Invoice(
                id = invRef.id,
                invoiceNumber = invNo,
                bookingId = booking.id,
                customerId = booking.customerId,
                customerName = booking.customerName,
                customerMobile = booking.customerMobile,
                customerAddress = "${booking.address} (${booking.landmark})",
                serviceName = booking.serviceNameEn,
                technicianUserId = booking.technicianUserId,
                technicianName = booking.technicianName,
                labourCharges = labour,
                materialCharges = material,
                otherCharges = other,
                totalAmount = total,
                amountReceived = 0L,
                pendingAmount = total,
                paymentMethod = "Pending",
                paymentStatus = "Unpaid",
                invoiceDate = today,
                demoRecord = booking.demoRecord,
            )
        }

    suspend fun adminRecordVerifiedPayment(
        invoice: Invoice,
        amount: Long,
        paymentMethod: String,
        referenceNumber: String,
        notes: String,
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "payments") {
        requireUserId()
        require(amount >= 1L) { "Payment amount must be greater than ₹0" }
        require(paymentMethod in listOf("Cash", "UPI", "Bank Transfer")) { "Invalid payment method" }

        val payRef = db.collection("payments").document()
        val today = todayDateString()
        payRef.set(
            mapOf(
                "invoiceId" to invoice.id,
                "bookingId" to invoice.bookingId,
                "customerId" to invoice.customerId,
                "customerName" to invoice.customerName,
                "amount" to amount,
                "paymentMethod" to paymentMethod,
                "referenceNumber" to referenceNumber.trim().take(100),
                "verifiedByAdmin" to true,
                "paymentDate" to today,
                "notes" to notes.trim().take(300),
                "demoRecord" to invoice.demoRecord,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        val newReceived = (invoice.amountReceived + amount).coerceAtMost(invoice.totalAmount)
        val newPending = (invoice.totalAmount - newReceived).coerceAtLeast(0L)
        val newStatus = when {
            newPending == 0L -> "Paid"
            newReceived > 0L -> "Partial"
            else -> "Unpaid"
        }

        db.collection("invoices").document(invoice.id).update(
            mapOf(
                "amountReceived" to newReceived,
                "pendingAmount" to newPending,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun adminUpdateService(service: ServiceItem): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "services/${service.id}") {
            requireUserId()
            val docId = service.id.ifBlank { service.categoryKey }
            val ref = db.collection("services").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "nameEn" to service.nameEn.trim().take(120),
                        "nameHi" to service.nameHi.trim().take(160),
                        "descriptionEn" to service.descriptionEn.trim().take(600),
                        "descriptionHi" to service.descriptionHi.trim().take(800),
                        "basePrice" to service.basePrice.coerceAtLeast(0L),
                        "inspectionCharge" to service.inspectionCharge.coerceAtLeast(0L),
                        "estimatedMinutes" to service.estimatedMinutes.coerceIn(5L, 1440L),
                        "available" to service.available,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "categoryKey" to service.categoryKey,
                        "nameEn" to service.nameEn.trim().take(120),
                        "nameHi" to service.nameHi.trim().take(160),
                        "descriptionEn" to service.descriptionEn.trim().take(600),
                        "descriptionHi" to service.descriptionHi.trim().take(800),
                        "basePrice" to service.basePrice.coerceAtLeast(0L),
                        "inspectionCharge" to service.inspectionCharge.coerceAtLeast(0L),
                        "estimatedMinutes" to service.estimatedMinutes.coerceIn(5L, 1440L),
                        "available" to service.available,
                        "demoRecord" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }

    suspend fun adminAddTechnician(
        userId: String,
        name: String,
        mobile: String,
        specialty: String,
        area: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "technicians") {
        requireUserId()
        require(name.trim().isNotEmpty()) { "Technician name is required" }
        require(mobile.trim().length >= 6) { "Technician mobile is required" }
        val docId = userId.trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) } ?: db.collection("technicians").document().id
        db.collection("technicians").document(docId).set(
            mapOf(
                "userId" to docId,
                "name" to name.trim().take(120),
                "mobile" to mobile.trim().take(20),
                "specialty" to specialty.trim().ifBlank { "All Home Appliances" }.take(120),
                "area" to area.trim().ifBlank { "Nawada Town" }.take(120),
                "available" to true,
                "activeJobsCount" to 0L,
                "ratingAvg" to 4.8,
                "demoRecord" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        try {
            val userRef = db.collection("users").document(docId)
            val userSnap = userRef.get().await()
            if (userSnap.exists() && userSnap.getString("role") == "customer") {
                userRef.update(
                    mapOf(
                        "role" to "technician",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun adminAddExpense(
        title: String,
        category: String,
        amount: Long,
        notes: String,
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "expenses") {
        requireUserId()
        require(title.trim().isNotEmpty()) { "Expense title is required" }
        db.collection("expenses").document().set(
            mapOf(
                "title" to title.trim().take(120),
                "category" to category.trim().take(60),
                "amount" to amount.coerceAtLeast(0L),
                "expenseDate" to todayDateString(),
                "notes" to notes.trim().take(400),
                "demoRecord" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun adminResolveComplaint(complaintId: String, status: String, response: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "complaints/$complaintId") {
            requireUserId()
            db.collection("complaints").document(complaintId).update(
                mapOf(
                    "status" to status,
                    "adminResponse" to response.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- Clearly Labelled Demo Data Seeder for Testing ---

    suspend fun adminSeedDemoData(): Result<Unit> = runCatchingMutation(OperationType.WRITE, "demo_seed") {
        val uid = requireUserId()
        val batch = db.batch()

        DemoSandboxData.demoTechnicians.forEach { tech ->
            batch.set(
                db.collection("technicians").document(tech.id),
                mapOf(
                    "userId" to uid, // Assigned to current admin/tester UID so technician portal shows demo jobs immediately
                    "name" to tech.name,
                    "mobile" to tech.mobile,
                    "specialty" to tech.specialty,
                    "area" to tech.area,
                    "available" to tech.available,
                    "activeJobsCount" to tech.activeJobsCount,
                    "ratingAvg" to tech.ratingAvg,
                    "demoRecord" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DemoSandboxData.demoBookings.forEach { bk ->
            batch.set(
                db.collection("bookings").document(bk.id),
                mapOf(
                    "bookingNumber" to bk.bookingNumber,
                    "customerId" to uid,
                    "customerName" to bk.customerName,
                    "customerMobile" to bk.customerMobile,
                    "address" to bk.address,
                    "landmark" to bk.landmark,
                    "serviceId" to bk.serviceId,
                    "serviceNameEn" to bk.serviceNameEn,
                    "serviceNameHi" to bk.serviceNameHi,
                    "preferredDate" to bk.preferredDate,
                    "preferredTime" to bk.preferredTime,
                    "problemDescription" to bk.problemDescription,
                    "photoNotes" to bk.photoNotes,
                    "status" to bk.status,
                    "technicianUserId" to if (bk.technicianUserId.isNotBlank()) uid else "",
                    "technicianId" to bk.technicianId,
                    "technicianName" to bk.technicianName,
                    "technicianMobile" to bk.technicianMobile,
                    "checklistItems" to bk.checklistItems,
                    "beforeAfterNotes" to bk.beforeAfterNotes,
                    "materialsUsed" to bk.materialsUsed,
                    "materialCharges" to bk.materialCharges,
                    "labourCharges" to bk.labourCharges,
                    "otherCharges" to bk.otherCharges,
                    "technicianRemarks" to bk.technicianRemarks,
                    "customerSignatureName" to bk.customerSignatureName,
                    "estimatedTotal" to bk.estimatedTotal,
                    "adminVerified" to bk.adminVerified,
                    "demoRecord" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DemoSandboxData.demoInvoices.forEach { inv ->
            batch.set(
                db.collection("invoices").document(inv.id),
                mapOf(
                    "invoiceNumber" to inv.invoiceNumber,
                    "bookingId" to inv.bookingId,
                    "customerId" to uid,
                    "customerName" to inv.customerName,
                    "customerMobile" to inv.customerMobile,
                    "customerAddress" to inv.customerAddress,
                    "serviceName" to inv.serviceName,
                    "technicianUserId" to uid,
                    "technicianName" to inv.technicianName,
                    "labourCharges" to inv.labourCharges,
                    "materialCharges" to inv.materialCharges,
                    "otherCharges" to inv.otherCharges,
                    "totalAmount" to inv.totalAmount,
                    "amountReceived" to inv.amountReceived,
                    "pendingAmount" to inv.pendingAmount,
                    "paymentMethod" to inv.paymentMethod,
                    "paymentStatus" to inv.paymentStatus,
                    "invoiceDate" to inv.invoiceDate,
                    "demoRecord" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DemoSandboxData.demoExpenses.forEach { exp ->
            batch.set(
                db.collection("expenses").document(exp.id),
                mapOf(
                    "title" to exp.title,
                    "category" to exp.category,
                    "amount" to exp.amount,
                    "expenseDate" to exp.expenseDate,
                    "notes" to exp.notes,
                    "demoRecord" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.commit().await()
    }

    private suspend fun createNotificationInternal(
        userId: String,
        titleEn: String,
        titleHi: String,
        messageEn: String,
        messageHi: String,
        type: String,
        bookingId: String,
    ) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to userId,
                    "titleEn" to titleEn.take(120),
                    "titleHi" to titleHi.take(160),
                    "messageEn" to messageEn.take(400),
                    "messageHi" to messageHi.take(500),
                    "type" to type.take(40),
                    "bookingId" to bookingId.take(128),
                    "readFlag" to false,
                    "demoRecord" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    private suspend inline fun <T> runCatchingMutation(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> T,
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
