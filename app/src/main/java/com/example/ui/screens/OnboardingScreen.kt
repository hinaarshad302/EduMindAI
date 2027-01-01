package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.components.BrandMark
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.MediumToneCard
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

@Composable
fun OnboardingScreen(
    profile: UserProfile,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onComplete: (
        fullName: String,
        educationLevel: String,
        institution: String,
        degree: String,
        department: String,
        semester: String,
        appLang: String,
        aiLang: String,
        goals: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var educationLevel by remember { mutableStateOf(profile.educationLevel.ifBlank { "University" }) }
    var institution by remember { mutableStateOf(profile.institution) }
    var degree by remember { mutableStateOf(profile.degreeProgram) }
    var department by remember { mutableStateOf(profile.department) }
    var semester by remember { mutableStateOf(profile.semester) }
    var aiLang by remember { mutableStateOf(profile.aiLanguage.ifBlank { "MATCH" }) }
    var goals by remember { mutableStateOf(profile.learningGoals) }

    val levels = listOf("School", "College", "University", "Professional")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(compact = true)
                LanguageSelectorPill(currentLanguage = appLanguage, onToggleLanguage = onLanguageChange)
            }

            MediumToneCard {
                Text(strings.onboardingTitle, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(strings.onboardingSubtitle, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                )
                Spacer(Modifier.height(10.dp))

                Text(strings.educationLevel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    levels.forEach { lvl ->
                        FilterChip(
                            selected = educationLevel == lvl,
                            onClick = { educationLevel = lvl },
                            label = { Text(lvl, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text(strings.institution) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = degree,
                        onValueChange = { degree = it },
                        label = { Text(strings.degreeProgram) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = semester,
                        onValueChange = { semester = it },
                        label = { Text(strings.semester) },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text(strings.department) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))

                Text(strings.aiLanguageLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "EN" to strings.aiLangEnglish,
                        "UR" to strings.aiLangUrdu,
                        "MATCH" to strings.aiLangMatch
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = aiLang == code,
                            onClick = { aiLang = code },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = { Text(strings.learningGoals) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))

                EduPrimaryButton(
                    text = strings.completeOnboarding,
                    onClick = {
                        onComplete(
                            fullName.ifBlank { profile.fullName.ifBlank { "Student" } },
                            educationLevel, institution, degree, department, semester,
                            appLanguage, aiLang, goals
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("complete_onboarding_button")
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        onComplete(
                            fullName.ifBlank { "Student" },
                            educationLevel, "", "", "", "",
                            appLanguage, aiLang, ""
                        )
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(strings.skipOptional)
                }
            }
        }
    }
}
