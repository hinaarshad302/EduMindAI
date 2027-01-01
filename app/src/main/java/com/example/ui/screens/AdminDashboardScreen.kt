package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.PastPaper
import com.example.data.UserProfile
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EduSectionHeader
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    users: List<UserProfile>,
    papers: List<PastPaper>,
    announcements: List<Announcement>,
    onModeratePaper: (paperId: String, status: String, officialVerified: Boolean) -> Unit,
    onUpdateUserPlan: (targetUid: String, tier: String) -> Unit,
    onPublishAnnouncement: (titleEn: String, titleUr: String, bodyEn: String, bodyUr: String, category: String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current

    if (!isAdmin) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(48.dp), tint = edu.textSecondary)
            Spacer(Modifier.height(10.dp))
            Text(strings.noAdminAccess, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
        }
        return
    }

    val freeCount = users.count { it.planTier == "FREE" }
    val paidCount = users.count { it.planTier != "FREE" }
    val pendingPapers = papers.filter { it.status == "PENDING_REVIEW" }

    var titleEn by remember { mutableStateOf("") }
    var titleUr by remember { mutableStateOf("") }
    var bodyEn by remember { mutableStateOf("") }
    var bodyUr by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ANNOUNCEMENT") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text(strings.adminTitle, style = MaterialTheme.typography.headlineSmall) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile(strings.totalUsers, users.size.toString(), Icons.Default.Group, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatMetricTile(strings.freeUsers, freeCount.toString(), Icons.Default.Group, edu.textSecondary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile(strings.paidUsers, paidCount.toString(), Icons.Default.WorkspacePremium, edu.highlight, Modifier.weight(1f))
                    StatMetricTile(strings.pendingPapers, pendingPapers.size.toString(), Icons.Default.PendingActions, edu.warning, Modifier.weight(1f))
                }
            }
        }

        // Paper Approval Queue
        item { EduSectionHeader(title = strings.pendingPapers) }
        if (pendingPapers.isEmpty()) {
            item {
                MediumToneCard(secondary = true) {
                    Text(strings.papersEmptyTitle, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                }
            }
        } else {
            items(pendingPapers, key = { it.id }) { p ->
                MediumToneCard {
                    Text(p.title, style = MaterialTheme.typography.titleMedium)
                    Text("${p.institution} • ${p.subject} (${p.year})", style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EduPrimaryButton(
                            text = strings.approve,
                            icon = Icons.Default.Check,
                            onClick = { onModeratePaper(p.id, "APPROVED", false) }
                        )
                        OutlinedButton(onClick = { onModeratePaper(p.id, "APPROVED", true) }) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" ${strings.markOfficial}")
                        }
                        OutlinedButton(onClick = { onModeratePaper(p.id, "REJECTED", false) }) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" ${strings.reject}")
                        }
                    }
                }
            }
        }

        // User Management
        item { EduSectionHeader(title = strings.userManagement) }
        items(users.take(20), key = { it.id }) { u ->
            MediumToneCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.fullName.ifBlank { "Student" }, style = MaterialTheme.typography.titleSmall)
                        Text("${u.email} • AI: ${u.aiRequestsUsed}", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                    }
                    StatusBadge(text = u.planTier, color = if (u.planTier == "FREE") edu.textSecondary else edu.success)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FREE", "PRO", "PREMIUM").forEach { tier ->
                        FilterChip(
                            selected = u.planTier == tier,
                            onClick = { onUpdateUserPlan(u.userId.ifBlank { u.id }, tier) },
                            label = { Text(tier, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Publish Bilingual Announcements / FAQs
        item {
            EduSectionHeader(title = strings.publishAnnouncement)
            Spacer(Modifier.height(6.dp))
            MediumToneCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = category == "ANNOUNCEMENT", onClick = { category = "ANNOUNCEMENT" }, label = { Text("Announcement") })
                    FilterChip(selected = category == "FAQ", onClick = { category = "FAQ" }, label = { Text("FAQ") })
                }
                OutlinedTextField(titleEn, { titleEn = it }, label = { Text(strings.titleEn) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(titleUr, { titleUr = it }, label = { Text(strings.titleUr) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(bodyEn, { bodyEn = it }, label = { Text(strings.bodyEn) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(bodyUr, { bodyUr = it }, label = { Text(strings.bodyUr) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                EduPrimaryButton(
                    text = strings.publishAnnouncement,
                    enabled = titleEn.isNotBlank() && bodyEn.isNotBlank(),
                    onClick = {
                        onPublishAnnouncement(titleEn, titleUr, bodyEn, bodyUr, category)
                        titleEn = ""; titleUr = ""; bodyEn = ""; bodyUr = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(announcements, key = { it.id }) { a ->
            MediumToneCard(secondary = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(a.titleEn, style = MaterialTheme.typography.titleSmall)
                        if (a.titleUr.isNotBlank()) Text(a.titleUr, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                    }
                    IconButton(onClick = { onDeleteAnnouncement(a.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
