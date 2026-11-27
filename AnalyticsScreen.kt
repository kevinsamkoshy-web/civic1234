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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusStats
import com.example.data.model.Complaint
import com.example.ui.components.HorizontalBarChartCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.MonthlyTrendChartCard
import com.example.ui.components.StatusDonutChartCard
import com.example.ui.components.buildComplaintsCsv
import com.example.ui.components.shareTextReport
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusSubmitted
import com.example.ui.theme.TealAccent
import java.util.Locale

@Composable
fun AnalyticsScreen(
    stats: CampusStats,
    complaintsForCsv: List<Complaint>
) {
    val context = LocalContext.current
    val resolutionRate = if (stats.totalComplaints == 0) 0
    else ((stats.resolvedComplaints * 100f) / stats.totalComplaints).toInt()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 950.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BarChart, contentDescription = null, tint = RoyalBlue)
                    Column {
                        Text("Analytics & Reports", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Live figures computed directly from Firestore records",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildComplaintsCsv(complaintsForCsv)
                        shareTextReport(context, "Civic Pulse Analytics CSV", csv)
                    },
                    modifier = Modifier.testTag("analytics_export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Export CSV")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Total Complaints", "${stats.totalComplaints}", Icons.Filled.Assignment, RoyalBlue, Modifier.weight(1f))
                KpiStatCard("Pending", "${stats.pendingComplaints}", Icons.Filled.HourglassTop, StatusSubmitted, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiStatCard("Resolution Rate", "$resolutionRate%", Icons.Filled.CheckCircle, StatusResolved, Modifier.weight(1f))
                KpiStatCard(
                    "Avg Rating",
                    if (stats.averageFeedbackRating == 0f) "0.0" else String.format(Locale.getDefault(), "%.1f", stats.averageFeedbackRating),
                    Icons.Filled.Star,
                    StatusInProgress,
                    Modifier.weight(1f)
                )
            }

            StatusDonutChartCard(
                title = "Status Distribution",
                distribution = stats.byStatus
            )

            MonthlyTrendChartCard(
                title = "Monthly Complaint Trends",
                points = stats.monthlyTrend
            )

            HorizontalBarChartCard(
                title = "Department-Wise Workload",
                data = stats.byDepartment,
                barColor = TealAccent
            )

            HorizontalBarChartCard(
                title = "Complaints by Priority",
                data = stats.byPriority,
                barColor = PriorityHigh
            )

            HorizontalBarChartCard(
                title = "Top Categories",
                data = stats.byCategory,
                barColor = RoyalBlue
            )
        }
    }
}
