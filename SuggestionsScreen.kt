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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusTaxonomy
import com.example.data.model.Suggestion
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusSubmitted
import com.example.ui.theme.TealAccent

@Composable
fun SuggestionsScreen(
    mySuggestions: List<Suggestion>,
    isBusy: Boolean,
    onSubmitSuggestion: (category: String, title: String, description: String, onDone: () -> Unit) -> Unit
) {
    var category by remember { mutableStateOf(CampusTaxonomy.suggestionCategories.first()) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = TealAccent)
                Column {
                    Text("Suggestion & Feedback Portal", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Share ideas for campus facilities, academics, canteen, library, events, sustainability, or tech.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Submit a Suggestion", style = MaterialTheme.typography.titleMedium)

                    DropdownSelectorField(
                        label = "Suggestion Category",
                        selected = category,
                        options = CampusTaxonomy.suggestionCategories,
                        onSelected = { category = it },
                        testTag = "suggestion_category_dropdown"
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Idea / Suggestion Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("suggestion_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Details & Expected Campus Benefit *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("suggestion_description_input")
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            when {
                                title.trim().length < 4 -> errorMsg = "Title must be at least 4 characters."
                                description.trim().length < 10 -> errorMsg = "Description must be at least 10 characters."
                                else -> {
                                    errorMsg = null
                                    onSubmitSuggestion(category, title, description) {
                                        title = ""
                                        description = ""
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("submit_suggestion_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Submit Suggestion")
                        }
                    }
                }
            }

            SectionHeader(
                title = "My Submitted Suggestions (${mySuggestions.size})",
                subtitle = "Track review status and administration feedback"
            )

            if (mySuggestions.isEmpty()) {
                EmptyStateCard(
                    title = "0 Suggestions Submitted",
                    message = "Your submitted suggestions and their review statuses will appear here.",
                    showIllustration = false
                )
            } else {
                mySuggestions.forEach { sug ->
                    val badgeColor = when (sug.status) {
                        "Approved", "Implemented" -> StatusResolved
                        "Under Consideration" -> StatusInProgress
                        "Declined" -> MaterialTheme.colorScheme.error
                        else -> StatusSubmitted
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sug.category, style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                Surface(
                                    color = badgeColor.copy(alpha = 0.14f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = sug.status,
                                        color = badgeColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(sug.title, style = MaterialTheme.typography.titleMedium)
                            Text(sug.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!sug.adminComment.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "Admin Note: ${sug.adminComment}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Text(
                                "Submitted ${formatTimestamp(sug.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
