package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eduMindDataStore by preferencesDataStore(name = "edumind_prefs")

class LanguagePreferences(private val context: Context) {
    private val appLangKey = stringPreferencesKey("app_language")
    private val aiLangKey = stringPreferencesKey("ai_language")

    val appLanguageFlow: Flow<String> = context.eduMindDataStore.data.map { prefs ->
        val value = prefs[appLangKey] ?: "EN"
        if (value == "UR") "UR" else "EN"
    }

    val aiLanguageFlow: Flow<String> = context.eduMindDataStore.data.map { prefs ->
        when (prefs[aiLangKey]) {
            "EN", "UR", "MATCH" -> prefs[aiLangKey] ?: "MATCH"
            else -> "MATCH"
        }
    }

    suspend fun setAppLanguage(lang: String) {
        val safe = if (lang.equals("UR", ignoreCase = true)) "UR" else "EN"
        context.eduMindDataStore.edit { prefs ->
            prefs[appLangKey] = safe
        }
    }

    suspend fun setAiLanguage(lang: String) {
        val safe = when (lang.uppercase()) {
            "EN", "UR", "MATCH" -> lang.uppercase()
            else -> "MATCH"
        }
        context.eduMindDataStore.edit { prefs ->
            prefs[aiLangKey] = safe
        }
    }
}
