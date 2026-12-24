package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.model.BookingStatus
import com.example.ui.theme.*

fun serviceIconFor(categoryKey: String): ImageVector = when (categoryKey.lowercase()) {
    "ac" -> Icons.Outlined.AcUnit
    "washing_machine" -> Icons.Outlined.LocalLaundryService
    "ro" -> Icons.Outlined.WaterDrop
    "electrical" -> Icons.Outlined.ElectricalServices
    "fan" -> Icons.Outlined.Air
    "geyser" -> Icons.Outlined.HotTub
    "iron" -> Icons.Outlined.Iron
    "plumbing" -> Icons.Outlined.Plumbing
    "cctv" -> Icons.Outlined.Videocam
    "inverter" -> Icons.Outlined.BatteryChargingFull
    else -> Icons.Outlined.HomeRepairService
}

@Composable
fun StatusBadge(status: BookingStatus, lang: AppLanguage, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        BookingStatus.PENDING -> AmberSoft to AmberWarning
        BookingStatus.APPROVED -> IndigoSoft to IndigoInfo
        BookingStatus.ASSIGNED, BookingStatus.ACCEPTED -> SkySoft to NavyPrimary
        BookingStatus.ON_THE_WAY, BookingStatus.IN_PROGRESS -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        BookingStatus.COMPLETED, BookingStatus.VERIFIED -> EmeraldSoft to EmeraldSuccess
        BookingStatus.CANCELLED, BookingStatus.REJECTED -> CrimsonSoft to CrimsonError
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = bg,
    ) {
        Text(
            text = AppStrings.statusLabel(status, lang),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DemoBanner(lang: AppLanguage, textOverride: String? = null) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AmberSoft,
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Science,
                contentDescription = null,
                tint = AmberWarning,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = textOverride ?: AppStrings.t(
                    lang,
                    "DEMO DATA MODE: Clearly labelled [DEMO] records are for testing workflows only.",
                    "डेमो डेटा मोड: [DEMO] चिह्नित रिकॉर्ड केवल परीक्षण के लिए हैं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun BookingWorkflowStepper(status: BookingStatus, lang: AppLanguage) {
    val steps = listOf(
        BookingStatus.PENDING to AppStrings.t(lang, "Booked", "बुक"),
        BookingStatus.APPROVED to AppStrings.t(lang, "Approved", "स्वीकृत"),
        BookingStatus.ASSIGNED to AppStrings.t(lang, "Assigned", "नियुक्त"),
        BookingStatus.ACCEPTED to AppStrings.t(lang, "Accepted", "स्वीकार"),
        BookingStatus.ON_THE_WAY to AppStrings.t(lang, "On Way", "रास्ते में"),
        BookingStatus.IN_PROGRESS to AppStrings.t(lang, "Working", "प्रगति"),
        BookingStatus.COMPLETED to AppStrings.t(lang, "Done", "पूर्ण"),
        BookingStatus.VERIFIED to AppStrings.t(lang, "Verified", "सत्यापित"),
    )

    if (status == BookingStatus.CANCELLED || status == BookingStatus.REJECTED) {
        StatusBadge(status = status, lang = lang)
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEachIndexed { index, (stepStatus, shortLabel) ->
            val reached = status.stepIndex >= stepStatus.stepIndex
            val isCurrent = status.stepIndex == stepStatus.stepIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(60.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCurrent -> SkyAccent
                                reached -> EmeraldSuccess
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (reached && !isCurrent) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .background(
                            if (status.stepIndex > stepStatus.stepIndex) EmeraldSuccess
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }
    }
}

@Composable
fun CorporateKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = SkyAccent,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SkySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NavyPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
