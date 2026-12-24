package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SkySoft

@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showInstallDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Yield past initial window SurfaceSyncGroup before querying Google Credential Provider.
        withFrameNanos { }
        delay(700L)
        val credentialManager = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyPrimary, Color(0xFF143E78))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Location + Bilingual Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = SkyAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = AppStrings.locationLabel.get(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onToggleLanguage,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_language_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = "Switch Language",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (language == AppLanguage.EN) "हिन्दी" else "English")
                }
            }

            Spacer(Modifier.height(14.dp))

            // Brand Emblem & Corporate Title
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0D2F55),
                border = BorderStroke(2.dp, SkyAccent.copy(alpha = 0.45f)),
                shadowElevation = 10.dp,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.firstfix_logo),
                    contentDescription = "First Fix Home Solutions Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = AppStrings.brandName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = AppStrings.tagline.get(language),
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF8CC8FF),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            // White Corporate Sign-In Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = AppStrings.t(
                            language,
                            "Welcome to First Fix Portal",
                            "फ़र्स्ट फ़िक्स पोर्टल में आपका स्वागत है"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = AppStrings.t(
                            language,
                            "Sign in securely with Google to book home services, track live technicians, download PDF invoices, or manage company operations.",
                            "होम सर्विस बुक करने, तकनीशियन को ट्रैक करने, पीडीएफ चालान डाउनलोड करने या कंपनी प्रबंधन के लिए Google से सुरक्षित साइन इन करें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Role Badges Overview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RolePreviewChip(
                            icon = Icons.Outlined.Person,
                            label = AppStrings.t(language, "Customer", "ग्राहक"),
                            modifier = Modifier.weight(1f),
                        )
                        RolePreviewChip(
                            icon = Icons.Outlined.Build,
                            label = AppStrings.t(language, "Technician", "तकनीशियन"),
                            modifier = Modifier.weight(1f),
                        )
                        RolePreviewChip(
                            icon = Icons.Outlined.AdminPanelSettings,
                            label = AppStrings.t(language, "Admin", "एडमिन"),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            val credentialManager = CredentialManager.create(context)
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                },
                            )
                        },
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(AppStrings.t(language, "Signing in...", "साइन इन हो रहा है..."))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = AppStrings.t(
                                    language,
                                    "Sign in with Google",
                                    "Google से साइन इन करें"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }

                    TextButton(
                        onClick = { showInstallDialog = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp)
                            .testTag("install_guide_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            AppStrings.t(
                                language,
                                "Android & iPhone App Guide",
                                "एंड्रॉइड और आईफोन इंस्टॉलेशन गाइड"
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = AppStrings.t(
                    language,
                    "11 Home Services • Transparent ₹ Pricing • Verified Technicians",
                    "11 घरेलू सेवाएं • पारदर्शी ₹ मूल्य • सत्यापित तकनीशियन"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showInstallDialog) {
        AlertDialog(
            onDismissRequest = { showInstallDialog = false },
            title = {
                Text(
                    AppStrings.t(
                        language,
                        "App Installation & Setup",
                        "ऐप इंस्टॉलेशन और सेटअप"
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        AppStrings.t(
                            language,
                            "• Android: Installed directly as a native Kotlin & Jetpack Compose application with offline-ready PDF invoice generation and WhatsApp integration.",
                            "• एंड्रॉइड: पीडीएफ चालान और व्हाट्सएप सपोर्ट के साथ नेटिव एंड्रॉइड ऐप के रूप में उपयोग करें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        AppStrings.t(
                            language,
                            "• iPhone / Safari: Open the shared web link in Safari → Tap Share → Add to Home Screen for full-screen access.",
                            "• आईफोन / सफारी: सफारी में लिंक खोलें → Share दबाएं → 'Add to Home Screen' चुनें।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showInstallDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(AppStrings.t(language, "Got it", "समझ गया"))
                }
            },
        )
    }
}

@Composable
private fun RolePreviewChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SkySoft,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(NavyPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NavyPrimary,
                maxLines = 1,
            )
        }
    }
}
