package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CampusTaxonomy
import com.example.data.model.UserRole
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TealAccent

@Composable
fun HomeScreen(
    userName: String,
    role: UserRole,
    announcements: List<Announcement>,
    onReportIssue: () -> Unit,
    onTrackComplaint: () -> Unit,
    onOpenStudentDashboard: () -> Unit,
    onOpenSuggestions: () -> Unit,
    onOpenCampusInfo: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenDepartment: () -> Unit,
    onOpenAnalytics: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Hero Banner
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_tkm_campus),
                            contentDescription = "TKM College of Engineering campus building",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.50f to Color.Transparent,
                                        1.0f to NavyPrimary.copy(alpha = 0.90f)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Welcome, $userName",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF99F6E4)
                            )
                            Text(
                                text = "Your Campus. Your Voice. Your Solution.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Civic Pulse connects students, academic departments, hostel & library teams, and campus administration in one transparent grievance and support portal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onReportIssue,
                                modifier = Modifier.weight(1f).testTag("home_report_issue_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                            ) {
                                Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Report Issue")
                            }
                            OutlinedButton(
                                onClick = onTrackComplaint,
                                modifier = Modifier.weight(1f).testTag("home_track_complaint_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Track Complaint")
                            }
                        }
                    }
                }
            }

            // Portals & Quick Access
            SectionHeader(title = "Campus Portals", subtitle = "Role-verified access & quick services")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard(
                    title = "Student Dashboard",
                    subtitle = "KPIs & activity",
                    icon = Icons.Filled.Dashboard,
                    accent = RoyalBlue,
                    onClick = onOpenStudentDashboard,
                    modifier = Modifier.weight(1f)
                )
                QuickActionCard(
                    title = "Suggestions",
                    subtitle = "Share campus ideas",
                    icon = Icons.Filled.Lightbulb,
                    accent = TealAccent,
                    onClick = onOpenSuggestions,
                    modifier = Modifier.weight(1f)
                )
            }

            if (role == UserRole.ADMIN || role == UserRole.STAFF) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (role == UserRole.ADMIN) {
                        QuickActionCard(
                            title = "Admin Portal",
                            subtitle = "Triage, assign & CSV",
                            icon = Icons.Filled.AdminPanelSettings,
                            accent = NavyPrimary,
                            onClick = onOpenAdmin,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    QuickActionCard(
                        title = "Department Desk",
                        subtitle = "Assigned complaints",
                        icon = Icons.Filled.Apartment,
                        accent = TealAccent,
                        onClick = onOpenDepartment,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        title = "Analytics",
                        subtitle = "Charts & trends",
                        icon = Icons.Filled.BarChart,
                        accent = RoyalBlue,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Campus Announcements
            SectionHeader(title = "Student Announcements", subtitle = "Campus notices from administration")
            if (announcements.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = TealAccent)
                        Text(
                            "No active announcements yet. Official updates posted by administrators appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                announcements.take(3).forEach { ann ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                Text(ann.priority, style = MaterialTheme.typography.labelSmall, color = TealAccent)
                            }
                            Text(ann.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Posted by ${ann.postedBy} • ${formatTimestamp(ann.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // How It Works & Services Overview
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("How It Works", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "1. Report: Submit an issue with building, room, priority & optional photo.\n" +
                            "2. Track: Receive an ID (e.g. TKM-2026-0001) and follow live status changes.\n" +
                            "3. Resolve & Rate: Verify the fix, reopen if needed, or rate the resolution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // FAQ Preview & Campus Directory CTA
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = "Frequently Asked Questions",
                        actionLabel = "All Info & FAQs",
                        onAction = onOpenCampusInfo
                    )
                    CampusTaxonomy.faqs.take(3).forEach { faq ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalBlue)
                            Column {
                                Text(faq.question, style = MaterialTheme.typography.labelLarge)
                                Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                text = "Civic Pulse • Student Support Prototype for TKM College of Engineering, Kerala. Contact numbers in Campus Info are clearly marked placeholders until verified by the college.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.padding(8.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
