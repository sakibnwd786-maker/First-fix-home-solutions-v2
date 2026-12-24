package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.DemoBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.WhatsAppHelper

@Composable
fun TechnicianJobsTab(
    lang: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onUpdateJob: (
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
    ) -> Unit,
) {
    val context = LocalContext.current
    var activeJob by remember { mutableStateOf<Booking?>(null) }

    val openedJob = activeJob
    if (openedJob != null) {
        BackHandler { activeJob = null }
        TechnicianJobExecutionSheet(
            booking = openedJob,
            lang = lang,
            isBusy = isBusy,
            onBack = { activeJob = null },
            onSave = { status, checklist, photosNote, materials, matCost, labCost, othCost, remarks, sigName ->
                onUpdateJob(
                    openedJob, status, checklist, photosNote, materials,
                    matCost, labCost, othCost, remarks, sigName
                )
                activeJob = null
            },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!isAdmin) {
            item {
                DemoBanner(
                    lang = lang,
                    textOverride = AppStrings.t(
                        lang,
                        "TECHNICIAN PORTAL: Assigned cloud jobs load live; if none are assigned, [DEMO] sample jobs are shown for workflow testing.",
                        "तकनीशियन पोर्टल: असाइन किए गए कार्य लाइव लोड होते हैं; परीक्षण के लिए [DEMO] नमूना कार्य भी दिखाए जाते हैं।"
                    ),
                )
            }
        }

        item {
            Text(
                text = AppStrings.t(lang, "Assigned Service Jobs", "नियुक्त सेवा कार्य"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        when (bookingsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.ErrorOutline, "Error", bookingsState.message)
            }
            is UiState.Success -> {
                val activeList = bookingsState.data.filter {
                    it.statusEnum !in listOf(BookingStatus.VERIFIED, BookingStatus.CANCELLED, BookingStatus.REJECTED)
                }
                if (activeList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Engineering,
                            title = AppStrings.t(lang, "No active jobs assigned", "कोई सक्रिय कार्य नियुक्त नहीं"),
                            subtitle = AppStrings.t(
                                lang,
                                "When Admin assigns a booking to you, it will appear here immediately.",
                                "जब एडमिन आपको कोई बुकिंग सौंपेगा, तो वह तुरंत यहाँ दिखाई देगी।"
                            ),
                        )
                    }
                } else {
                    items(activeList, key = { it.id }) { booking ->
                        TechnicianJobCard(
                            booking = booking,
                            lang = lang,
                            onCallCustomer = { WhatsAppHelper.dialNumber(context, booking.customerMobile, lang) },
                            onWhatsAppUpdate = {
                                WhatsAppHelper.openWhatsAppChat(
                                    context,
                                    booking.customerMobile,
                                    WhatsAppHelper.buildTechnicianVisitUpdate(booking, lang),
                                    lang,
                                )
                            },
                            onAcceptJob = {
                                onUpdateJob(
                                    booking, "Accepted", booking.checklistItems, booking.beforeAfterNotes,
                                    booking.materialsUsed, booking.materialCharges, booking.labourCharges,
                                    booking.otherCharges, booking.technicianRemarks, booking.customerSignatureName
                                )
                            },
                            onRejectJob = {
                                onUpdateJob(
                                    booking, "Assigned", booking.checklistItems, booking.beforeAfterNotes,
                                    booking.materialsUsed, booking.materialCharges, booking.labourCharges,
                                    booking.otherCharges, "Technician requested reassignment", booking.customerSignatureName
                                )
                            },
                            onOpenExecution = { activeJob = booking },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TechnicianJobCard(
    booking: Booking,
    lang: AppLanguage,
    onCallCustomer: () -> Unit,
    onWhatsAppUpdate: () -> Unit,
    onAcceptJob: () -> Unit,
    onRejectJob: () -> Unit,
    onOpenExecution: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(booking.bookingNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                    Text(
                        text = if (lang == AppLanguage.HI) booking.serviceNameHi else booking.serviceNameEn,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                StatusBadge(status = booking.statusEnum, lang = lang)
            }

            Text(
                text = "${booking.customerName} • ${booking.customerMobile}",
                style = MaterialTheme.typography.titleSmall,
                color = NavyPrimary,
            )
            Text(
                text = "${booking.address} (${booking.landmark})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${booking.preferredDate} • ${booking.preferredTime}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = booking.problemDescription,
                style = MaterialTheme.typography.bodyMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCallCustomer,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(AppStrings.t(lang, "Call", "कॉल"))
                }
                OutlinedButton(
                    onClick = onWhatsAppUpdate,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(AppStrings.t(lang, "WhatsApp", "व्हाट्सएप"))
                }
            }

            if (booking.statusEnum == BookingStatus.ASSIGNED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onAcceptJob,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Accept Job", "कार्य स्वीकारें"))
                    }
                    OutlinedButton(
                        onClick = onRejectJob,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Decline", "अस्वीकार"))
                    }
                }
            }

            Button(
                onClick = onOpenExecution,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_job_sheet_${booking.bookingNumber}"),
            ) {
                Icon(Icons.Outlined.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    AppStrings.t(
                        lang,
                        "Open Checklist, Photos & Billing Sheet",
                        "चेकलिस्ट, फोटो और बिलिंग शीट खोलें"
                    )
                )
            }
        }
    }
}

@Composable
private fun TechnicianJobExecutionSheet(
    booking: Booking,
    lang: AppLanguage,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
        status: String,
        checklist: List<String>,
        beforeAfterNotes: String,
        materialsUsed: String,
        materialCharges: Long,
        labourCharges: Long,
        otherCharges: Long,
        remarks: String,
        signatureName: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val templateItems = remember(booking.serviceId, booking.serviceNameEn) {
        ServiceCatalogDefaults.checklistForService(booking.serviceId, booking.serviceNameEn)
    }

    var selectedStatus by remember { mutableStateOf(booking.status.takeIf { it != "Assigned" } ?: "Accepted") }
    val checkedMap = remember(booking.id) {
        mutableStateMapOf<String, Boolean>().apply {
            templateItems.forEach { item ->
                put(
                    item.key,
                    booking.checklistItems.any { it.contains(item.labelEn, ignoreCase = true) || it.contains(item.labelHi) }
                )
            }
        }
    }
    var beforePhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var afterPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pickingAfter by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (pickingAfter) {
                if (afterPhotos.size < 4) afterPhotos = afterPhotos + uri
            } else {
                if (beforePhotos.size < 4) beforePhotos = beforePhotos + uri
            }
        }
    }

    var beforeAfterNotes by remember { mutableStateOf(booking.beforeAfterNotes) }
    var materialsUsed by remember { mutableStateOf(booking.materialsUsed) }
    var materialCostStr by remember { mutableStateOf(booking.materialCharges.takeIf { it > 0 }?.toString() ?: "") }
    var labourCostStr by remember { mutableStateOf(booking.labourCharges.takeIf { it > 0 }?.toString() ?: booking.estimatedTotal.toString()) }
    var otherCostStr by remember { mutableStateOf(booking.otherCharges.takeIf { it > 0 }?.toString() ?: "") }
    var remarks by remember { mutableStateOf(booking.technicianRemarks) }
    var signatureName by remember { mutableStateOf(booking.customerSignatureName) }
    val signatureStrokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val statusChoices = listOf("Accepted", "On The Way", "In Progress", "Completed")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(booking.bookingNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                Text(
                    text = if (lang == AppLanguage.HI) booking.serviceNameHi else booking.serviceNameEn,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }

        // Job Status Progression
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppStrings.t(lang, "Update Job Status", "कार्य स्थिति अपडेट करें"),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statusChoices) { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(AppStrings.statusLabel(BookingStatus.fromWire(st), lang)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val preview = booking.copy(status = selectedStatus)
                        WhatsAppHelper.openWhatsAppChat(
                            context,
                            booking.customerMobile,
                            if (selectedStatus == "Completed") WhatsAppHelper.buildCompletionMessage(preview, lang)
                            else WhatsAppHelper.buildTechnicianVisitUpdate(preview, lang),
                            lang,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Send WhatsApp Visit Update to Customer", "ग्राहक को व्हाट्सएप अपडेट भेजें"))
                }
            }
        }

        // Service-Specific Digital Checklist
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = AppStrings.t(lang, "Service Digital Checklist", "सेवा डिजिटल चेकलिस्ट"),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                )
                templateItems.forEach { item ->
                    val checked = checkedMap[item.key] == true
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checkedMap[item.key] = it },
                        )
                        Text(
                            text = item.label(lang),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // Before & After Photographs
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppStrings.t(lang, "Before & After Photos", "काम से पहले और बाद के फोटो"),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            pickingAfter = false
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${AppStrings.t(lang, "Before", "पहले")} (${beforePhotos.size})")
                    }
                    OutlinedButton(
                        onClick = {
                            pickingAfter = true
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${AppStrings.t(lang, "After", "बाद में")} (${afterPhotos.size})")
                    }
                }
                if (beforePhotos.isNotEmpty() || afterPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(beforePhotos + afterPhotos) { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = "Job photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = beforeAfterNotes,
                    onValueChange = { beforeAfterNotes = it },
                    label = { Text(AppStrings.t(lang, "Before/After Observation Notes", "पहले व बाद की स्थिति नोट्स")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Materials & Charges
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppStrings.t(lang, "Materials Used & Charges (₹)", "उपयोग सामग्री और शुल्क (₹)"),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                )
                OutlinedTextField(
                    value = materialsUsed,
                    onValueChange = { materialsUsed = it },
                    label = { Text(AppStrings.t(lang, "Spare Parts / Materials Used", "उपयोग किए गए पार्ट्स")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labourCostStr,
                        onValueChange = { labourCostStr = it.filter { c -> c.isDigit() } },
                        label = { Text(AppStrings.t(lang, "Labour ₹", "लेबर ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = materialCostStr,
                        onValueChange = { materialCostStr = it.filter { c -> c.isDigit() } },
                        label = { Text(AppStrings.t(lang, "Parts ₹", "सामान ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = otherCostStr,
                        onValueChange = { otherCostStr = it.filter { c -> c.isDigit() } },
                        label = { Text(AppStrings.t(lang, "Other ₹", "अन्य ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                val liveTotal = (labourCostStr.toLongOrNull() ?: 0L) +
                    (materialCostStr.toLongOrNull() ?: 0L) +
                    (otherCostStr.toLongOrNull() ?: 0L)
                Text(
                    text = "${AppStrings.t(lang, "Calculated Total:", "कुल राशि:")} ₹$liveTotal",
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary,
                )
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text(AppStrings.t(lang, "Technician Remarks", "तकनीशियन की टिप्पणी")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Customer Confirmation & Signature Pad
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppStrings.t(lang, "Customer Confirmation & Signature", "ग्राहक पुष्टि और हस्ताक्षर"),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary,
                    )
                    TextButton(
                        onClick = {
                            signatureStrokes.clear()
                            currentStroke = emptyList()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Clear", "साफ़ करें"))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(IceSurface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) {
                                        signatureStrokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (signatureStrokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = NavyPrimary,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                    if (signatureStrokes.isEmpty() && currentStroke.isEmpty()) {
                        Text(
                            text = AppStrings.t(lang, "Sign here with finger", "यहाँ उंगली से हस्ताक्षर करें"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
                OutlinedTextField(
                    value = signatureName,
                    onValueChange = { signatureName = it },
                    label = { Text(AppStrings.t(lang, "Customer Confirmation Name", "ग्राहक पुष्टि नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Button(
            onClick = {
                val checkedLabels = templateItems
                    .filter { checkedMap[it.key] == true }
                    .map { it.labelEn }
                val photoSummary = buildString {
                    if (beforePhotos.isNotEmpty()) append("Before(${beforePhotos.size}) ")
                    if (afterPhotos.isNotEmpty()) append("After(${afterPhotos.size}) ")
                    append(beforeAfterNotes)
                }.trim()
                val sigSuffix = if (signatureStrokes.isNotEmpty() && signatureName.isBlank()) {
                    "${booking.customerName} (Signed)"
                } else if (signatureStrokes.isNotEmpty()) {
                    "$signatureName (Signed)"
                } else {
                    signatureName
                }
                onSave(
                    selectedStatus,
                    checkedLabels,
                    photoSummary,
                    materialsUsed,
                    materialCostStr.toLongOrNull() ?: 0L,
                    labourCostStr.toLongOrNull() ?: 0L,
                    otherCostStr.toLongOrNull() ?: 0L,
                    remarks,
                    sigSuffix,
                )
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("save_tech_job_button"),
        ) {
            Text(AppStrings.t(lang, "Save Job Progress & Checklist", "कार्य प्रगति और चेकलिस्ट सहेजें"))
        }
    }
}

@Composable
fun TechnicianAttendanceAndHistoryTab(
    lang: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    userProfile: UserProfile?,
    onMarkAttendance: (techName: String, status: String, notes: String) -> Unit,
) {
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Attendance & Completed History", "उपस्थिति और पूर्ण कार्य इतिहास"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        // Daily Check-in Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppStrings.t(lang, "Mark Today's Attendance", "आज की उपस्थिति दर्ज करें"),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary,
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(AppStrings.t(lang, "Area / Shift Note", "क्षेत्र / शिफ्ट नोट")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Present", "Half Day", "Leave").forEach { status ->
                            Button(
                                onClick = {
                                    onMarkAttendance(
                                        userProfile?.displayName ?: "Technician",
                                        status,
                                        notes.ifBlank { "Nawada Duty" },
                                    )
                                    notes = ""
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text(status, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = AppStrings.t(lang, "Attendance Records", "उपस्थिति रिकॉर्ड"),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (attendanceState is UiState.Success) {
            if (attendanceState.data.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Outlined.EventAvailable,
                        AppStrings.t(lang, "No attendance entries", "कोई उपस्थिति दर्ज नहीं"),
                        AppStrings.t(lang, "Tap Present above to check in.", "चेक-इन करने के लिए ऊपर Present दबाएं।"),
                    )
                }
            } else {
                items(attendanceState.data, key = { it.id }) { att ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("${att.date} • ${att.checkInTime}", style = MaterialTheme.typography.titleSmall)
                                Text("${att.technicianName} (${att.notes})", style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (att.status == "Present") EmeraldSoft else AmberSoft,
                            ) {
                                Text(
                                    text = att.status,
                                    color = if (att.status == "Present") EmeraldSuccess else AmberWarning,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = AppStrings.t(lang, "Previous Completed Jobs", "पिछले पूर्ण कार्य"),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (bookingsState is UiState.Success) {
            val completed = bookingsState.data.filter {
                it.statusEnum == BookingStatus.COMPLETED || it.statusEnum == BookingStatus.VERIFIED
            }
            if (completed.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Outlined.History,
                        AppStrings.t(lang, "No completed jobs yet", "अभी कोई पूर्ण कार्य नहीं"),
                        AppStrings.t(lang, "Completed & verified services will appear here.", "पूर्ण और सत्यापित कार्य यहाँ दिखेंगे।"),
                    )
                }
            } else {
                items(completed, key = { it.id }) { job ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.bookingNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                                StatusBadge(status = job.statusEnum, lang = lang)
                            }
                            Text(if (lang == AppLanguage.HI) job.serviceNameHi else job.serviceNameEn, style = MaterialTheme.typography.titleSmall)
                            Text("${job.customerName} • ₹${job.computedTotal}", style = MaterialTheme.typography.bodySmall)
                            if (job.customerSignatureName.isNotBlank()) {
                                Text(
                                    "${AppStrings.t(lang, "Signed by:", "हस्ताक्षर:")} ${job.customerSignatureName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
