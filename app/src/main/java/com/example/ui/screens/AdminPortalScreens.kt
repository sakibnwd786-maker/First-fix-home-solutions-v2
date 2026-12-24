package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.WhatsAppHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminOverviewTab(
    lang: AppLanguage,
    isAdmin: Boolean,
    bookingsState: UiState<List<Booking>>,
    techniciansState: UiState<List<TechnicianProfile>>,
    usersState: UiState<List<UserProfile>>,
    invoicesState: UiState<List<Invoice>>,
    expensesState: UiState<List<Expense>>,
    isBusy: Boolean,
    onSeedDemoData: () -> Unit,
) {
    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val technicians = (techniciansState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val invoices = (invoicesState as? UiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()

    var reportPeriod by remember { mutableStateOf("Monthly") }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val monthPrefix = remember(today) { today.take(7) }

    val filteredInvoices = remember(invoices, reportPeriod, today, monthPrefix) {
        when (reportPeriod) {
            "Daily" -> invoices.filter { it.invoiceDate == today }
            "Weekly" -> invoices.take(15)
            else -> invoices.filter { it.invoiceDate.startsWith(monthPrefix) || it.invoiceDate.isNotBlank() }
        }
    }

    val totalCustomers = maxOf(
        users.count { it.role == "customer" },
        bookings.map { it.customerId }.distinct().size
    )
    val pendingCount = bookings.count { it.statusEnum == BookingStatus.PENDING }
    val newCount = bookings.count { it.statusEnum == BookingStatus.PENDING || it.statusEnum == BookingStatus.APPROVED }
    val completedCount = bookings.count { it.statusEnum == BookingStatus.COMPLETED || it.statusEnum == BookingStatus.VERIFIED }
    val cancelledCount = bookings.count { it.statusEnum == BookingStatus.CANCELLED || it.statusEnum == BookingStatus.REJECTED }

    val grossBilled = filteredInvoices.sumOf { it.totalAmount }
    val verifiedCollected = filteredInvoices.sumOf { it.amountReceived }
    val pendingReceivables = filteredInvoices.sumOf { it.pendingAmount }
    val totalExpenses = expenses.sumOf { it.amount }
    val netProfit = verifiedCollected - totalExpenses

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!isAdmin) {
            item {
                DemoBanner(
                    lang = lang,
                    textOverride = AppStrings.t(
                        lang,
                        "ADMIN DEMO PREVIEW: Sign in with Admin account to write live company records. Viewing [DEMO] data below.",
                        "एडमिन डेमो पूर्वावलोकन: लाइव कंपनी डेटा के लिए एडमिन खाते से साइन इन करें।"
                    ),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = AppStrings.t(lang, "Admin Command Center", "एडमिन डैशबोर्ड"),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (isAdmin) {
                    FilledTonalButton(
                        onClick = onSeedDemoData,
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("seed_demo_data_button"),
                    ) {
                        Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Load Demo Data", "डेमो डेटा लोड करें"))
                    }
                }
            }
        }

        // KPI Grid (3 rows of 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "Total Customers", "कुल ग्राहक"),
                        value = "$totalCustomers",
                        icon = Icons.Outlined.People,
                        accentColor = NavyPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "Technicians", "तकनीशियन"),
                        value = "${technicians.size}",
                        icon = Icons.Outlined.Engineering,
                        accentColor = SkyAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "New Bookings", "नई बुकिंग"),
                        value = "$newCount",
                        icon = Icons.Outlined.FiberNew,
                        accentColor = IndigoInfo,
                        modifier = Modifier.weight(1f),
                    )
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "Pending Approval", "स्वीकृति लंबित"),
                        value = "$pendingCount",
                        icon = Icons.Outlined.HourglassEmpty,
                        accentColor = AmberWarning,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "Completed Jobs", "पूर्ण कार्य"),
                        value = "$completedCount",
                        icon = Icons.Outlined.TaskAlt,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                    )
                    CorporateKpiCard(
                        title = AppStrings.t(lang, "Cancelled / Rejected", "रद्द / अस्वीकृत"),
                        value = "$cancelledCount",
                        icon = Icons.Outlined.Cancel,
                        accentColor = CrimsonError,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Revenue Reports & P&L Estimates
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 1.dp,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = AppStrings.t(lang, "Revenue Reports & Profit/Loss", "राजस्व रिपोर्ट और लाभ/हानि"),
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Daily", "Weekly", "Monthly").forEach { period ->
                            FilterChip(
                                selected = reportPeriod == period,
                                onClick = { reportPeriod = period },
                                label = { Text(period) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    ReportMetricRow(AppStrings.t(lang, "Total Billed ($reportPeriod)", "कुल बिल ($reportPeriod)"), "₹$grossBilled", NavyPrimary)
                    ReportMetricRow(AppStrings.t(lang, "Verified Collected Revenue", "सत्यापित प्राप्त राशि"), "₹$verifiedCollected", EmeraldSuccess)
                    ReportMetricRow(AppStrings.t(lang, "Pending Receivables", "शेष बकाया"), "₹$pendingReceivables", AmberWarning)
                    ReportMetricRow(AppStrings.t(lang, "Total Business Expenses", "कुल व्यापार खर्च"), "₹$totalExpenses", CrimsonError)

                    // Visual Profit vs Expense Bar
                    val denom = (verifiedCollected + totalExpenses).coerceAtLeast(1L).toFloat()
                    val revFrac = (verifiedCollected / denom).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = AppStrings.t(lang, "Revenue vs Expense Ratio", "आय बनाम खर्च अनुपात"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CrimsonSoft)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(revFrac)
                                    .background(EmeraldSuccess)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (netProfit >= 0) EmeraldSoft else CrimsonSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = AppStrings.t(lang, "Estimated Net Profit / Loss", "अनुमानित शुद्ध लाभ / हानि"),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (netProfit >= 0) EmeraldSuccess else CrimsonError,
                            )
                            Text(
                                text = "₹$netProfit",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (netProfit >= 0) EmeraldSuccess else CrimsonError,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun AdminBookingsAndDispatchTab(
    lang: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    techniciansState: UiState<List<TechnicianProfile>>,
    onApproveOrReject: (Booking, Boolean) -> Unit,
    onAssignTechnician: (Booking, TechnicianProfile) -> Unit,
    onVerifyAndGenerateInvoice: (Booking) -> Unit,
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("All") }
    var assignTarget by remember { mutableStateOf<Booking?>(null) }

    val filters = listOf("All", "Pending", "Approved", "Assigned", "Completed", "Verified")
    val technicians = (techniciansState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Booking Approval & Dispatch", "बुकिंग स्वीकृति और असाइनमेंट"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        when (bookingsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.ErrorOutline, "Error", bookingsState.message)
            }
            is UiState.Success -> {
                val list = bookingsState.data.filter { filter == "All" || it.status == filter }
                if (list.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Outlined.AssignmentTurnedIn,
                            AppStrings.t(lang, "No bookings in this filter", "इस श्रेणी में कोई बुकिंग नहीं"),
                            AppStrings.t(lang, "Switch filters above to view all jobs.", "सभी बुकिंग देखने के लिए फ़िल्टर बदलें।"),
                        )
                    }
                } else {
                    items(list, key = { it.id }) { bk ->
                        AdminBookingControlCard(
                            booking = bk,
                            lang = lang,
                            onApprove = {
                                onApproveOrReject(bk, true)
                                WhatsAppHelper.openWhatsAppChat(
                                    context,
                                    bk.customerMobile,
                                    WhatsAppHelper.buildApprovalMessage(bk, lang),
                                    lang,
                                )
                            },
                            onReject = { onApproveOrReject(bk, false) },
                            onAssignClick = { assignTarget = bk },
                            onVerifyAndInvoice = { onVerifyAndGenerateInvoice(bk) },
                            onWhatsAppCustomer = {
                                WhatsAppHelper.openWhatsAppChat(
                                    context,
                                    bk.customerMobile,
                                    WhatsAppHelper.buildAssignmentMessage(bk, lang),
                                    lang,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    assignTarget?.let { bk ->
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text(AppStrings.t(lang, "Assign Technician (${bk.bookingNumber})", "तकनीशियन चुनें (${bk.bookingNumber})")) },
            text = {
                if (technicians.isEmpty()) {
                    Text(
                        AppStrings.t(
                            lang,
                            "No technicians added yet. Go to Catalog & Staff tab to add a technician first.",
                            "अभी कोई तकनीशियन नहीं जोड़ा गया है। पहले स्टाफ टैब से जोड़ें।"
                        )
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        technicians.forEach { tech ->
                            Surface(
                                onClick = {
                                    onAssignTechnician(bk, tech)
                                    val updated = bk.copy(technicianName = tech.name, technicianMobile = tech.mobile)
                                    WhatsAppHelper.openWhatsAppChat(
                                        context,
                                        bk.customerMobile,
                                        WhatsAppHelper.buildAssignmentMessage(updated, lang),
                                        lang,
                                    )
                                    assignTarget = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = SkySoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(tech.name, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text("${tech.specialty} • ${tech.mobile}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Close", "बंद करें"))
                }
            },
        )
    }
}

@Composable
private fun AdminBookingControlCard(
    booking: Booking,
    lang: AppLanguage,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onAssignClick: () -> Unit,
    onVerifyAndInvoice: () -> Unit,
    onWhatsAppCustomer: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(booking.bookingNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                    Text(if (lang == AppLanguage.HI) booking.serviceNameHi else booking.serviceNameEn, style = MaterialTheme.typography.titleMedium)
                }
                StatusBadge(status = booking.statusEnum, lang = lang)
            }

            Text("${booking.customerName} (${booking.customerMobile})", style = MaterialTheme.typography.titleSmall)
            Text("${booking.address} • ${booking.landmark}", style = MaterialTheme.typography.bodySmall)
            Text("${booking.preferredDate} | ${booking.preferredTime}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(booking.problemDescription, style = MaterialTheme.typography.bodySmall)

            if (booking.technicianName.isNotBlank()) {
                Text(
                    text = "${AppStrings.t(lang, "Technician:", "तकनीशियन:")} ${booking.technicianName} (${booking.technicianMobile})",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyPrimary,
                )
            }
            if (booking.checklistItems.isNotEmpty() || booking.customerSignatureName.isNotBlank()) {
                Text(
                    text = "Checklist: ${booking.checklistItems.size} items • Total: ₹${booking.computedTotal} • Signed: ${booking.customerSignatureName.ifBlank { "Pending" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess,
                )
            }

            // Admin Workflow Actions
            when (booking.statusEnum) {
                BookingStatus.PENDING -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onApprove, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(AppStrings.t(lang, "Approve & Notify", "स्वीकृत करें"))
                        }
                        OutlinedButton(
                            onClick = onReject,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(AppStrings.t(lang, "Reject", "अस्वीकार"))
                        }
                    }
                }
                BookingStatus.APPROVED -> {
                    Button(onClick = onAssignClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Assign Technician Manually", "तकनीशियन नियुक्त करें"))
                    }
                }
                BookingStatus.ASSIGNED, BookingStatus.ACCEPTED, BookingStatus.ON_THE_WAY, BookingStatus.IN_PROGRESS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onAssignClick, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(AppStrings.t(lang, "Reassign Tech", "बदलें"))
                        }
                        OutlinedButton(onClick = onWhatsAppCustomer, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(AppStrings.t(lang, "WhatsApp Alert", "व्हाट्सएप"))
                        }
                    }
                }
                BookingStatus.COMPLETED -> {
                    Button(
                        onClick = onVerifyAndInvoice,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Verify Completion & Generate Invoice", "सत्यापित करें और चालान बनाएं"))
                    }
                }
                else -> {}
            }
        }
    }
}
