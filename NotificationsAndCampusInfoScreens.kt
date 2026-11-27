package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.CampusTaxonomy
import com.example.data.model.NotificationItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TealAccent

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    announcements: List<Announcement>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<NotificationItem>) -> Unit,
    onOpenComplaint: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val unreadCount = notifications.count { !it.readFlag }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notification Centre", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "$unreadCount unread alert(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unreadCount > 0) {
                    OutlinedButton(
                        onClick = { onMarkAllRead(notifications) },
                        modifier = Modifier.testTag("mark_all_read_button")
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Mark All Read")
                    }
                }
            }

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Alerts ($unreadCount)") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Announcements (${announcements.size})") })
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tabIndex == 0) {
                    if (notifications.isEmpty()) {
                        EmptyStateCard(
                            title = "No Notifications Yet",
                            message = "When you submit complaints, receive department updates, or get suggestion reviews, alerts appear here."
                        )
                    } else {
                        notifications.forEach { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!item.readFlag) onMarkRead(item.id)
                                        if (!item.relatedId.isNullOrBlank() && item.type != "suggestion_reviewed") {
                                            onOpenComplaint(item.relatedId)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (item.readFlag) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (item.readFlag) Icons.Filled.MarkEmailRead else Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (item.readFlag) MaterialTheme.colorScheme.onSurfaceVariant else RoyalBlue
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (item.readFlag) FontWeight.Medium else FontWeight.Bold
                                        )
                                        Text(item.message, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            formatTimestamp(item.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!item.readFlag) {
                                        TextButton(onClick = { onMarkRead(item.id) }) {
                                            Text("Read")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (announcements.isEmpty()) {
                        EmptyStateCard(
                            title = "No Campus Announcements",
                            message = "Official notices published by administrators will appear here.",
                            showIllustration = false
                        )
                    } else {
                        announcements.forEach { ann ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = TealAccent)
                                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(ann.priority, style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                    }
                                    Text(ann.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Posted by ${ann.postedBy} • ${formatTimestamp(ann.createdAt)}",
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
    }
}

@Composable
fun CampusInfoScreen() {
    var faqQuery by remember { mutableStateOf("") }
    val filteredFaqs = remember(faqQuery) {
        val q = faqQuery.trim()
        if (q.isEmpty()) CampusTaxonomy.faqs
        else CampusTaxonomy.faqs.filter {
            it.question.contains(q, ignoreCase = true) ||
                it.answer.contains(q, ignoreCase = true) ||
                it.section.contains(q, ignoreCase = true)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = RoyalBlue)
                Column {
                    Text("Campus Information & FAQs", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "TKM College of Engineering — Directory, Facilities & Help",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Placeholder Verification Notice
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = TealAccent)
                    Text(
                        "Note: Official phone numbers, emails, and timings below are clearly labelled placeholders until verified by TKM College of Engineering.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            CampusTaxonomy.campusInfoSections.forEach { section ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            section.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider()
                        section.items.forEach { (key, value) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(key, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    value,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Searchable FAQs
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Frequently Asked Questions", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = faqQuery,
                        onValueChange = { faqQuery = it },
                        label = { Text("Search FAQs") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("faq_search_input")
                    )
                    if (filteredFaqs.isEmpty()) {
                        Text(
                            "No FAQ matched \"$faqQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        filteredFaqs.forEach { faq ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalBlue)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(faq.question, style = MaterialTheme.typography.titleSmall)
                                    Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
