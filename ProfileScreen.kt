package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.Suggestion
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.Base64ImagePreview
import com.example.ui.components.ConfirmationModal
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.encodeUriToCompressedBase64
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TealAccent

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    role: UserRole,
    myComplaints: List<Complaint>,
    mySuggestions: List<Suggestion>,
    darkMode: Boolean,
    isBusy: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onUpdateProfile: (fullName: String, admissionNo: String, dept: String, sem: String, phone: String, photoBase64: String?) -> Unit,
    onOpenComplaint: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    var fullName by remember(profile) { mutableStateOf(profile?.fullName ?: "") }
    var admissionNumber by remember(profile) { mutableStateOf(profile?.admissionNumber ?: "") }
    var department by remember(profile) { mutableStateOf(profile?.department ?: CampusTaxonomy.academicDepartments.first()) }
    var semester by remember(profile) { mutableStateOf(profile?.semester ?: CampusTaxonomy.semesters.first()) }
    var phone by remember(profile) { mutableStateOf(profile?.phone ?: "") }
    var photoBase64 by remember(profile) { mutableStateOf(profile?.photoBase64) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = encodeUriToCompressedBase64(context, uri, maxDim = 256)
            if (encoded != null) {
                photoBase64 = encoded.second
                if (!editing) {
                    onUpdateProfile(fullName, admissionNumber, department, semester, phone, photoBase64)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Header Card
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!photoBase64.isNullOrBlank()) {
                            Base64ImagePreview(
                                base64 = photoBase64,
                                contentDescription = "Profile photo",
                                modifier = Modifier.size(68.dp).clip(CircleShape)
                            )
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(68.dp)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.padding(18.dp), tint = RoyalBlue)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.fullName ?: "TKM Student", style = MaterialTheme.typography.titleLarge)
                            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                color = TealAccent.copy(alpha = 0.14f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = "Role: ${role.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { editing = !editing },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (editing) "Cancel" else "Edit")
                        }
                    }

                    if (!editing) {
                        HorizontalDivider()
                        ProfileFieldRow("Admission Number", profile?.admissionNumber?.ifBlank { "Not set" } ?: "Not set")
                        ProfileFieldRow("Department", profile?.department ?: "Not set")
                        ProfileFieldRow("Semester", profile?.semester?.ifBlank { "Not set" } ?: "Not set")
                        ProfileFieldRow("Phone", profile?.phone?.ifBlank { "Not set" } ?: "Not set")
                    } else {
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Update Profile Photo")
                        }
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name") },
                            modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
                        )
                        OutlinedTextField(
                            value = admissionNumber,
                            onValueChange = { admissionNumber = it },
                            label = { Text("Admission Number") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownSelectorField(
                            label = "Department",
                            selected = department,
                            options = CampusTaxonomy.academicDepartments,
                            onSelected = { department = it }
                        )
                        DropdownSelectorField(
                            label = "Semester",
                            selected = semester,
                            options = CampusTaxonomy.semesters,
                            onSelected = { semester = it }
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone Number") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onUpdateProfile(fullName, admissionNumber, department, semester, phone, photoBase64)
                                editing = false
                            },
                            enabled = !isBusy && fullName.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                        ) {
                            Text("Save Changes")
                        }
                    }
                }
            }

            // Preferences & Security
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Appearance & Account Security", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = RoyalBlue)
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                                Text("Switch between light & dark campus theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("profile_dark_mode_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = TealAccent)
                            Column {
                                Text("Password & Google Account Security", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Managed securely by Google Sign-In. Passwords are never stored in this app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                        }) {
                            Text("Manage")
                        }
                    }
                }
            }

            // Activity History
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = RoyalBlue)
                        Text("My Activity History", style = MaterialTheme.typography.titleMedium)
                    }
                    if (myComplaints.isEmpty() && mySuggestions.isEmpty()) {
                        Text(
                            "No activity recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        myComplaints.take(6).forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${c.trackingCode}: ${c.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("${c.status} • ${formatTimestamp(c.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onOpenComplaint(c.id) }) { Text("View") }
                            }
                        }
                        mySuggestions.take(4).forEach { s ->
                            Column {
                                Text("Suggestion: ${s.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("${s.status} • ${formatTimestamp(s.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Sign Out
            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Sign Out")
            }
        }
    }

    ConfirmationModal(
        visible = showSignOutConfirm,
        title = "Sign Out",
        message = "Are you sure you want to sign out of Civic Pulse?",
        confirmText = "Sign Out",
        onConfirm = {
            showSignOutConfirm = false
            onSignOut()
        },
        onDismiss = { showSignOutConfirm = false }
    )
}

@Composable
private fun ProfileFieldRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
