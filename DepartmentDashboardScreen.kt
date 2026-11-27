package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusTaxonomy
import com.example.data.model.Complaint
import com.example.data.model.UserRole
import com.example.ui.components.CampusGradientBanner
import com.example.ui.components.ComplaintSummaryCard
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusSubmitted

@Composable
fun DepartmentDashboardScreen(
    role: UserRole,
    assignedStaffDepartment: String?,
    departments: List<String>,
    adminComplaints: List<Complaint>,
    staffComplaints: List<Complaint>,
    onOpenComplaint: (String) -> Unit
) {
    var selectedDept by remember(assignedStaffDepartment, departments) {
        mutableStateOf(assignedStaffDepartment ?: departments.firstOrNull() ?: CampusTaxonomy.departments.first())
    }

    val activeDept = if (role == UserRole.STAFF && !assignedStaffDepartment.isNullOrBlank()) {
        assignedStaffDepartment
    } else {
        selectedDept
    }

    val sourceList = if (role == UserRole.ADMIN) adminComplaints else staffComplaints
    val deptComplaints = remember(sourceList, activeDept) {
        sourceList.filter { it.assignedDepartment == activeDept }
    }

    val total = deptComplaints.size
    val pending = deptComplaints.count { it.status in CampusTaxonomy.pendingStatuses }
    val inProgress = deptComplaints.count { it.status == "In Progress" }
    val resolved = deptComplaints.count { it.status in CampusTaxonomy.resolvedStatuses }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 950.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CampusGradientBanner(
                title = activeDept,
                subtitle = if (role == UserRole.STAFF) "Department Staff Desk (Scoped by Role)"
                else "Department Oversight View (Admin)"
            ) {
                Icon(Icons.Filled.Apartment, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
            }

            if (role == UserRole.ADMIN) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        DropdownSelectorField(
                            label = "Switch Department View",
                            selected = activeDept,
                            options = departments,
                            onSelected = { selectedDept = it },
                            testTag = "department_switcher_dropdown"
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard("Assigned", "$total", Icons.Filled.Assignment, RoyalBlue, Modifier.weight(1f))
                KpiStatCard("Pending", "$pending", Icons.Filled.HourglassTop, StatusSubmitted, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard("In Progress", "$inProgress", Icons.Filled.Autorenew, StatusInProgress, Modifier.weight(1f))
                KpiStatCard("Resolved", "$resolved", Icons.Filled.CheckCircle, StatusResolved, Modifier.weight(1f))
            }

            if (deptComplaints.isEmpty()) {
                EmptyStateCard(
                    title = "0 Assigned Complaints",
                    message = "No complaints are currently assigned to $activeDept."
                )
            } else {
                deptComplaints.forEach { complaint ->
                    ComplaintSummaryCard(
                        complaint = complaint,
                        onClick = { onOpenComplaint(complaint.id) }
                    )
                }
            }
        }
    }
}
