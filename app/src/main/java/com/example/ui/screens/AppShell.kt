package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.NotificationItem
import com.example.model.PortalRole
import com.example.model.UiState
import com.example.ui.auth.signOut
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyAccent
import com.example.viewmodel.MainViewModel

private data class NavTabItem(
    val key: String,
    val labelEn: String,
    val labelHi: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstFixAppShell(
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val lang by viewModel.language.collectAsStateWithLifecycle()
    val activePortal by viewModel.activePortal.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isTechnician by viewModel.isTechnician.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    val servicesState by viewModel.servicesState.collectAsStateWithLifecycle()
    val customerBookingsState by viewModel.customerBookingsState.collectAsStateWithLifecycle()
    val customerInvoicesState by viewModel.customerInvoicesState.collectAsStateWithLifecycle()
    val technicianBookingsState by viewModel.technicianBookingsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val techniciansState by viewModel.techniciansState.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookingsState.collectAsStateWithLifecycle()
    val adminInvoicesState by viewModel.adminInvoicesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()

    var selectedTabIndex by remember(activePortal) { mutableIntStateOf(0) }
    var showRoleMenu by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val item = feedback
        if (item != null) {
            snackbarHostState.showSnackbar(item.first)
            viewModel.clearFeedback()
        }
    }

    val tabs = remember(activePortal) {
        when (activePortal) {
            PortalRole.CUSTOMER -> listOf(
                NavTabItem("services", "Services", "सेवाएं", Icons.Outlined.HomeRepairService),
                NavTabItem("bookings", "Bookings", "बुकिंग", Icons.Outlined.EventNote),
                NavTabItem("billing", "Bills & Help", "बिल व मदद", Icons.Outlined.ReceiptLong),
                NavTabItem("profile", "Profile", "प्रोफ़ाइल", Icons.Outlined.Person),
            )
            PortalRole.TECHNICIAN -> listOf(
                NavTabItem("jobs", "Jobs", "कार्य", Icons.Outlined.Engineering),
                NavTabItem("attendance", "Attendance", "उपस्थिति", Icons.Outlined.EventAvailable),
                NavTabItem("profile", "Portal", "पोर्टल", Icons.Outlined.SwitchAccount),
            )
            PortalRole.ADMIN -> listOf(
                NavTabItem("overview", "Overview", "डैशबोर्ड", Icons.Outlined.Dashboard),
                NavTabItem("dispatch", "Bookings", "बुकिंग", Icons.Outlined.AssignmentTurnedIn),
                NavTabItem("catalog", "Staff", "स्टाफ", Icons.Outlined.Build),
                NavTabItem("finance", "Finance", "वित्त", Icons.Outlined.AccountBalanceWallet),
                NavTabItem("profile", "Portal", "पोर्टल", Icons.Outlined.SwitchAccount),
            )
        }
    }
    val safeTabIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyPrimary,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.firstfix_logo),
                                contentDescription = "First Fix Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                            Column {
                                Text(
                                    text = "FIRST FIX",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${if (lang == AppLanguage.HI) activePortal.labelHi else activePortal.labelEn} • Nawada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9CD1FF),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showRoleMenu = true },
                                modifier = Modifier.testTag("role_switcher_button"),
                            ) {
                                Icon(Icons.Outlined.SwitchAccount, contentDescription = "Switch Role")
                            }
                            DropdownMenu(
                                expanded = showRoleMenu,
                                onDismissRequest = { showRoleMenu = false },
                            ) {
                                PortalRole.entries.forEach { role ->
                                    DropdownMenuItem(
                                        text = {
                                            val isDemoItem = !isAdmin && (role == PortalRole.ADMIN || (role == PortalRole.TECHNICIAN && !isTechnician))
                                            Text(
                                                "${if (lang == AppLanguage.HI) role.labelHi else role.labelEn}" +
                                                    if (isDemoItem) " (Demo/Portal)" else ""
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (role) {
                                                    PortalRole.CUSTOMER -> Icons.Outlined.Person
                                                    PortalRole.TECHNICIAN -> Icons.Outlined.Engineering
                                                    PortalRole.ADMIN -> Icons.Outlined.AdminPanelSettings
                                                },
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            viewModel.switchPortal(role)
                                            showRoleMenu = false
                                        },
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("notifications_button"),
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }

                        IconButton(
                            onClick = { viewModel.toggleLanguage() },
                            modifier = Modifier.testTag("app_language_toggle"),
                        ) {
                            Text(
                                text = if (lang == AppLanguage.EN) "हि" else "EN",
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyAccent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = safeTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                                label = {
                                    Text(
                                        text = if (lang == AppLanguage.HI) tab.labelHi else tab.labelEn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.key}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = safeTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.labelEn) },
                                label = {
                                    Text(
                                        text = if (lang == AppLanguage.HI) tab.labelHi else tab.labelEn,
                                        maxLines = 1,
                                    )
                                },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val activeKey = tabs[safeTabIndex].key
                    when (activePortal) {
                        PortalRole.CUSTOMER -> when (activeKey) {
                            "services" -> CustomerServicesTab(
                                lang = lang,
                                servicesState = servicesState,
                                userProfile = userProfile,
                                isBusy = isBusy,
                                onBookService = { name, mobile, addr, land, svc, date, time, desc, photos, onOk ->
                                    viewModel.bookService(name, mobile, addr, land, svc, date, time, desc, photos) {
                                        onOk()
                                        selectedTabIndex = 1
                                    }
                                },
                            )
                            "bookings" -> CustomerBookingsTab(
                                lang = lang,
                                bookingsState = customerBookingsState,
                                userProfile = userProfile,
                                onCancelPending = { viewModel.cancelBooking(it) },
                                onSubmitReview = { cName, bk, rating, comment ->
                                    viewModel.submitReview(cName, bk, rating, comment)
                                },
                            )
                            "billing" -> CustomerBillingAndSupportTab(
                                lang = lang,
                                invoicesState = customerInvoicesState,
                                complaintsState = complaintsState,
                                userProfile = userProfile,
                                onSubmitComplaint = { cName, bkId, subj, desc ->
                                    viewModel.submitComplaint(cName, bkId, subj, desc)
                                },
                                onFeedbackToast = { msg, err -> viewModel.showInfo(msg, err) },
                            )
                            else -> ProfileAndRoleScreen(
                                lang = lang,
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                activePortal = activePortal,
                                isBusy = isBusy,
                                onSaveProfile = { n, m, a, l -> viewModel.saveProfile(n, m, a, l) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onSwitchPortal = { viewModel.switchPortal(it) },
                                onSignOut = { signOut(CredentialManager.create(context), scope) },
                            )
                        }

                        PortalRole.TECHNICIAN -> when (activeKey) {
                            "jobs" -> TechnicianJobsTab(
                                lang = lang,
                                bookingsState = technicianBookingsState,
                                isAdmin = isAdmin || isTechnician,
                                isBusy = isBusy,
                                onUpdateJob = { bk, st, chk, notes, mat, matC, labC, othC, rem, sig ->
                                    viewModel.updateTechnicianJob(bk, st, chk, notes, mat, matC, labC, othC, rem, sig)
                                },
                            )
                            "attendance" -> TechnicianAttendanceAndHistoryTab(
                                lang = lang,
                                bookingsState = technicianBookingsState,
                                attendanceState = attendanceState,
                                userProfile = userProfile,
                                onMarkAttendance = { name, st, notes ->
                                    viewModel.markAttendance(name, st, notes)
                                },
                            )
                            else -> ProfileAndRoleScreen(
                                lang = lang,
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                activePortal = activePortal,
                                isBusy = isBusy,
                                onSaveProfile = { n, m, a, l -> viewModel.saveProfile(n, m, a, l) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onSwitchPortal = { viewModel.switchPortal(it) },
                                onSignOut = { signOut(CredentialManager.create(context), scope) },
                            )
                        }

                        PortalRole.ADMIN -> when (activeKey) {
                            "overview" -> AdminOverviewTab(
                                lang = lang,
                                isAdmin = isAdmin,
                                bookingsState = adminBookingsState,
                                techniciansState = techniciansState,
                                usersState = adminUsersState,
                                invoicesState = adminInvoicesState,
                                expensesState = expensesState,
                                isBusy = isBusy,
                                onSeedDemoData = { viewModel.seedDemoData() },
                            )
                            "dispatch" -> AdminBookingsAndDispatchTab(
                                lang = lang,
                                bookingsState = adminBookingsState,
                                techniciansState = techniciansState,
                                onApproveOrReject = { bk, ok -> viewModel.adminApproveOrReject(bk, ok) },
                                onAssignTechnician = { bk, tech -> viewModel.adminAssignTechnician(bk, tech) },
                                onVerifyAndGenerateInvoice = { bk -> viewModel.adminVerifyAndGenerateInvoice(bk) },
                            )
                            "catalog" -> AdminCatalogAndStaffTab(
                                lang = lang,
                                servicesState = servicesState,
                                techniciansState = techniciansState,
                                attendanceState = attendanceState,
                                usersState = adminUsersState,
                                onUpdateService = { viewModel.adminUpdateService(it) },
                                onAddTechnician = { uid, n, m, s, a -> viewModel.adminAddTechnician(uid, n, m, s, a) },
                            )
                            "finance" -> AdminFinanceAndFeedbackTab(
                                lang = lang,
                                invoicesState = adminInvoicesState,
                                expensesState = expensesState,
                                complaintsState = complaintsState,
                                reviewsState = reviewsState,
                                onRecordVerifiedPayment = { inv, amt, m, ref, notes ->
                                    viewModel.adminRecordPayment(inv, amt, m, ref, notes)
                                },
                                onAddExpense = { t, c, a, n -> viewModel.adminAddExpense(t, c, a, n) },
                                onResolveComplaint = { id, st, resp -> viewModel.adminResolveComplaint(id, st, resp) },
                                onToast = { msg, err -> viewModel.showInfo(msg, err) },
                            )
                            else -> ProfileAndRoleScreen(
                                lang = lang,
                                userProfile = userProfile,
                                isAdmin = isAdmin,
                                activePortal = activePortal,
                                isBusy = isBusy,
                                onSaveProfile = { n, m, a, l -> viewModel.saveProfile(n, m, a, l) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onSwitchPortal = { viewModel.switchPortal(it) },
                                onSignOut = { signOut(CredentialManager.create(context), scope) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsDialog(
            lang = lang,
            state = notificationsState,
            onDismiss = { showNotificationsSheet = false },
        )
    }
}

@Composable
private fun NotificationsDialog(
    lang: AppLanguage,
    state: UiState<List<NotificationItem>>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppStrings.t(lang, "Notifications & Alerts", "सूचनाएं और अलर्ट")) },
        text = {
            val items = (state as? UiState.Success)?.data ?: emptyList()
            if (items.isEmpty()) {
                Text(AppStrings.t(lang, "No alerts yet.", "अभी कोई सूचना नहीं है।"))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items.take(15), key = { it.id }) { notif ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    text = if (lang == AppLanguage.HI) notif.titleHi else notif.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (lang == AppLanguage.HI) notif.messageHi else notif.messageEn,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(AppStrings.t(lang, "Close", "बंद करें"))
            }
        },
    )
}
