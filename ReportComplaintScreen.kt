package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusTaxonomy
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.encodeUriToCompressedBase64
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusResolved
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportComplaintScreen(
    categories: List<String>,
    departments: List<String>,
    isBusy: Boolean,
    lastSubmitted: Pair<String, String>?,
    onClearSubmitted: () -> Unit,
    onSubmitComplaint: (
        anonymous: Boolean,
        title: String,
        category: String,
        department: String,
        building: String,
        floorOrRoom: String,
        description: String,
        priority: String,
        noticedAtText: String,
        attachmentName: String?,
        attachmentBase64: String?
    ) -> Unit,
    onTrackSubmitted: (String) -> Unit
) {
    val context = LocalContext.current
    val defaultTimestamp = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    }

    var title by remember { mutableStateOf("") }
    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull() ?: "Classroom facilities") }
    var selectedDepartment by remember(departments) { mutableStateOf(departments.firstOrNull() ?: "General Administration") }
    var building by remember { mutableStateOf(CampusTaxonomy.campusBuildings.first()) }
    var floorOrRoom by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("Medium") }
    var noticedAtText by remember { mutableStateOf(defaultTimestamp) }
    var anonymous by remember { mutableStateOf(false) }
    var attachmentName by remember { mutableStateOf<String?>(null) }
    var attachmentBase64 by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = encodeUriToCompressedBase64(context, uri, maxDim = 640)
            if (encoded != null) {
                attachmentName = encoded.first
                attachmentBase64 = encoded.second
            } else {
                formError = "Could not load selected image."
            }
        }
    }

    if (lastSubmitted != null) {
        val (complaintDocId, trackingCode) = lastSubmitted
        Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Complaint submitted",
                        tint = StatusResolved,
                        modifier = Modifier.size(64.dp)
                    )
                    Text("Complaint Submitted!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Your issue has been logged and assigned a unique tracking ID:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = trackingCode,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("submitted_tracking_code")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onClearSubmitted()
                                onTrackSubmitted(complaintDocId)
                            },
                            modifier = Modifier.weight(1f).testTag("view_submitted_complaint_button")
                        ) {
                            Text("Track Complaint")
                        }
                        OutlinedButton(
                            onClick = {
                                title = ""
                                floorOrRoom = ""
                                description = ""
                                attachmentName = null
                                attachmentBase64 = null
                                onClearSubmitted()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Report Another")
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Report a Campus Issue", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Provide accurate building, room, and description details so the assigned department can resolve it quickly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Complaint Title *") },
                        placeholder = { Text("e.g., Drinking water cooler leaking near Block A") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("complaint_title_input")
                    )

                    DropdownSelectorField(
                        label = "Category *",
                        selected = selectedCategory,
                        options = categories,
                        onSelected = { selectedCategory = it },
                        testTag = "complaint_category_dropdown"
                    )

                    DropdownSelectorField(
                        label = "Responsible / Related Department *",
                        selected = selectedDepartment,
                        options = departments,
                        onSelected = { selectedDepartment = it },
                        testTag = "complaint_department_dropdown"
                    )

                    DropdownSelectorField(
                        label = "Building / Campus Location *",
                        selected = building,
                        options = CampusTaxonomy.campusBuildings,
                        onSelected = { building = it },
                        testTag = "complaint_building_dropdown"
                    )

                    OutlinedTextField(
                        value = floorOrRoom,
                        onValueChange = { floorOrRoom = it },
                        label = { Text("Floor or Room Number *") },
                        placeholder = { Text("e.g., 2nd Floor, Lab 203") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("complaint_room_input")
                    )

                    Text("Priority Level *", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CampusTaxonomy.priorities.forEach { level ->
                            FilterChip(
                                selected = priority == level,
                                onClick = { priority = level },
                                label = { Text(level) },
                                modifier = Modifier.testTag("priority_chip_$level")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noticedAtText,
                        onValueChange = { noticedAtText = it },
                        label = { Text("Date & Time Noticed *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("complaint_noticed_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Detailed Description *") },
                        placeholder = { Text("Describe the problem, impact, and any safety concern (min 10 characters)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("complaint_description_input")
                    )

                    // Optional Photo Picker Attachment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("attach_image_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (attachmentBase64 == null) "Attach Photo (Optional)" else "Change Photo")
                        }
                        if (attachmentBase64 != null) {
                            IconButton(onClick = {
                                attachmentName = null
                                attachmentBase64 = null
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove attachment")
                            }
                        }
                    }
                    if (attachmentBase64 != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Attached: ${attachmentName ?: "image.jpg"}", style = MaterialTheme.typography.labelSmall)
                            Base64ImagePreview(
                                base64 = attachmentBase64,
                                contentDescription = "Attachment preview",
                                modifier = Modifier.fillMaxWidth().height(160.dp)
                            )
                        }
                    }

                    // Anonymous Reporting Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anonymous Reporting", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Hide your name & email from department staff views (your account still receives status updates).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = anonymous,
                            onCheckedChange = { anonymous = it },
                            modifier = Modifier.testTag("anonymous_reporting_switch")
                        )
                    }

                    if (!formError.isNullOrBlank()) {
                        Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            when {
                                title.trim().length < 5 -> formError = "Complaint title must be at least 5 characters."
                                floorOrRoom.trim().isEmpty() -> formError = "Please enter the floor or room number."
                                description.trim().length < 10 -> formError = "Please provide a detailed description (at least 10 characters)."
                                noticedAtText.trim().isEmpty() -> formError = "Please enter the date and time noticed."
                                else -> {
                                    formError = null
                                    onSubmitComplaint(
                                        anonymous,
                                        title,
                                        selectedCategory,
                                        selectedDepartment,
                                        building,
                                        floorOrRoom,
                                        description,
                                        priority,
                                        noticedAtText,
                                        attachmentName,
                                        attachmentBase64
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_complaint_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Send, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Submit Complaint")
                        }
                    }
                }
            }
        }
    }
}
