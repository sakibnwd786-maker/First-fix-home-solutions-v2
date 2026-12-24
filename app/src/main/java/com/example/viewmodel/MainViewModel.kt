package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoSandboxData
import com.example.data.FirstFixRepository
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: FirstFixRepository,
    private val currentUserId: String,
    private val auth: FirebaseAuth,
) : ViewModel() {

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _activePortal = MutableStateFlow(PortalRole.CUSTOMER)
    val activePortal: StateFlow<PortalRole> = _activePortal.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isTechnician = MutableStateFlow(false)
    val isTechnician: StateFlow<Boolean> = _isTechnician.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<Pair<String, Boolean>?>(null)
    val feedbackMessage: StateFlow<Pair<String, Boolean>?> = _feedbackMessage.asStateFlow()

    // Local preview overrides for non-admin testers exploring Technician/Admin DEMO mode
    private val _demoBookings = MutableStateFlow(DemoSandboxData.demoBookings)
    private val _demoInvoices = MutableStateFlow(DemoSandboxData.demoInvoices)
    private val _demoExpenses = MutableStateFlow(DemoSandboxData.demoExpenses)
    private val _demoTechnicians = MutableStateFlow(DemoSandboxData.demoTechnicians)
    private val _demoAttendance = MutableStateFlow(DemoSandboxData.demoAttendance)

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val admin = repository.isUserAdmin(currentUserId)
            _isAdmin.value = admin
            val tech = if (!admin) repository.isUserTechnician(currentUserId) else false
            _isTechnician.value = tech
            if (admin) {
                repository.ensureBootstrapAdminDocument()
                repository.ensureDefaultServicesSeeded()
            } else if (tech) {
                _activePortal.value = PortalRole.TECHNICIAN
            }
            val user = auth.currentUser
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = user?.displayName ?: "Customer",
                email = user?.email ?: "",
                isAdminUser = admin,
            )
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .onEach { profile ->
            if (profile != null) {
                val pref = if (profile.preferredLanguage == "hi") AppLanguage.HI else AppLanguage.EN
                _language.value = pref
            }
        }
        .catch { e ->
            unwrapFirestoreError(e, "profile")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val servicesState: StateFlow<UiState<List<ServiceItem>>> = repository.observeServices()
        .map<List<ServiceItem>, UiState<List<ServiceItem>>> { UiState.Success(it) }
        .catch { e -> emit(toUiError(e, "Failed to load services")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customerBookingsState: StateFlow<UiState<List<Booking>>> = repository.observeCustomerBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .catch { e -> emit(toUiError(e, "Failed to load your bookings")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customerInvoicesState: StateFlow<UiState<List<Invoice>>> = repository.observeCustomerInvoices(currentUserId)
        .map<List<Invoice>, UiState<List<Invoice>>> { UiState.Success(it) }
        .catch { e -> emit(toUiError(e, "Failed to load invoices")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customerPaymentsState: StateFlow<UiState<List<PaymentRecord>>> = repository.observeCustomerPayments(currentUserId)
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { e -> emit(toUiError(e, "Failed to load payments")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val technicianBookingsState: StateFlow<UiState<List<Booking>>> = combine(
        isAdmin,
        isTechnician,
        repository.observeTechnicianBookings(currentUserId)
            .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
            .catch { e -> emit(toUiError(e, "Failed to load technician jobs")) },
        _demoBookings,
    ) { admin, tech, liveState, demoList ->
        if (liveState is UiState.Success && liveState.data.isNotEmpty()) {
            liveState
        } else if (!admin && !tech && _activePortal.value == PortalRole.TECHNICIAN) {
            UiState.Success(demoList)
        } else {
            liveState
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> = combine(isAdmin, isTechnician) { admin, tech ->
        admin to tech
    }.flatMapLatest { (admin, tech) ->
        repository.observeAttendance(admin, currentUserId)
            .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { list ->
                if (!admin && !tech && list.isEmpty()) UiState.Success(_demoAttendance.value) else UiState.Success(list)
            }
            .catch { e -> emit(toUiError(e, "Failed to load attendance")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val techniciansState: StateFlow<UiState<List<TechnicianProfile>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeTechnicians(true, currentUserId)
                .map<List<TechnicianProfile>, UiState<List<TechnicianProfile>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load technicians")) }
        } else {
            _demoTechnicians.map { UiState.Success(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminBookingsState: StateFlow<UiState<List<Booking>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeAllBookings()
                .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load all bookings")) }
        } else {
            _demoBookings.map { UiState.Success(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminInvoicesState: StateFlow<UiState<List<Invoice>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeAllInvoices()
                .map<List<Invoice>, UiState<List<Invoice>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load invoices")) }
        } else {
            _demoInvoices.map { UiState.Success(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminPaymentsState: StateFlow<UiState<List<PaymentRecord>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeAllPayments()
                .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load payments")) }
        } else {
            flowOf(UiState.Success(emptyList()))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val expensesState: StateFlow<UiState<List<Expense>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeExpenses()
                .map<List<Expense>, UiState<List<Expense>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load expenses")) }
        } else {
            _demoExpenses.map { UiState.Success(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = isAdmin.flatMapLatest { admin ->
        if (admin) {
            repository.observeAllUsers()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { e -> emit(toUiError(e, "Failed to load customers")) }
        } else {
            flowOf(UiState.Success(emptyList()))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val complaintsState: StateFlow<UiState<List<Complaint>>> = isAdmin.flatMapLatest { admin ->
        repository.observeComplaints(admin, currentUserId)
            .map<List<Complaint>, UiState<List<Complaint>>> { UiState.Success(it) }
            .catch { e -> emit(toUiError(e, "Failed to load complaints")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reviewsState: StateFlow<UiState<List<Review>>> = repository.observeReviews()
        .map<List<Review>, UiState<List<Review>>> { UiState.Success(it) }
        .catch { e -> emit(toUiError(e, "Failed to load reviews")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> = isAdmin.flatMapLatest { admin ->
        repository.observeNotifications(admin, currentUserId)
            .map<List<NotificationItem>, UiState<List<NotificationItem>>> { UiState.Success(it) }
            .catch { e -> emit(toUiError(e, "Failed to load notifications")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        _language.value = next
        val prof = userProfile.value
        if (prof != null && prof.mobile.isNotBlank()) {
            viewModelScope.launch {
                repository.updateUserProfile(
                    displayName = prof.displayName,
                    mobile = prof.mobile,
                    address = prof.address,
                    landmark = prof.landmark,
                    preferredLanguage = next.code,
                )
            }
        }
    }

    fun switchPortal(role: PortalRole) {
        _activePortal.value = role
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showInfo(msg: String, isError: Boolean = false) {
        _feedbackMessage.value = msg to isError
    }

    fun saveProfile(name: String, mobile: String, address: String, landmark: String) {
        runAction(
            successMsg = AppStrings.t(_language.value, "Profile saved", "प्रोफ़ाइल सहेजी गई"),
        ) {
            repository.updateUserProfile(name, mobile, address, landmark, _language.value.code)
        }
    }

    fun bookService(
        customerName: String,
        customerMobile: String,
        address: String,
        landmark: String,
        service: ServiceItem,
        preferredDate: String,
        preferredTime: String,
        problemDescription: String,
        photoNotes: List<String>,
        onCreated: (Booking) -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBooking(
                customerName, customerMobile, address, landmark,
                service, preferredDate, preferredTime, problemDescription, photoNotes
            )
            _isBusy.value = false
            res.onSuccess { bk ->
                showInfo(AppStrings.t(_language.value, "Booking ${bk.bookingNumber} submitted for Admin approval!", "बुकिंग ${bk.bookingNumber} एडमिन स्वीकृति के लिए भेजी गई!"))
                onCreated(bk)
            }.onFailure { err ->
                showInfo(err.localizedMessage ?: "Failed to submit booking", isError = true)
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        runAction(AppStrings.t(_language.value, "Booking cancelled", "बुकिंग रद्द की गई")) {
            repository.cancelPendingBooking(bookingId)
        }
    }

    fun submitComplaint(customerName: String, bookingId: String, subject: String, description: String) {
        runAction(AppStrings.t(_language.value, "Complaint submitted", "शिकायत दर्ज हो गई")) {
            repository.submitComplaint(customerName, bookingId, subject, description)
        }
    }

    fun submitReview(customerName: String, booking: Booking, rating: Long, comment: String) {
        runAction(AppStrings.t(_language.value, "Thank you for your feedback!", "आपके फ़ीडबैक के लिए धन्यवाद!")) {
            repository.submitReview(customerName, booking, rating, comment)
        }
    }

    fun updateTechnicianJob(
        booking: Booking,
        status: String,
        checklistItems: List<String>,
        beforeAfterNotes: String,
        materialsUsed: String,
        materialCharges: Long,
        labourCharges: Long,
        otherCharges: Long,
        technicianRemarks: String,
        customerSignatureName: String,
    ) {
        if (booking.demoRecord && !_isAdmin.value) {
            _demoBookings.update { list ->
                list.map {
                    if (it.id == booking.id) it.copy(
                        status = status,
                        checklistItems = checklistItems,
                        beforeAfterNotes = beforeAfterNotes,
                        materialsUsed = materialsUsed,
                        materialCharges = materialCharges,
                        labourCharges = labourCharges,
                        otherCharges = otherCharges,
                        technicianRemarks = technicianRemarks,
                        customerSignatureName = customerSignatureName,
                        estimatedTotal = materialCharges + labourCharges + otherCharges,
                    ) else it
                }
            }
            showInfo(AppStrings.t(_language.value, "[DEMO] Job updated locally", "[DEMO] कार्य अपडेट किया गया"))
            return
        }
        runAction(AppStrings.t(_language.value, "Job updated: $status", "कार्य अपडेट: $status")) {
            repository.updateTechnicianJob(
                booking.id, status, checklistItems, beforeAfterNotes, materialsUsed,
                materialCharges, labourCharges, otherCharges, technicianRemarks, customerSignatureName
            )
        }
    }

    fun markAttendance(techName: String, status: String, notes: String) {
        if (!_isAdmin.value && !_isTechnician.value) {
            _demoAttendance.update { list ->
                listOf(
                    AttendanceRecord(
                        id = "demo_att_${System.currentTimeMillis()}",
                        technicianUserId = currentUserId,
                        technicianName = techName,
                        date = "Today",
                        status = status,
                        checkInTime = "Now",
                        notes = notes,
                        demoRecord = true,
                    )
                ) + list
            }
            showInfo(AppStrings.t(_language.value, "[DEMO] Attendance marked", "[DEMO] उपस्थिति दर्ज"))
            return
        }
        runAction(AppStrings.t(_language.value, "Attendance marked: $status", "उपस्थिति दर्ज: $status")) {
            repository.recordAttendance(currentUserId, techName, status, notes)
        }
    }

    fun adminApproveOrReject(booking: Booking, approve: Boolean) {
        if (booking.demoRecord && !_isAdmin.value) {
            val next = if (approve) "Approved" else "Rejected"
            _demoBookings.update { list -> list.map { if (it.id == booking.id) it.copy(status = next) else it } }
            showInfo("[DEMO] Booking $next")
            return
        }
        runAction(AppStrings.t(_language.value, "Booking updated", "बुकिंग अपडेट हुई")) {
            repository.adminApproveOrRejectBooking(booking, approve)
        }
    }

    fun adminAssignTechnician(booking: Booking, tech: TechnicianProfile) {
        if (booking.demoRecord && !_isAdmin.value) {
            _demoBookings.update { list ->
                list.map {
                    if (it.id == booking.id) it.copy(
                        status = "Assigned",
                        technicianId = tech.id,
                        technicianUserId = tech.userId,
                        technicianName = tech.name,
                        technicianMobile = tech.mobile,
                    ) else it
                }
            }
            showInfo("[DEMO] Assigned ${tech.name}")
            return
        }
        runAction(AppStrings.t(_language.value, "Assigned ${tech.name}", "${tech.name} को नियुक्त किया गया")) {
            repository.adminAssignTechnician(booking, tech)
        }
    }

    fun adminVerifyAndGenerateInvoice(booking: Booking) {
        if (booking.demoRecord && !_isAdmin.value) {
            val total = booking.computedTotal
            val inv = Invoice(
                id = "demo_inv_${System.currentTimeMillis()}",
                invoiceNumber = "DEMO-INV-${booking.bookingNumber.takeLast(3)}",
                bookingId = booking.id,
                customerId = booking.customerId,
                customerName = booking.customerName,
                customerMobile = booking.customerMobile,
                customerAddress = booking.address,
                serviceName = booking.serviceNameEn,
                technicianName = booking.technicianName,
                labourCharges = booking.labourCharges.takeIf { it > 0 } ?: total,
                materialCharges = booking.materialCharges,
                otherCharges = booking.otherCharges,
                totalAmount = total,
                amountReceived = 0L,
                pendingAmount = total,
                paymentMethod = "Pending",
                paymentStatus = "Unpaid",
                invoiceDate = "2026-12-17",
                demoRecord = true,
            )
            _demoBookings.update { l -> l.map { if (it.id == booking.id) it.copy(status = "Verified", adminVerified = true) else it } }
            _demoInvoices.update { listOf(inv) + it }
            showInfo("[DEMO] Verified & Invoice Generated")
            return
        }
        runAction(AppStrings.t(_language.value, "Verified & Invoice Generated", "सत्यापित और चालान तैयार")) {
            repository.adminVerifyCompletionAndGenerateInvoice(booking).map { }
        }
    }

    fun adminRecordPayment(invoice: Invoice, amount: Long, method: String, reference: String, notes: String) {
        if (invoice.demoRecord && !_isAdmin.value) {
            _demoInvoices.update { list ->
                list.map {
                    if (it.id == invoice.id) {
                        val rec = (it.amountReceived + amount).coerceAtMost(it.totalAmount)
                        val pend = (it.totalAmount - rec).coerceAtLeast(0L)
                        it.copy(
                            amountReceived = rec,
                            pendingAmount = pend,
                            paymentMethod = method,
                            paymentStatus = if (pend == 0L) "Paid" else "Partial",
                        )
                    } else it
                }
            }
            showInfo("[DEMO] Payment verified & recorded")
            return
        }
        runAction(AppStrings.t(_language.value, "Verified payment recorded", "सत्यापित भुगतान दर्ज किया गया")) {
            repository.adminRecordVerifiedPayment(invoice, amount, method, reference, notes)
        }
    }

    fun adminUpdateService(service: ServiceItem) {
        runAction(AppStrings.t(_language.value, "Service updated", "सेवा अपडेट की गई")) {
            repository.adminUpdateService(service)
        }
    }

    fun adminAddTechnician(userId: String, name: String, mobile: String, specialty: String, area: String) {
        runAction(AppStrings.t(_language.value, "Technician added", "तकनीशियन जोड़ा गया")) {
            repository.adminAddTechnician(userId, name, mobile, specialty, area)
        }
    }

    fun adminAddExpense(title: String, category: String, amount: Long, notes: String) {
        if (!_isAdmin.value) {
            _demoExpenses.update {
                listOf(
                    Expense(
                        id = "demo_exp_${System.currentTimeMillis()}",
                        title = "[DEMO] $title",
                        category = category,
                        amount = amount,
                        expenseDate = "2026-12-17",
                        notes = notes,
                        demoRecord = true,
                    )
                ) + it
            }
            showInfo("[DEMO] Expense added")
            return
        }
        runAction(AppStrings.t(_language.value, "Expense recorded", "खर्च दर्ज किया गया")) {
            repository.adminAddExpense(title, category, amount, notes)
        }
    }

    fun adminResolveComplaint(complaintId: String, status: String, response: String) {
        runAction(AppStrings.t(_language.value, "Complaint updated", "शिकायत अपडेट हुई")) {
            repository.adminResolveComplaint(complaintId, status, response)
        }
    }

    fun seedDemoData() {
        runAction(AppStrings.t(_language.value, "Demo records loaded in Firestore", "डेमो डेटा लोड हो गया")) {
            repository.adminSeedDemoData()
        }
    }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess {
                showInfo(successMsg)
            }.onFailure { err ->
                showInfo(err.localizedMessage ?: "Operation failed", isError = true)
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, label: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("MainVM", "Error observing $label", firestoreError ?: error)
    }

    private fun <T> toUiError(error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MainVM", fallback, rootError)
        return UiState.Error(rootError.message ?: fallback)
    }
}
