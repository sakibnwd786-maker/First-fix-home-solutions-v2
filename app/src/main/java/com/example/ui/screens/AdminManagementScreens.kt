package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.*
import com.example.util.PdfInvoiceGenerator
import com.example.util.WhatsAppHelper

@Composable
fun AdminCatalogAndStaffTab(
    lang: AppLanguage,
    servicesState: UiState<List<ServiceItem>>,
    techniciansState: UiState<List<TechnicianProfile>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    usersState: UiState<List<UserProfile>>,
    onUpdateService: (ServiceItem) -> Unit,
    onAddTechnician: (userId: String, name: String, mobile: String, specialty: String, area: String) -> Unit,
) {
    var section by remember { mutableStateOf("Services") }
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var showAddTechDialog by remember { mutableStateOf(false) }
    var prefillTechUser by remember { mutableStateOf<UserProfile?>(null) }

    val services = (servicesState as? UiState.Success)?.data ?: emptyList()
    val technicians = (techniciansState as? UiState.Success)?.data ?: emptyList()
    val attendance = (attendanceState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Catalog, Staff & Customers", "सेवाएं, स्टाफ और ग्राहक"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Services", "Technicians", "Attendance", "Customers").forEach { sec ->
                    FilterChip(
                        selected = section == sec,
                        onClick = { section = sec },
                        label = { Text(sec) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        when (section) {
            "Services" -> {
                items(services, key = { it.id.ifBlank { it.categoryKey } }) { svc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (lang == AppLanguage.HI) svc.nameHi else svc.nameEn, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Base: ₹${svc.basePrice} • Visit: ₹${svc.inspectionCharge} • ${if (svc.available) "Active" else "Hidden"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { editingService = svc }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit service")
                            }
                        }
                    }
                }
            }
            "Technicians" -> {
                item {
                    Button(
                        onClick = { showAddTechDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Add Technician", "नया तकनीशियन जोड़ें"))
                    }
                }
                items(technicians, key = { it.id }) { tech ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tech.name, style = MaterialTheme.typography.titleMedium)
                            Text("${tech.specialty} • ${tech.area}", style = MaterialTheme.typography.bodySmall)
                            Text("Mobile: ${tech.mobile} • Rating: ${tech.ratingAvg}★", style = MaterialTheme.typography.labelMedium, color = SkyAccent)
                        }
                    }
                }
            }
            "Attendance" -> {
                if (attendance.isEmpty()) {
                    item { EmptyStateCard(Icons.Outlined.EventAvailable, "No attendance logs", "Technician check-ins appear here.") }
                } else {
                    items(attendance, key = { it.id }) { att ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(att.technicianName, style = MaterialTheme.typography.titleSmall)
                                    Text("${att.date} • ${att.checkInTime}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(att.status, style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                            }
                        }
                    }
                }
            }
            "Customers" -> {
                if (users.isEmpty()) {
                    item { EmptyStateCard(Icons.Outlined.PeopleOutline, "No registered customers yet", "Customers appear automatically upon sign-in.") }
                } else {
                    items(users, key = { it.userId }) { usr ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${usr.displayName} (${usr.role})", style = MaterialTheme.typography.titleSmall)
                                if (usr.email.isNotBlank()) {
                                    Text(usr.email, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                                }
                                Text("${usr.mobile.ifBlank { "No mobile" }} • ${usr.address}", style = MaterialTheme.typography.bodySmall)
                                Text("UID: ${usr.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (usr.role == "customer") {
                                    FilledTonalButton(
                                        onClick = {
                                            prefillTechUser = usr
                                            showAddTechDialog = true
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Outlined.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(AppStrings.t(lang, "Authorize as Technician", "तकनीशियन की अनुमति दें"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingService?.let { svc ->
        var nameEn by remember { mutableStateOf(svc.nameEn) }
        var descEn by remember { mutableStateOf(svc.descriptionEn) }
        var basePrice by remember { mutableStateOf(svc.basePrice.toString()) }
        var visitPrice by remember { mutableStateOf(svc.inspectionCharge.toString()) }
        var available by remember { mutableStateOf(svc.available) }

        AlertDialog(
            onDismissRequest = { editingService = null },
            title = { Text(AppStrings.t(lang, "Edit Service Price & Details", "सेवा मूल्य व विवरण संपादित करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Service Name") })
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedTextField(
                        value = basePrice,
                        onValueChange = { basePrice = it.filter { c -> c.isDigit() } },
                        label = { Text("Base Price ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = visitPrice,
                        onValueChange = { visitPrice = it.filter { c -> c.isDigit() } },
                        label = { Text("Inspection Charge ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = available, onCheckedChange = { available = it })
                        Spacer(Modifier.width(8.dp))
                        Text(AppStrings.t(lang, "Service Available", "सेवा उपलब्ध"))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateService(
                            svc.copy(
                                nameEn = nameEn,
                                descriptionEn = descEn,
                                basePrice = basePrice.toLongOrNull() ?: svc.basePrice,
                                inspectionCharge = visitPrice.toLongOrNull() ?: svc.inspectionCharge,
                                available = available,
                            )
                        )
                        editingService = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Save", "सहेजें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingService = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }

    if (showAddTechDialog) {
        var name by remember(prefillTechUser) { mutableStateOf(prefillTechUser?.displayName ?: "") }
        var mobile by remember(prefillTechUser) { mutableStateOf(prefillTechUser?.mobile ?: "") }
        var specialty by remember { mutableStateOf("AC, Electrical & Geyser") }
        var area by remember { mutableStateOf("Nawada Town") }
        var uid by remember(prefillTechUser) { mutableStateOf(prefillTechUser?.userId ?: "") }

        AlertDialog(
            onDismissRequest = {
                showAddTechDialog = false
                prefillTechUser = null
            },
            title = { Text(AppStrings.t(lang, "Add / Authorize Technician", "तकनीशियन जोड़ें / अनुमति दें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") })
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Mobile *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Specialty") })
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Service Area") })
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("User UID (from Customers tab)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && mobile.length >= 6) {
                            onAddTechnician(uid, name, mobile, specialty, area)
                            showAddTechDialog = false
                            prefillTechUser = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Authorize & Save", "सहेजें"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddTechDialog = false
                        prefillTechUser = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }
}

@Composable
fun AdminFinanceAndFeedbackTab(
    lang: AppLanguage,
    invoicesState: UiState<List<Invoice>>,
    expensesState: UiState<List<Expense>>,
    complaintsState: UiState<List<Complaint>>,
    reviewsState: UiState<List<Review>>,
    onRecordVerifiedPayment: (Invoice, Long, String, String, String) -> Unit,
    onAddExpense: (title: String, category: String, amount: Long, notes: String) -> Unit,
    onResolveComplaint: (complaintId: String, status: String, response: String) -> Unit,
    onToast: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf("Invoices") }
    var paymentTarget by remember { mutableStateOf<Invoice?>(null) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var complaintTarget by remember { mutableStateOf<Complaint?>(null) }

    val invoices = (invoicesState as? UiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()
    val complaints = (complaintsState as? UiState.Success)?.data ?: emptyList()
    val reviews = (reviewsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Billing, Expenses & Care", "बिलिंग, खर्च और फ़ीडबैक"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Invoices", "Expenses", "Complaints", "Reviews").forEach { tab ->
                    FilterChip(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        label = { Text(tab) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        when (subTab) {
            "Invoices" -> {
                if (invoices.isEmpty()) {
                    item { EmptyStateCard(Icons.Outlined.ReceiptLong, "No invoices yet", "Verify a completed booking to generate an invoice.") }
                } else {
                    items(invoices, key = { it.id }) { inv ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(inv.invoiceNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                                        Text("${inv.customerName} • ${inv.serviceName}", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        inv.paymentStatus,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (inv.paymentStatus == "Paid") EmeraldSuccess else CrimsonError,
                                    )
                                }
                                Text(
                                    "Total: ₹${inv.totalAmount} | Received: ₹${inv.amountReceived} | Pending: ₹${inv.pendingAmount} (${inv.paymentMethod})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (inv.pendingAmount > 0L) {
                                        Button(
                                            onClick = { paymentTarget = inv },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Text(AppStrings.t(lang, "Record Payment", "भुगतान दर्ज करें"), maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PdfInvoiceGenerator.generateAndShareInvoice(context, inv)
                                                .onFailure { onToast(it.localizedMessage ?: "PDF error", true) }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Text(AppStrings.t(lang, "PDF", "पीडीएफ"))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            WhatsAppHelper.openWhatsAppChat(
                                                context,
                                                inv.customerMobile,
                                                WhatsAppHelper.buildInvoiceShareMessage(inv, lang),
                                                lang,
                                            )
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Text(AppStrings.t(lang, "WhatsApp", "व्हाट्सएप"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "Expenses" -> {
                item {
                    Button(
                        onClick = { showAddExpenseDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Add Business Expense", "नया खर्च जोड़ें"))
                    }
                }
                items(expenses, key = { it.id }) { exp ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall)
                                Text("${exp.category} • ${exp.expenseDate}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("₹${exp.amount}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CrimsonError)
                        }
                    }
                }
            }
            "Complaints" -> {
                if (complaints.isEmpty()) {
                    item { EmptyStateCard(Icons.Outlined.SupportAgent, "No complaints", "All customer tickets are clear.") }
                } else {
                    items(complaints, key = { it.id }) { comp ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${comp.subject} (${comp.customerName})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text(comp.status, style = MaterialTheme.typography.labelMedium, color = SkyAccent)
                                }
                                Text(comp.description, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = { complaintTarget = comp },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(AppStrings.t(lang, "Respond & Resolve", "उत्तर दें व हल करें"))
                                }
                            }
                        }
                    }
                }
            }
            "Reviews" -> {
                if (reviews.isEmpty()) {
                    item { EmptyStateCard(Icons.Outlined.Reviews, "No reviews yet", "Customer ratings appear here after service completion.") }
                } else {
                    items(reviews, key = { it.id }) { rev ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${rev.customerName} • ${rev.serviceName}", style = MaterialTheme.typography.titleSmall)
                                    Text("${rev.rating}★", style = MaterialTheme.typography.titleSmall, color = AmberWarning)
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    paymentTarget?.let { inv ->
        var amountStr by remember { mutableStateOf(inv.pendingAmount.toString()) }
        var method by remember { mutableStateOf("UPI") }
        var refNo by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("Verified by Admin") }

        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text(AppStrings.t(lang, "Record Verified Payment", "सत्यापित भुगतान दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${inv.invoiceNumber} • Pending: ₹${inv.pendingAmount}", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cash", "UPI", "Bank Transfer").forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(m) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Verified Amount ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = refNo,
                        onValueChange = { refNo = it },
                        label = { Text("UPI / Bank Ref / Receipt No.") },
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Verification Note") },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onRecordVerifiedPayment(inv, amt, method, refNo, notes)
                            paymentTarget = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Verify & Save", "सत्यापित करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }

    if (showAddExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Parts") }
        var amountStr by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddExpenseDialog = false },
            title = { Text(AppStrings.t(lang, "Add Business Expense", "खर्च जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Parts", "Fuel", "Salary", "Tools").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Amount ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (title.isNotBlank() && amt > 0L) {
                            onAddExpense(title, category, amt, notes)
                            showAddExpenseDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Save Expense", "सहेजें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExpenseDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }

    complaintTarget?.let { comp ->
        var response by remember { mutableStateOf(comp.adminResponse) }
        AlertDialog(
            onDismissRequest = { complaintTarget = null },
            title = { Text(AppStrings.t(lang, "Resolve Complaint", "शिकायत का समाधान")) },
            text = {
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = { Text("Admin Response") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResolveComplaint(comp.id, "Resolved", response.ifBlank { "Resolved by Admin" })
                        complaintTarget = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Mark Resolved", "हल करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { complaintTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }
}
