package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PortalRole(val wireValue: String, val labelEn: String, val labelHi: String) {
    CUSTOMER("customer", "Customer", "ग्राहक"),
    TECHNICIAN("technician", "Technician", "तकनीशियन"),
    ADMIN("admin", "Admin", "एडमिन");

    companion object {
        fun fromWire(value: String?): PortalRole =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class BookingStatus(val wireValue: String, val stepIndex: Int) {
    PENDING("Pending", 0),
    APPROVED("Approved", 1),
    ASSIGNED("Assigned", 2),
    ACCEPTED("Accepted", 3),
    ON_THE_WAY("On The Way", 4),
    IN_PROGRESS("In Progress", 5),
    COMPLETED("Completed", 6),
    VERIFIED("Verified", 7),
    CANCELLED("Cancelled", -1),
    REJECTED("Rejected", -1);

    companion object {
        fun fromWire(value: String?): BookingStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val mobile: String = "",
    val address: String = "",
    val landmark: String = "",
    val preferredLanguage: String = "en",
    val role: String = "customer",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServiceItem(
    @DocumentId val id: String = "",
    val categoryKey: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val descriptionEn: String = "",
    val descriptionHi: String = "",
    val basePrice: Long = 0L,
    val inspectionCharge: Long = 0L,
    val estimatedMinutes: Long = 60L,
    val available: Boolean = true,
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TechnicianProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mobile: String = "",
    val specialty: String = "",
    val area: String = "Nawada Town",
    val available: Boolean = true,
    val activeJobsCount: Long = 0L,
    val ratingAvg: Double = 4.8,
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val bookingNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val address: String = "",
    val landmark: String = "",
    val serviceId: String = "",
    val serviceNameEn: String = "",
    val serviceNameHi: String = "",
    val preferredDate: String = "",
    val preferredTime: String = "",
    val problemDescription: String = "",
    val photoNotes: List<String> = emptyList(),
    val status: String = "Pending",
    val technicianUserId: String = "",
    val technicianId: String = "",
    val technicianName: String = "",
    val technicianMobile: String = "",
    val checklistItems: List<String> = emptyList(),
    val beforeAfterNotes: String = "",
    val materialsUsed: String = "",
    val materialCharges: Long = 0L,
    val labourCharges: Long = 0L,
    val otherCharges: Long = 0L,
    val technicianRemarks: String = "",
    val customerSignatureName: String = "",
    val estimatedTotal: Long = 0L,
    val adminVerified: Boolean = false,
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: BookingStatus get() = BookingStatus.fromWire(status)
    val computedTotal: Long get() = (labourCharges + materialCharges + otherCharges).takeIf { it > 0 } ?: estimatedTotal
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val invoiceNumber: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val customerAddress: String = "",
    val serviceName: String = "",
    val technicianUserId: String = "",
    val technicianName: String = "",
    val labourCharges: Long = 0L,
    val materialCharges: Long = 0L,
    val otherCharges: Long = 0L,
    val totalAmount: Long = 0L,
    val amountReceived: Long = 0L,
    val pendingAmount: Long = 0L,
    val paymentMethod: String = "Pending",
    val paymentStatus: String = "Unpaid",
    val invoiceDate: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val invoiceId: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Long = 0L,
    val paymentMethod: String = "Cash",
    val referenceNumber: String = "",
    val verifiedByAdmin: Boolean = true,
    val paymentDate: String = "",
    val notes: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Parts",
    val amount: Long = 0L,
    val expenseDate: String = "",
    val notes: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val technicianUserId: String = "",
    val technicianName: String = "",
    val date: String = "",
    val status: String = "Present",
    val checkInTime: String = "",
    val notes: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val bookingId: String = "",
    val subject: String = "",
    val description: String = "",
    val status: String = "Open",
    val adminResponse: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val bookingId: String = "",
    val serviceName: String = "",
    val technicianName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val messageEn: String = "",
    val messageHi: String = "",
    val type: String = "booking",
    val bookingId: String = "",
    val readFlag: Boolean = false,
    val demoRecord: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
