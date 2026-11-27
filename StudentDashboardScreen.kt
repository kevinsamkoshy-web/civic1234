package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusStats
import com.example.data.model.Complaint
import com.example.data.model.NotificationItem
import com.example.ui.components.CampusGradientBanner
import com.example.ui.components.ComplaintSummaryCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusDonutChartCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusReopened
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusSubmitted
import com.example.ui.theme.TealAccent

@Composable
fun StudentDashboardScreen(
    studentName: String,
    department: String,
    stats: CampusStats,
    recentComplaints: List<Complaint>,
    recentNotifications: List<NotificationItem>,
    onQuickReport: () -> Unit,
    onOpenComplaint: (String) -> Unit,
    onViewAllComplaints: () -> Unit,
    onViewNotifications: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CampusGradientBanner(
                title = "Welcome, $studentName",
                subtitle = if (department.isNotBlank()) department else "Student Support Dashboard"
            ) {
                Button(
                    onClick = onQuickReport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = RoyalBlue
                    ),
                    modifier = Modifier.testTag("dashboard_quick_report_button")
                ) {
                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Report")
                }
            }

            // 6 KPI Cards (all initialize at 0)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Total Complaints", "${stats.totalComplaints}", Icons.Filled.Assignment, RoyalBlue, Modifier.weight(1f))
                KpiStatCard("Pending", "${stats.pendingComplaints}", Icons.Filled.HourglassTop, StatusSubmitted, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("In Progress", "${stats.inProgressComplaints}", Icons.Filled.Autorenew, StatusInProgress, Modifier.weight(1f))
                KpiStatCard("Resolved", "${stats.resolvedComplaints}", Icons.Filled.CheckCircle, StatusResolved, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Reopened", "${stats.reopenedComplaints}", Icons.Filled.Refresh, StatusReopened, Modifier.weight(1f))
                KpiStatCard("Suggestions", "${stats.totalSuggestions}", Icons.Filled.Lightbulb, TealAccent, Modifier.weight(1f))
            }

            // Complaint Status Donut Chart
            StatusDonutChartCard(
                title = "My Complaint Status Breakdown",
                distribution = stats.byStatus
            )

            // Recent Complaints
            SectionHeader(
                title = "Recent Complaints",
                actionLabel = if (recentComplaints.isNotEmpty()) "View All" else null,
                onAction = onViewAllComplaints
            )
            if (recentComplaints.isEmpty()) {
                EmptyStateCard(
                    title = "No Complaints Submitted Yet",
                    message = "All counters start at 0. Report a campus facility, hostel, lab, or IT issue whenever you need support.",
                    actionText = "Report an Issue",
                    onAction = onQuickReport
                )
            } else {
                recentComplaints.take(4).forEach { complaint ->
                    ComplaintSummaryCard(
                        complaint = complaint,
                        onClick = { onOpenComplaint(complaint.id) }
                    )
                }
            }

            // Recent Notifications
            SectionHeader(
                title = "Recent Notifications",
                actionLabel = if (recentNotifications.isNotEmpty()) "Open Centre" else null,
                onAction = onViewNotifications
            )
            if (recentNotifications.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = TealAccent)
                        Text(
                            "You're all caught up. Updates appear here when your complaints or suggestions are reviewed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                recentNotifications.take(3).forEach { notif ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTimestamp(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
