package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusTaxonomy
import com.example.data.model.Complaint
import com.example.data.model.ComplaintUpdate
import com.example.data.model.UserRole
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.ComplaintSummaryCard
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityChip
import com.example.ui.components.StatusChip
import com.example.ui.components.formatTimestamp
import com.example.ui.components.printComplaintSummary
import com.example.ui.components.statusColor
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.TealAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackComplaintsScreen(
    complaints: List<Complaint>,
    categories: List<String>,
    departments: List<String>,
    onOpenComplaint: (String) -> Unit,
    onReportNew: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var priorityFilter by remember { mutableStateOf("All") }
    var categoryFilter by remember { mutableStateOf("All") }
    var showFilters by remember { mutableStateOf(false) }

    val filtered = remember(complaints, searchQuery, statusFilter, priorityFilter, categoryFilter) {
        complaints.filter { c ->
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                c.trackingCode.contains(q, ignoreCase = true) ||
                c.title.contains(q, ignoreCase = true) ||
                c.building.contains(q, ignoreCase = true) ||
                c.category.contains(q, ignoreCase = true)
            val matchesStatus = statusFilter == "All" || c.status == statusFilter
            val matchesPriority = priorityFilter == "All" || c.priority == priorityFilter
            val matchesCat = categoryFilter == "All" || c.category == categoryFilter
            matchesSearch && matchesStatus && matchesPriority && matchesCat
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Track Complaints", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Enter your Complaint ID (e.g., TKM-2026-0001) or filter your submitted issues.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search by ID, title, or location") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("track_search_input")
                )
                IconButton(
                    onClick = { showFilters = !showFilters },
                    modifier = Modifier.testTag("track_toggle_filters_button")
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Toggle filters")
                }
            }

            if (showFilters) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DropdownSelectorField(
                            label = "Filter by Status",
                            selected = statusFilter,
                            options = listOf("All") + CampusTaxonomy.complaintStatuses,
                            onSelected = { statusFilter = it },
                            testTag = "track_status_filter"
                        )
                        DropdownSelectorField(
                            label = "Filter by Priority",
                            selected = priorityFilter,
                            options = listOf("All") + CampusTaxonomy.priorities,
                            onSelected = { priorityFilter = it },
                            testTag = "track_priority_filter"
                        )
                        DropdownSelectorField(
                            label = "Filter by Category",
                            selected = categoryFilter,
                            options = listOf("All") + categories,
                            onSelected = { categoryFilter = it },
                            testTag = "track_category_filter"
                        )
                        TextButton(onClick = {
                            statusFilter = "All"
                            priorityFilter = "All"
                            categoryFilter = "All"
                        }) {
                            Text("Reset Filters")
                        }
                    }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("All", "Submitted", "In Progress", "Waiting for Information", "Resolved")).forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    title = if (complaints.isEmpty()) "No Complaints Yet" else "No Matching Complaints",
                    message = if (complaints.isEmpty()) {
                        "You have 0 complaints logged. Submit your first campus issue to generate a TKM tracking ID."
                    } else {
                        "Try clearing your search or status filter."
                    },
                    actionText = if (complaints.isEmpty()) "Report an Issue" else null,
                    onAction = if (complaints.isEmpty()) onReportNew else null
                )
            } else {
                Text(
                    "${filtered.size} complaint(s) found",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                filtered.forEach { complaint ->
                    ComplaintSummaryCard(
                        complaint = complaint,
                        onClick = { onOpenComplaint(complaint.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun ComplaintDetailScreen(
    complaint: Complaint?,
    updates: List<ComplaintUpdate>,
    role: UserRole,
    currentUserId: String,
    departments: List<String>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAddFollowUp: (Complaint, String) -> Unit,
    onReopenComplaint: (Complaint, String) -> Unit,
    onSubmitFeedback: (Complaint, Int, String) -> Unit,
    onStaffOrAdminUpdate: (
        complaint: Complaint,
        newStatus: String,
        newAssignedDept: String,
        newPriority: String,
        resolutionSummary: String?,
        message: String,
        internalOnly: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var followUpText by remember { mutableStateOf("") }
    var showReopenDialog by remember { mutableStateOf(false) }
    var reopenReason by remember { mutableStateOf("") }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackRating by remember { mutableIntStateOf(5) }
    var feedbackComment by remember { mutableStateOf("") }

    if (complaint == null) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                title = "Complaint Not Found",
                message = "This complaint may have been removed or you do not have access.",
                actionText = "Go Back",
                onAction = onBack
            )
        }
        return
    }

    val isOwner = complaint.userId == currentUserId
    val canManage = role == UserRole.ADMIN || role == UserRole.STAFF

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with Back & Print
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = complaint.trackingCode,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Submitted ${formatTimestamp(complaint.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = { printComplaintSummary(context, complaint, updates) },
                    modifier = Modifier.testTag("print_complaint_button")
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Print")
                }
            }

            // Main Summary Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(complaint.status)
                        PriorityChip(complaint.priority)
                    }
                    Text(complaint.title, style = MaterialTheme.typography.titleLarge)
                    Text(complaint.description, style = MaterialTheme.typography.bodyMedium)

                    if (!complaint.attachmentBase64.isNullOrBlank()) {
                        Text("Attached Photo: ${complaint.attachmentName ?: "Photo"}", style = MaterialTheme.typography.labelMedium)
                        Base64ImagePreview(
                            base64 = complaint.attachmentBase64,
                            contentDescription = "Complaint attachment",
                            modifier = Modifier.fillMaxWidth().height(200.dp)
                        )
                    }

                    HorizontalDivider()
                    DetailMetaRow("Category", complaint.category)
                    DetailMetaRow("Reported Dept", complaint.department)
                    DetailMetaRow("Assigned Dept", complaint.assignedDepartment)
                    DetailMetaRow("Location", "${complaint.building}, ${complaint.floorOrRoom}")
                    DetailMetaRow("Noticed At", complaint.noticedAtText)
                    DetailMetaRow("Reported By", complaint.studentName)
                    if (!complaint.resolutionSummary.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Resolution Summary", style = MaterialTheme.typography.labelLarge)
                                Text(complaint.resolutionSummary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Student Reopen & Feedback actions
            if (isOwner && (complaint.status == "Resolved" || complaint.status == "Closed")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!complaint.feedbackSubmitted) {
                        Button(
                            onClick = { showFeedbackDialog = true },
                            modifier = Modifier.weight(1f).testTag("rate_resolution_button")
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Rate Resolution")
                        }
                    }
                    OutlinedButton(
                        onClick = { showReopenDialog = true },
                        modifier = Modifier.weight(1f).testTag("reopen_complaint_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Reopen Issue")
                    }
                }
            }

            // Admin / Staff Action Panel
            if (canManage) {
                StaffAdminComplaintControlCard(
                    complaint = complaint,
                    isAdmin = role == UserRole.ADMIN,
                    departments = departments,
                    isBusy = isBusy,
                    onApplyUpdate = { st, dept, prio, resSum, msg, internal ->
                        onStaffOrAdminUpdate(complaint, st, dept, prio, resSum, msg, internal)
                    }
                )
            }

            // Status Progress Timeline
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Status History & Updates", style = MaterialTheme.typography.titleMedium)
                    if (updates.isEmpty()) {
                        Text(
                            "No updates yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        updates.forEach { upd ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (upd.internalOnly) StatusInProgress
                                            else statusColor(upd.statusChange ?: complaint.status)
                                        )
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${upd.authorName} (${upd.authorRole.uppercase()})" +
                                                if (upd.internalOnly) " • INTERNAL NOTE" else "",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = formatTimestamp(upd.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!upd.statusChange.isNullOrBlank()) {
                                        Text(
                                            "Status -> ${upd.statusChange}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TealAccent
                                        )
                                    }
                                    Text(upd.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }

                    // Student follow-up input
                    if (isOwner && complaint.status != "Closed") {
                        OutlinedTextField(
                            value = followUpText,
                            onValueChange = { followUpText = it },
                            label = { Text("Add additional information / follow-up") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("followup_message_input")
                        )
                        Button(
                            onClick = {
                                if (followUpText.trim().length >= 2) {
                                    onAddFollowUp(complaint, followUpText)
                                    followUpText = ""
                                }
                            },
                            enabled = !isBusy && followUpText.trim().length >= 2,
                            modifier = Modifier.align(Alignment.End).testTag("send_followup_button")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Post Follow-up")
                        }
                    }
                }
            }
        }
    }

    if (showReopenDialog) {
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            title = { Text("Reopen Complaint") },
            text = {
                OutlinedTextField(
                    value = reopenReason,
                    onValueChange = { reopenReason = it },
                    label = { Text("Reason for reopening") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReopenComplaint(complaint, reopenReason)
                    showReopenDialog = false
                    reopenReason = ""
                }) {
                    Text("Reopen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReopenDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Rate Resolution (${complaint.trackingCode})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How satisfied are you with the resolution?")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { feedbackRating = star }) {
                                Icon(
                                    imageVector = if (star <= feedbackRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = if (star <= feedbackRating) StatusInProgress else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = feedbackComment,
                        onValueChange = { feedbackComment = it },
                        label = { Text("Optional feedback comment") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitFeedback(complaint, feedbackRating, feedbackComment)
                    showFeedbackDialog = false
                }) {
                    Text("Submit Rating")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StaffAdminComplaintControlCard(
    complaint: Complaint,
    isAdmin: Boolean,
    departments: List<String>,
    isBusy: Boolean,
    onApplyUpdate: (
        newStatus: String,
        newAssignedDept: String,
        newPriority: String,
        resolutionSummary: String?,
        message: String,
        internalOnly: Boolean
    ) -> Unit
) {
    var status by remember(complaint.id, complaint.status) { mutableStateOf(complaint.status) }
    var assignedDept by remember(complaint.id, complaint.assignedDepartment) { mutableStateOf(complaint.assignedDepartment) }
    var priority by remember(complaint.id, complaint.priority) { mutableStateOf(complaint.priority) }
    var resolutionSummary by remember(complaint.id, complaint.resolutionSummary) { mutableStateOf(complaint.resolutionSummary ?: "") }
    var message by remember { mutableStateOf("") }
    var internalOnly by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (isAdmin) "Admin Action & Assignment" else "Department Staff Action",
                style = MaterialTheme.typography.titleMedium
            )
            DropdownSelectorField(
                label = "Status",
                selected = status,
                options = CampusTaxonomy.complaintStatuses,
                onSelected = { status = it },
                testTag = "manage_status_dropdown"
            )
            if (isAdmin) {
                DropdownSelectorField(
                    label = "Assign Responsible Department",
                    selected = assignedDept,
                    options = departments,
                    onSelected = { assignedDept = it },
                    testTag = "manage_dept_dropdown"
                )
                DropdownSelectorField(
                    label = "Priority",
                    selected = priority,
                    options = CampusTaxonomy.priorities,
                    onSelected = { priority = it },
                    testTag = "manage_priority_dropdown"
                )
            }
            if (status == "Resolved" || status == "Closed") {
                OutlinedTextField(
                    value = resolutionSummary,
                    onValueChange = { resolutionSummary = it },
                    label = { Text("Resolution Summary (visible to student)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text(if (internalOnly) "Internal Staff/Admin Note *" else "Response Visible to Student *") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("manage_message_input")
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = internalOnly, onCheckedChange = { internalOnly = it })
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Internal note only (hidden from student)", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val finalMsg = message.trim().ifBlank { "Status updated to $status." }
                    onApplyUpdate(
                        status,
                        assignedDept,
                        priority,
                        resolutionSummary.takeIf { it.isNotBlank() },
                        finalMsg,
                        internalOnly
                    )
                    message = ""
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("apply_complaint_update_button")
            ) {
                Text("Save Update & Notify")
            }
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
