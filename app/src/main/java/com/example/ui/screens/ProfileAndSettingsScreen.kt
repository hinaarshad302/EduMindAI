package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SAAS_PLANS
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EduSectionHeader
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.LocalIsUrdu
import org.json.JSONObject

@Composable
fun ProfileAndSettingsScreen(
    profile: UserProfile?,
    tickets: List<SupportTicket>,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onAiLanguageChange: (String) -> Unit,
    onSaveProfile: (
        fullName: String, educationLevel: String, institution: String,
        degree: String, department: String, semester: String,
        appLang: String, aiLang: String, goals: String
    ) -> Unit,
    onSubmitTicket: (subject: String, message: String, category: String) -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val isUrdu = LocalIsUrdu.current
    val context = LocalContext.current

    var fullName by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
    var eduLevel by remember(profile?.educationLevel) { mutableStateOf(profile?.educationLevel.orEmpty()) }
    var institution by remember(profile?.institution) { mutableStateOf(profile?.institution.orEmpty()) }
    var degree by remember(profile?.degreeProgram) { mutableStateOf(profile?.degreeProgram.orEmpty()) }
    var department by remember(profile?.department) { mutableStateOf(profile?.department.orEmpty()) }
    var semester by remember(profile?.semester) { mutableStateOf(profile?.semester.orEmpty()) }
    var goals by remember(profile?.learningGoals) { mutableStateOf(profile?.learningGoals.orEmpty()) }
    var ticketSubject by remember { mutableStateOf("") }
    var ticketMsg by remember { mutableStateOf("") }
    var ticketCategory by remember { mutableStateOf("SUPPORT") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header & Language Controls
        item {
            EduSectionHeader(title = strings.profileTitle)
            Spacer(Modifier.height(8.dp))
            MediumToneCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.fullName?.ifBlank { "Student" } ?: "Student", style = MaterialTheme.typography.titleLarge)
                        Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                    }
                    StatusBadge(text = "${strings.currentPlan}: ${profile?.planTier ?: "FREE"}", color = edu.highlight)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.appLanguageLabel, style = MaterialTheme.typography.labelLarge)
                    LanguageSelectorPill(currentLanguage = appLanguage, onToggleLanguage = onLanguageChange)
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.aiLanguageLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("EN" to strings.aiLangEnglish, "UR" to strings.aiLangUrdu, "MATCH" to strings.aiLangMatch).forEach { (code, lbl) ->
                        FilterChip(
                            selected = (profile?.aiLanguage ?: "MATCH") == code,
                            onClick = { onAiLanguageChange(code) },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Editable Profile Details
        item {
            MediumToneCard {
                OutlinedTextField(fullName, { fullName = it }, label = { Text(strings.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(eduLevel, { eduLevel = it }, label = { Text(strings.educationLevel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(institution, { institution = it }, label = { Text(strings.institution) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(degree, { degree = it }, label = { Text(strings.degreeProgram) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(semester, { semester = it }, label = { Text(strings.semester) }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(department, { department = it }, label = { Text(strings.department) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(goals, { goals = it }, label = { Text(strings.learningGoals) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                EduPrimaryButton(
                    text = strings.editProfile,
                    onClick = {
                        onSaveProfile(
                            fullName, eduLevel, institution, degree, department, semester,
                            appLanguage, profile?.aiLanguage ?: "MATCH", goals
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                )
            }
        }

        // Subscription Plans
        item {
            EduSectionHeader(title = strings.subscriptionPlans)
            Spacer(Modifier.height(4.dp))
            Text(strings.billingNotice, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SAAS_PLANS.forEach { plan ->
                    val isCurrent = (profile?.planTier ?: "FREE") == plan.tier
                    MediumToneCard(secondary = isCurrent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isUrdu) plan.nameUr else plan.nameEn, style = MaterialTheme.typography.titleLarge)
                            Text(plan.price, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        (if (isUrdu) plan.featuresUr else plan.featuresEn).forEach { f ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = edu.success, modifier = Modifier.size(16.dp))
                                Text(f, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                            }
                        }
                        if (!isCurrent && plan.tier != "FREE") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = {
                                onSubmitTicket(
                                    "Plan Upgrade Request: ${plan.nameEn}",
                                    "Requesting information/activation for ${plan.nameEn} (${plan.price}) on account ${profile?.email}.",
                                    "BILLING"
                                )
                            }) {
                                Text(strings.requestUpgrade)
                            }
                        }
                    }
                }
            }
        }

        // Support & Tickets
        item {
            EduSectionHeader(title = strings.supportTitle)
            Spacer(Modifier.height(8.dp))
            MediumToneCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SUPPORT", "BILLING", "FEEDBACK", "ACCOUNT").forEach { c ->
                        FilterChip(selected = ticketCategory == c, onClick = { ticketCategory = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(ticketSubject, { ticketSubject = it }, label = { Text(strings.noteTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(ticketMsg, { ticketMsg = it }, label = { Text(strings.messageLabel) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                EduPrimaryButton(
                    text = strings.submitTicket,
                    icon = Icons.Default.SupportAgent,
                    enabled = ticketSubject.isNotBlank() && ticketMsg.isNotBlank(),
                    onClick = {
                        onSubmitTicket(ticketSubject, ticketMsg, ticketCategory)
                        ticketSubject = ""
                        ticketMsg = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (tickets.isNotEmpty()) {
            item { Text(strings.myTickets, style = MaterialTheme.typography.titleMedium) }
            items(tickets, key = { it.id }) { t ->
                MediumToneCard(secondary = true) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusBadge(text = t.status, color = if (t.status == "RESOLVED") edu.success else edu.warning)
                    }
                    Text(t.message, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                }
            }
        }

        // Data Export, Account Deletion & Sign Out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val json = JSONObject().apply {
                            put("fullName", profile?.fullName)
                            put("email", profile?.email)
                            put("institution", profile?.institution)
                            put("degreeProgram", profile?.degreeProgram)
                            put("appLanguage", profile?.appLanguage)
                            put("aiLanguage", profile?.aiLanguage)
                            put("planTier", profile?.planTier)
                            put("aiRequestsUsed", profile?.aiRequestsUsed ?: 0L)
                        }.toString(2)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "EduMind AI Study Data Export")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(intent, strings.exportData))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  ${strings.exportData}")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  ${strings.navLogout}")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text("  ${strings.deleteAccount}", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccount) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}
