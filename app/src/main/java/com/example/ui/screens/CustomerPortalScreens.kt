package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PdfInvoiceGenerator
import com.example.util.WhatsAppHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CustomerServicesTab(
    lang: AppLanguage,
    servicesState: UiState<List<ServiceItem>>,
    userProfile: UserProfile?,
    isBusy: Boolean,
    onBookService: (
        customerName: String,
        customerMobile: String,
        address: String,
        landmark: String,
        service: ServiceItem,
        preferredDate: String,
        preferredTime: String,
        problemDescription: String,
        photoNotes: List<String>,
        onSuccess: () -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    var selectedService by remember { mutableStateOf<ServiceItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val activeService = selectedService
    if (activeService != null) {
        BackHandler { selectedService = null }
        ServiceDetailAndBookingView(
            service = activeService,
            lang = lang,
            userProfile = userProfile,
            isBusy = isBusy,
            onBack = { selectedService = null },
            onSubmitBooking = { name, mobile, addr, land, date, time, desc, photos ->
                onBookService(name, mobile, addr, land, activeService, date, time, desc, photos) {
                    selectedService = null
                }
            },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Corporate Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavyPrimary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(NavyDeep, NavyPrimary, Color(0xFF194B8E))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SkyAccent.copy(alpha = 0.25f),
                            ) {
                                Text(
                                    text = AppStrings.locationLabel.get(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = AppStrings.tagline.get(lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF9CD1FF),
                            )
                        }
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Trusted Home Repairs & Appliance Care",
                                "नवादा में विश्वसनीय होम रिपेयर और उपकरण सेवाएं"
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "11 verified categories • Admin-approved visits • Transparent ₹ pricing",
                                "11 सेवा श्रेणियां • एडमिन सत्यापित विज़िट • पारदर्शी ₹ शुल्क"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                WhatsAppHelper.openWhatsAppChat(
                                    context = context,
                                    phoneNumber = WhatsAppHelper.COMPANY_WHATSAPP_NUMBER,
                                    message = WhatsAppHelper.buildSupportMessage(
                                        userProfile?.displayName ?: "Customer",
                                        lang,
                                    ),
                                    lang = lang,
                                )
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("customer_whatsapp_support"),
                        ) {
                            Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                AppStrings.t(
                                    lang,
                                    "Contact on WhatsApp",
                                    "व्हाट्सएप पर संपर्क करें"
                                )
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        AppStrings.t(
                            lang,
                            "Search AC, RO, Geyser, Plumbing, CCTV...",
                            "एसी, आरओ, गीजर, प्लंबिंग, सीसीटीवी खोजें..."
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_search_input"),
            )
        }

        item {
            Text(
                text = AppStrings.t(lang, "All 11 Home Services", "सभी 11 घरेलू सेवाएं"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when (servicesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ErrorOutline,
                        title = AppStrings.t(lang, "Unable to load services", "सेवाएं लोड करने में समस्या"),
                        subtitle = servicesState.message,
                    )
                }
            }
            is UiState.Success -> {
                val filtered = servicesState.data.filter { svc ->
                    searchQuery.isBlank() ||
                        svc.nameEn.contains(searchQuery, ignoreCase = true) ||
                        svc.nameHi.contains(searchQuery, ignoreCase = true) ||
                        svc.descriptionEn.contains(searchQuery, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.SearchOff,
                            title = AppStrings.t(lang, "No matching services", "कोई सेवा नहीं मिली"),
                            subtitle = AppStrings.t(lang, "Try another keyword.", "कृपया दूसरा शब्द खोजें।"),
                        )
                    }
                } else {
                    items(filtered, key = { it.id.ifBlank { it.categoryKey } }) { service ->
                        ServiceCatalogCard(
                            service = service,
                            lang = lang,
                            onClick = { selectedService = service },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCatalogCard(
    service: ServiceItem,
    lang: AppLanguage,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = service.available, onClick = onClick)
            .testTag("service_card_${service.categoryKey}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (service.available) SkySoft else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = serviceIconFor(service.categoryKey),
                    contentDescription = null,
                    tint = if (service.available) NavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (lang == AppLanguage.HI) service.nameHi else service.nameEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (lang == AppLanguage.HI) service.descriptionHi else service.descriptionEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = AppStrings.t(lang, "Starts ₹${service.basePrice}", "शुरुआत ₹${service.basePrice}"),
                        style = MaterialTheme.typography.labelLarge,
                        color = NavyPrimary,
                    )
                    Text(
                        text = "• ${AppStrings.t(lang, "Visit ₹${service.inspectionCharge}", "विज़िट ₹${service.inspectionCharge}")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!service.available) {
                        Text(
                            text = AppStrings.t(lang, "Unavailable", "अनुपलब्ध"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonError,
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = AppStrings.t(lang, "View service", "सेवा देखें"),
                tint = SkyAccent,
            )
        }
    }
}

@Composable
private fun ServiceDetailAndBookingView(
    service: ServiceItem,
    lang: AppLanguage,
    userProfile: UserProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitBooking: (
        name: String,
        mobile: String,
        address: String,
        landmark: String,
        date: String,
        time: String,
        desc: String,
        photos: List<String>,
    ) -> Unit,
) {
    val context = LocalContext.current
    var name by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var mobile by remember(userProfile) { mutableStateOf(userProfile?.mobile ?: "") }
    var address by remember(userProfile) { mutableStateOf(userProfile?.address?.ifBlank { "Nawada, Bihar" } ?: "Nawada, Bihar") }
    var landmark by remember(userProfile) { mutableStateOf(userProfile?.landmark ?: "") }

    val dateOptions = remember {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        (0..4).map { offset ->
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.time.let { fmt.format(it) }
        }
    }
    val timeSlots = remember {
        listOf(
            "09:00 AM - 11:00 AM",
            "11:00 AM - 01:00 PM",
            "02:00 PM - 04:00 PM",
            "04:00 PM - 06:00 PM",
        )
    }

    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var selectedTime by remember { mutableStateOf(timeSlots.first()) }
    var problemDesc by remember { mutableStateOf("") }
    var pickedPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && pickedPhotoUris.size < 5) {
            pickedPhotoUris = pickedPhotoUris + uri
        }
    }

    val checklistPreview = remember(service) {
        ServiceCatalogDefaults.checklistForService(service.id, service.nameEn)
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("service_detail_back")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (lang == AppLanguage.HI) service.nameHi else service.nameEn,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        // Service Summary Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SkySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = serviceIconFor(service.categoryKey),
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t(lang, "Service Price: ₹${service.basePrice}", "सेवा शुल्क: ₹${service.basePrice}"),
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = AppStrings.t(
                                lang,
                                "Inspection: ₹${service.inspectionCharge} • Est. ${service.estimatedMinutes} mins",
                                "जांच शुल्क: ₹${service.inspectionCharge} • अनुमानित ${service.estimatedMinutes} मिनट"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = if (lang == AppLanguage.HI) service.descriptionHi else service.descriptionEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = AppStrings.t(lang, "Technician Digital Checklist Included:", "तकनीशियन डिजिटल चेकलिस्ट शामिल:"),
                    style = MaterialTheme.typography.labelLarge,
                    color = NavyPrimary,
                )
                checklistPreview.take(4).forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        Text(item.label(lang), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Booking Form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = AppStrings.t(lang, "Book Home Visit", "होम विज़िट बुक करें"),
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(AppStrings.t(lang, "Full Name *", "पूरा नाम *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_name_input"),
                )

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text(AppStrings.t(lang, "Mobile Number (10 digits) *", "मोबाइल नंबर (10 अंक) *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_mobile_input"),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(AppStrings.t(lang, "Complete Address (Nawada, Bihar) *", "पूरा पता (नवादा, बिहार) *")) },
                    modifier = Modifier.fillMaxWidth().testTag("booking_address_input"),
                )

                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text(AppStrings.t(lang, "Nearby Landmark", "नज़दीकी लैंडमार्क")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_landmark_input"),
                )

                Text(
                    text = AppStrings.t(lang, "Select Service Date", "सेवा की तिथि चुनें"),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dateOptions) { date ->
                        FilterChip(
                            selected = selectedDate == date,
                            onClick = { selectedDate = date },
                            label = { Text(date) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Text(
                    text = AppStrings.t(lang, "Preferred Time Slot", "पसंदीदा समय"),
                    style = MaterialTheme.typography.labelLarge,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(timeSlots) { slot ->
                        FilterChip(
                            selected = selectedTime == slot,
                            onClick = { selectedTime = slot },
                            label = { Text(slot) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = problemDesc,
                    onValueChange = { problemDesc = it },
                    label = { Text(AppStrings.t(lang, "Describe the Problem *", "समस्या का विवरण लिखें *")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("booking_problem_input"),
                )

                // Zero-Permission Android Photo Picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("booking_add_photo_btn"),
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(AppStrings.t(lang, "Add Problem Photo", "समस्या की फोटो जोड़ें"))
                    }
                    Text(
                        text = "${pickedPhotoUris.size}/5",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (pickedPhotoUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pickedPhotoUris) { uri ->
                            Box {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected problem photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                IconButton(
                                    onClick = { pickedPhotoUris = pickedPhotoUris - uri },
                                    modifier = Modifier.align(Alignment.TopEnd),
                                ) {
                                    Icon(Icons.Outlined.Cancel, contentDescription = "Remove photo", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        color = CrimsonError,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(
                    onClick = {
                        when {
                            name.trim().isEmpty() -> validationError = AppStrings.t(lang, "Please enter your name.", "कृपया अपना नाम दर्ज करें।")
                            mobile.trim().length < 10 -> validationError = AppStrings.t(lang, "Please enter a valid 10-digit mobile number.", "कृपया 10 अंकों का मोबाइल नंबर दर्ज करें।")
                            address.trim().length < 5 -> validationError = AppStrings.t(lang, "Please enter your full address in Nawada.", "कृपया नवादा का पूरा पता दर्ज करें।")
                            problemDesc.trim().isEmpty() -> validationError = AppStrings.t(lang, "Please describe the appliance/repair issue.", "कृपया समस्या का विवरण लिखें।")
                            else -> {
                                validationError = null
                                val notes = pickedPhotoUris.mapIndexed { idx, uri ->
                                    "Photo ${idx + 1}: ${uri.lastPathSegment ?: "Image"}"
                                }
                                onSubmitBooking(
                                    name, mobile, address, landmark,
                                    selectedDate, selectedTime, problemDesc, notes
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("submit_booking_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        AppStrings.t(
                            lang,
                            "Submit Booking (Admin Approval Required)",
                            "बुकिंग सबमिट करें (एडमिन स्वीकृति आवश्यक)"
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        WhatsAppHelper.openWhatsAppChat(
                            context,
                            WhatsAppHelper.COMPANY_WHATSAPP_NUMBER,
                            AppStrings.t(
                                lang,
                                "Hi First Fix, I have a question about ${service.nameEn} (₹${service.basePrice}).",
                                "नमस्ते First Fix, मुझे ${service.nameHi} (₹${service.basePrice}) के बारे में जानकारी चाहिए।"
                            ),
                            lang,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Ask on WhatsApp Before Booking", "बुकिंग से पहले व्हाट्सएप पर पूछें"))
                }
            }
        }
    }
}

@Composable
fun CustomerBookingsTab(
    lang: AppLanguage,
    bookingsState: UiState<List<Booking>>,
    userProfile: UserProfile?,
    onCancelPending: (String) -> Unit,
    onSubmitReview: (customerName: String, booking: Booking, rating: Long, comment: String) -> Unit,
) {
    val context = LocalContext.current
    var reviewTarget by remember { mutableStateOf<Booking?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "My Service Bookings", "मेरी सेवा बुकिंग"),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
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
                if (bookingsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.EventNote,
                            title = AppStrings.t(lang, "No bookings yet", "अभी तक कोई बुकिंग नहीं"),
                            subtitle = AppStrings.t(
                                lang,
                                "Choose any service from the Services tab to schedule a home visit in Nawada.",
                                "नवादा में होम विज़िट बुक करने के लिए 'सेवाएं' टैब से कोई सेवा चुनें।"
                            ),
                        )
                    }
                } else {
                    items(bookingsState.data, key = { it.id }) { booking ->
                        CustomerBookingCard(
                            booking = booking,
                            lang = lang,
                            onCancel = { onCancelPending(booking.id) },
                            onWhatsAppCompany = {
                                WhatsAppHelper.openWhatsAppChat(
                                    context,
                                    WhatsAppHelper.COMPANY_WHATSAPP_NUMBER,
                                    WhatsAppHelper.buildNewBookingAlert(booking, lang),
                                    lang,
                                )
                            },
                            onCallTech = { WhatsAppHelper.dialNumber(context, booking.technicianMobile, lang) },
                            onReview = { reviewTarget = booking },
                        )
                    }
                }
            }
        }
    }

    reviewTarget?.let { target ->
        ReviewDialog(
            booking = target,
            lang = lang,
            onDismiss = { reviewTarget = null },
            onSubmit = { rating, comment ->
                onSubmitReview(userProfile?.displayName ?: target.customerName, target, rating, comment)
                reviewTarget = null
            },
        )
    }
}

@Composable
private fun CustomerBookingCard(
    booking: Booking,
    lang: AppLanguage,
    onCancel: () -> Unit,
    onWhatsAppCompany: () -> Unit,
    onCallTech: () -> Unit,
    onReview: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("customer_booking_${booking.bookingNumber}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.bookingNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyAccent,
                    )
                    Text(
                        text = if (lang == AppLanguage.HI) booking.serviceNameHi else booking.serviceNameEn,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                StatusBadge(status = booking.statusEnum, lang = lang)
            }

            if (booking.demoRecord) {
                Text(
                    text = "[DEMO RECORD]",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarning,
                )
            }

            BookingWorkflowStepper(status = booking.statusEnum, lang = lang)

            Text(
                text = "${booking.preferredDate} • ${booking.preferredTime}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${booking.address} (${booking.landmark})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = booking.problemDescription,
                style = MaterialTheme.typography.bodyMedium,
            )

            if (booking.technicianName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkySoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.t(lang, "Assigned Technician", "नियुक्त तकनीशियन"),
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyPrimary,
                            )
                            Text(
                                text = "${booking.technicianName} • ${booking.technicianMobile}",
                                style = MaterialTheme.typography.titleSmall,
                                color = NavyPrimary,
                            )
                        }
                        if (booking.technicianMobile.isNotBlank()) {
                            IconButton(onClick = onCallTech) {
                                Icon(Icons.Outlined.Call, contentDescription = "Call Technician", tint = NavyPrimary)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onWhatsAppCompany,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(AppStrings.t(lang, "WhatsApp", "व्हाट्सएप"), maxLines = 1)
                }

                if (booking.statusEnum == BookingStatus.PENDING) {
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Cancel", "रद्द करें"), maxLines = 1)
                    }
                }

                if (booking.statusEnum == BookingStatus.COMPLETED || booking.statusEnum == BookingStatus.VERIFIED) {
                    Button(
                        onClick = onReview,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.t(lang, "Rate", "रेटिंग दें"), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewDialog(
    booking: Booking,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (Long, String) -> Unit,
) {
    var rating by remember { mutableLongStateOf(5L) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppStrings.t(lang, "Rate Service & Technician", "सेवा की रेटिंग दें")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(booking.bookingNumber, style = MaterialTheme.typography.labelMedium, color = SkyAccent)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1L..5L).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) AmberWarning else MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(AppStrings.t(lang, "Your feedback", "आपका अनुभव")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(rating, comment.ifBlank { "Good service" }) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(AppStrings.t(lang, "Submit Review", "सबमिट करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
            }
        },
    )
}

@Composable
fun CustomerBillingAndSupportTab(
    lang: AppLanguage,
    invoicesState: UiState<List<Invoice>>,
    complaintsState: UiState<List<Complaint>>,
    userProfile: UserProfile?,
    onSubmitComplaint: (customerName: String, bookingId: String, subject: String, description: String) -> Unit,
    onFeedbackToast: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showComplaintDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Invoices & Payments", "चालान और भुगतान"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        when (invoicesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(Icons.Outlined.ErrorOutline, "Error", invoicesState.message)
            }
            is UiState.Success -> {
                if (invoicesState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = AppStrings.t(lang, "No invoices yet", "अभी कोई चालान नहीं"),
                            subtitle = AppStrings.t(
                                lang,
                                "PDF invoices appear here once your service is completed and verified by Admin.",
                                "कार्य पूर्ण और एडमिन द्वारा सत्यापित होने पर पीडीएफ चालान यहाँ दिखाई देंगे।"
                            ),
                        )
                    }
                } else {
                    items(invoicesState.data, key = { it.id }) { inv ->
                        InvoiceSummaryCard(
                            invoice = inv,
                            lang = lang,
                            onDownloadPdf = {
                                PdfInvoiceGenerator.generateAndOpenInvoice(context, inv)
                                    .onSuccess {
                                        onFeedbackToast(
                                            AppStrings.t(lang, "PDF generated: ${it.name}", "पीडीएफ तैयार: ${it.name}"),
                                            false,
                                        )
                                    }
                                    .onFailure {
                                        onFeedbackToast(it.localizedMessage ?: "PDF failed", true)
                                    }
                            },
                            onSharePdf = {
                                PdfInvoiceGenerator.generateAndShareInvoice(context, inv)
                                    .onFailure { onFeedbackToast(it.localizedMessage ?: "Share failed", true) }
                            },
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = AppStrings.t(lang, "Complaints & Support", "शिकायत और सहायता"),
                    style = MaterialTheme.typography.titleLarge,
                )
                FilledTonalButton(
                    onClick = { showComplaintDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("new_complaint_button"),
                ) {
                    Icon(Icons.Outlined.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Raise Ticket", "शिकायत दर्ज करें"))
                }
            }
        }

        if (complaintsState is UiState.Success) {
            if (complaintsState.data.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SupportAgent,
                        title = AppStrings.t(lang, "No active complaints", "कोई सक्रिय शिकायत नहीं"),
                        subtitle = AppStrings.t(
                            lang,
                            "Need help? Raise a support ticket or chat with us on WhatsApp.",
                            "मदद चाहिए? टिकट दर्ज करें या व्हाट्सएप पर संपर्क करें।"
                        ),
                    )
                }
            } else {
                items(complaintsState.data, key = { it.id }) { comp ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(comp.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(comp.status, style = MaterialTheme.typography.labelMedium, color = SkyAccent)
                            }
                            Text(comp.description, style = MaterialTheme.typography.bodySmall)
                            if (comp.adminResponse.isNotBlank()) {
                                Text(
                                    text = "${AppStrings.t(lang, "Admin Reply:", "एडमिन उत्तर:")} ${comp.adminResponse}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComplaintDialog) {
        var subject by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = { Text(AppStrings.t(lang, "Submit Complaint", "शिकायत दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(AppStrings.t(lang, "Subject *", "विषय *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(AppStrings.t(lang, "Issue details *", "समस्या का विवरण *")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isNotBlank() && desc.isNotBlank()) {
                            onSubmitComplaint(userProfile?.displayName ?: "Customer", "", subject, desc)
                            showComplaintDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(lang, "Submit", "सबमिट करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showComplaintDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(AppStrings.t(lang, "Cancel", "रद्द करें"))
                }
            },
        )
    }
}

@Composable
fun InvoiceSummaryCard(
    invoice: Invoice,
    lang: AppLanguage,
    onDownloadPdf: () -> Unit,
    onSharePdf: () -> Unit,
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
                Column {
                    Text(invoice.invoiceNumber, style = MaterialTheme.typography.labelSmall, color = SkyAccent)
                    Text(invoice.serviceName, style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when (invoice.paymentStatus) {
                        "Paid" -> EmeraldSoft
                        "Partial" -> AmberSoft
                        else -> CrimsonSoft
                    },
                ) {
                    Text(
                        text = AppStrings.paymentStatusLabel(invoice.paymentStatus, lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = when (invoice.paymentStatus) {
                            "Paid" -> EmeraldSuccess
                            "Partial" -> AmberWarning
                            else -> CrimsonError
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${AppStrings.t(lang, "Total:", "कुल:")} ₹${invoice.totalAmount}", style = MaterialTheme.typography.titleSmall)
                Text("${AppStrings.t(lang, "Paid:", "प्राप्त:")} ₹${invoice.amountReceived}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                Text("${AppStrings.t(lang, "Pending:", "शेष:")} ₹${invoice.pendingAmount}", style = MaterialTheme.typography.bodySmall, color = if (invoice.pendingAmount > 0) CrimsonError else EmeraldSuccess)
            }

            Text(
                text = "${AppStrings.t(lang, "Date:", "तिथि:")} ${invoice.invoiceDate} • ${AppStrings.t(lang, "Method:", "माध्यम:")} ${invoice.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onDownloadPdf,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Open PDF", "पीडीएफ खोलें"))
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Share PDF", "साझा करें"))
                }
            }
        }
    }
}

@Composable
fun ProfileAndRoleScreen(
    lang: AppLanguage,
    userProfile: UserProfile?,
    isAdmin: Boolean,
    activePortal: PortalRole,
    isBusy: Boolean,
    onSaveProfile: (name: String, mobile: String, address: String, landmark: String) -> Unit,
    onToggleLanguage: () -> Unit,
    onSwitchPortal: (PortalRole) -> Unit,
    onSignOut: () -> Unit,
) {
    var name by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var mobile by remember(userProfile) { mutableStateOf(userProfile?.mobile ?: "") }
    var address by remember(userProfile) { mutableStateOf(userProfile?.address ?: "Nawada, Bihar") }
    var landmark by remember(userProfile) { mutableStateOf(userProfile?.landmark ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = AppStrings.t(lang, "Profile & Portal Settings", "प्रोफ़ाइल और पोर्टल सेटिंग्स"),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        // Portal Switcher Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppStrings.t(lang, "Role Workspace", "उपयोगकर्ता भूमिका चुनें"),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary,
                    )
                    if (!isAdmin) {
                        Text(
                            text = AppStrings.t(
                                lang,
                                "You are signed in as a Customer. Technician & Admin portals open in clearly-labelled [DEMO] Preview mode for testing.",
                                "आप ग्राहक के रूप में लॉग इन हैं। तकनीशियन और एडमिन पोर्टल परीक्षण के लिए [DEMO] पूर्वावलोकन मोड में खुलेंगे।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PortalRole.entries.forEach { role ->
                            val selected = activePortal == role
                            FilterChip(
                                selected = selected,
                                onClick = { onSwitchPortal(role) },
                                label = { Text(if (lang == AppLanguage.HI) role.labelHi else role.labelEn) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        }

        // Profile Details Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppStrings.t(lang, "Customer Registration Details", "ग्राहक विवरण"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(AppStrings.t(lang, "Full Name", "पूरा नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text(AppStrings.t(lang, "Mobile Number", "मोबाइल नंबर")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(AppStrings.t(lang, "Address (Nawada, Bihar)", "पता (नवादा, बिहार)")) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text(AppStrings.t(lang, "Landmark", "लैंडमार्क")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSaveProfile(name, mobile, address, landmark) },
                        enabled = !isBusy && name.isNotBlank() && mobile.length >= 10,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(AppStrings.t(lang, "Save Profile", "प्रोफ़ाइल सहेजें"))
                    }
                }
            }
        }

        // Language & Sign Out
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (lang == AppLanguage.EN) "हिन्दी में बदलें" else "Switch to English")
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.t(lang, "Sign Out", "साइन आउट"))
                }
            }
        }
    }
}
