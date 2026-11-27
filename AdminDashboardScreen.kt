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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusStats
import com.example.data.model.CampusTaxonomy
import com.example.data.model.CategoryConfig
import com.example.data.model.Complaint
import com.example.data.model.DepartmentConfig
import com.example.data.model.Suggestion
import com.example.data.model.UserProfile
import com.example.ui.components.CampusGradientBanner
import com.example.ui.components.ComplaintSummaryCard
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.buildComplaintsCsv
import com.example.ui.components.formatTimestamp
import com.example.ui.components.shareTextReport
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusSubmitted
import com.example.ui.theme.TealAccent

@Composable
fun AdminDashboardScreen(
    stats: CampusStats,
    complaints: List<Complaint>,
    suggestions: List<Suggestion>,
    users: List<UserProfile>,
    categories: List<String>,
    departments: List<String>,
    customCategories: List<CategoryConfig>,
    customDepartments: List<DepartmentConfig>,
    isBusy: Boolean,
    onOpenComplaint: (String) -> Unit,
    onReviewSuggestion: (Suggestion, String, String) -> Unit,
    onCreateAnnouncement: (String, String, String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onToggleCategory: (String, Boolean) -> Unit,
    onAddDepartment: (String, String) -> Unit,
    onToggleDepartment: (String, Boolean) -> Unit,
    onAssignStaff: (UserProfile, String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }

    // Filters
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var priorityFilter by remember { mutableStateOf("All") }
    var departmentFilter by remember { mutableStateOf("All") }
    var categoryFilter by remember { mutableStateOf("All") }
    var dateWindow by remember { mutableStateOf("All Time") }

    val filteredComplaints = remember(complaints, search, statusFilter, priorityFilter, departmentFilter, categoryFilter, dateWindow) {
        val nowMs = System.currentTimeMillis()
        complaints.filter { c ->
            val q = search.trim()
            val matchQ = q.isEmpty() ||
                c.trackingCode.contains(q, ignoreCase = true) ||
                c.title.contains(q, ignoreCase = true) ||
                c.studentName.contains(q, ignoreCase = true)
            val matchS = statusFilter == "All" || c.status == statusFilter
            val matchP = priorityFilter == "All" || c.priority == priorityFilter
            val matchD = departmentFilter == "All" || c.assignedDepartment == departmentFilter
            val matchC = categoryFilter == "All" || c.category == categoryFilter
            val createdMs = c.createdAt?.toDate()?.time ?: nowMs
            val matchDate = when (dateWindow) {
                "Last 7 Days" -> (nowMs - createdMs) <= 7L * 24 * 60 * 60 * 1000
                "Last 30 Days" -> (nowMs - createdMs) <= 30L * 24 * 60 * 60 * 1000
                else -> true
            }
            matchQ && matchS && matchP && matchD && matchC && matchDate
        }
    }

    var reviewingSuggestion by remember { mutableStateOf<Suggestion?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 1000.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CampusGradientBanner(
                title = "Admin Control Portal",
                subtitle = "Triage complaints, assign departments, review suggestions & export CSV"
            ) {
                OutlinedButton(
                    onClick = {
                        val csv = buildComplaintsCsv(filteredComplaints)
                        shareTextReport(context, "Civic Pulse Complaints CSV", csv)
                    },
                    modifier = Modifier.testTag("admin_export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("CSV", color = androidx.compose.ui.graphics.Color.White)
                }
            }

            // KPIs (all start at 0)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard("Complaints", "${stats.totalComplaints}", Icons.Filled.Assignment, RoyalBlue, Modifier.weight(1f))
                KpiStatCard("Pending", "${stats.pendingComplaints}", Icons.Filled.HourglassTop, StatusSubmitted, Modifier.weight(1f))
                KpiStatCard("In Progress", "${stats.inProgressComplaints}", Icons.Filled.Autorenew, StatusInProgress, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiStatCard("Resolved", "${stats.resolvedComplaints}", Icons.Filled.CheckCircle, StatusResolved, Modifier.weight(1f))
                KpiStatCard("Suggestions", "${stats.totalSuggestions}", Icons.Filled.Lightbulb, TealAccent, Modifier.weight(1f))
                KpiStatCard("Students", "${stats.registeredStudents}", Icons.Filled.Group, RoyalBlue, Modifier.weight(1f))
            }

            ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 0.dp) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Complaints (${complaints.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Suggestions (${suggestions.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Notices & Taxonomy") })
                Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Staff & Activity") })
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Search by ID, title, or student") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_search_input")
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DropdownSelectorField(
                                label = "Status",
                                selected = statusFilter,
                                options = listOf("All") + CampusTaxonomy.complaintStatuses,
                                onSelected = { statusFilter = it },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelectorField(
                                label = "Priority",
                                selected = priorityFilter,
                                options = listOf("All") + CampusTaxonomy.priorities,
                                onSelected = { priorityFilter = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DropdownSelectorField(
                                label = "Department",
                                selected = departmentFilter,
                                options = listOf("All") + departments,
                                onSelected = { departmentFilter = it },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelectorField(
                                label = "Date",
                                selected = dateWindow,
                                options = listOf("All Time", "Last 7 Days", "Last 30 Days"),
                                onSelected = { dateWindow = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DropdownSelectorField(
                            label = "Category",
                            selected = categoryFilter,
                            options = listOf("All") + categories,
                            onSelected = { categoryFilter = it }
                        )

                        if (filteredComplaints.isEmpty()) {
                            EmptyStateCard(
                                title = "No Complaints Found",
                                message = if (complaints.isEmpty()) "All counters initialize at 0. Complaints submitted by students will appear here."
                                else "Adjust your search or filters to see matching records."
                            )
                        } else {
                            filteredComplaints.forEach { c ->
                                ComplaintSummaryCard(complaint = c, onClick = { onOpenComplaint(c.id) })
                            }
                        }
                    }

                    1 -> {
                        if (suggestions.isEmpty()) {
                            EmptyStateCard(
                                title = "0 Student Suggestions",
                                message = "Submitted campus improvement ideas will appear here for review.",
                                showIllustration = false
                            )
                        } else {
                            suggestions.forEach { s ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${s.category} • ${s.studentName}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                            Text(s.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Text(s.title, style = MaterialTheme.typography.titleMedium)
                                        Text(s.description, style = MaterialTheme.typography.bodySmall)
                                        if (!s.adminComment.isNullOrBlank()) {
                                            Text("Note: ${s.adminComment}", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                                        }
                                        Button(
                                            onClick = { reviewingSuggestion = s },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Review Suggestion")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        AdminNoticesAndTaxonomyTab(
                            customCategories = customCategories,
                            customDepartments = customDepartments,
                            isBusy = isBusy,
                            onCreateAnnouncement = onCreateAnnouncement,
                            onAddCategory = onAddCategory,
                            onToggleCategory = onToggleCategory,
                            onAddDepartment = onAddDepartment,
                            onToggleDepartment = onToggleDepartment
                        )
                    }

                    3 -> {
                        AdminStaffAndActivityTab(
                            users = users,
                            complaints = complaints,
                            departments = departments,
                            onAssignStaff = onAssignStaff,
                            onOpenComplaint = onOpenComplaint
                        )
                    }
                }
            }
        }
    }

    if (reviewingSuggestion != null) {
        val target = reviewingSuggestion!!
        var newStatus by remember(target.id) { mutableStateOf(target.status) }
        var comment by remember(target.id) { mutableStateOf(target.adminComment ?: "") }
        AlertDialog(
            onDismissRequest = { reviewingSuggestion = null },
            title = { Text("Review Suggestion") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(target.title, style = MaterialTheme.typography.titleSmall)
                    DropdownSelectorField(
                        label = "Review Status",
                        selected = newStatus,
                        options = CampusTaxonomy.suggestionStatuses,
                        onSelected = { newStatus = it }
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Admin Response") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReviewSuggestion(target, newStatus, comment)
                    reviewingSuggestion = null
                }) {
                    Text("Save Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingSuggestion = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminNoticesAndTaxonomyTab(
    customCategories: List<CategoryConfig>,
    customDepartments: List<DepartmentConfig>,
    isBusy: Boolean,
    onCreateAnnouncement: (String, String, String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onToggleCategory: (String, Boolean) -> Unit,
    onAddDepartment: (String, String) -> Unit,
    onToggleDepartment: (String, Boolean) -> Unit
) {
    var annTitle by remember { mutableStateOf("") }
    var annMsg by remember { mutableStateOf("") }
    var annPrio by remember { mutableStateOf("Normal") }
    var newCat by remember { mutableStateOf("") }
    var newDept by remember { mutableStateOf("") }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Publish Student Announcement", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Announcement Title") }, modifier = Modifier.fillMaxWidth())
            DropdownSelectorField(
                label = "Priority",
                selected = annPrio,
                options = CampusTaxonomy.announcementPriorities,
                onSelected = { annPrio = it }
            )
            OutlinedTextField(value = annMsg, onValueChange = { annMsg = it }, label = { Text("Announcement Details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    if (annTitle.trim().length >= 3 && annMsg.trim().length >= 5) {
                        onCreateAnnouncement(annTitle, annMsg, annPrio)
                        annTitle = ""
                        annMsg = ""
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("publish_announcement_button")
            ) {
                Text("Publish Announcement")
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Manage Custom Categories", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newCat,
                    onValueChange = { newCat = it },
                    label = { Text("New Category Name") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (newCat.trim().length >= 2) {
                        onAddCategory(newCat, "Admin added category")
                        newCat = ""
                    }
                }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add category")
                }
            }
            customCategories.forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cat.name, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = cat.activeFlag, onCheckedChange = { onToggleCategory(cat.id, it) })
                }
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Manage Custom Departments", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newDept,
                    onValueChange = { newDept = it },
                    label = { Text("New Department Name") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (newDept.trim().length >= 2) {
                        onAddDepartment(newDept, "Admin added department")
                        newDept = ""
                    }
                }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add department")
                }
            }
            customDepartments.forEach { dept ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dept.name, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = dept.activeFlag, onCheckedChange = { onToggleDepartment(dept.id, it) })
                }
            }
        }
    }
}

@Composable
private fun AdminStaffAndActivityTab(
    users: List<UserProfile>,
    complaints: List<Complaint>,
    departments: List<String>,
    onAssignStaff: (UserProfile, String) -> Unit,
    onOpenComplaint: (String) -> Unit
) {
    var assigningUser by remember { mutableStateOf<UserProfile?>(null) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = RoyalBlue)
                Text("Registered Users & Department Staff (${users.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (users.isEmpty()) {
                Text("0 registered users so far.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                users.forEach { u ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${u.email} • ${u.role.uppercase()}" +
                                    if (!u.assignedDepartment.isNullOrBlank()) " (${u.assignedDepartment})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { assigningUser = u }) {
                            Text("Assign Staff")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Recent Campus Activity Log", style = MaterialTheme.typography.titleMedium)
            if (complaints.isEmpty()) {
                Text("No activity logged yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                complaints.take(10).forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.trackingCode} • ${c.status}", style = MaterialTheme.typography.labelLarge)
                            Text("${c.title} (${formatTimestamp(c.updatedAt)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onOpenComplaint(c.id) }) { Text("Open") }
                    }
                }
            }
        }
    }

    if (assigningUser != null) {
        val target = assigningUser!!
        var dept by remember(target.userId) { mutableStateOf(target.assignedDepartment ?: departments.first()) }
        AlertDialog(
            onDismissRequest = { assigningUser = null },
            title = { Text("Assign Department Staff Role") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Assign ${target.fullName} to manage complaints for:")
                    DropdownSelectorField(
                        label = "Department",
                        selected = dept,
                        options = departments,
                        onSelected = { dept = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAssignStaff(target, dept)
                    assigningUser = null
                }) {
                    Text("Assign")
                }
            },
            dismissButton = {
                TextButton(onClick = { assigningUser = null }) { Text("Cancel") }
            }
        )
    }
}
