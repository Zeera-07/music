package com.example

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object SupabaseConfig {
    private const val PREFS_NAME = "aria_supabase_prefs"
    private const val KEY_URL = "supabase_url"
    private const val KEY_ANON_KEY = "supabase_anon_key"

    private val _urlState = MutableStateFlow("")
    val urlState: StateFlow<String> = _urlState

    private val _anonKeyState = MutableStateFlow("")
    val anonKeyState: StateFlow<String> = _anonKeyState

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _urlState.value = prefs.getString(KEY_URL, "") ?: ""
        _anonKeyState.value = prefs.getString(KEY_ANON_KEY, "") ?: ""
    }

    fun saveConfig(context: Context, url: String, anonKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_URL, url)
            .putString(KEY_ANON_KEY, anonKey)
            .apply()
        _urlState.value = url
        _anonKeyState.value = anonKey
    }

    fun clearConfig(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _urlState.value = ""
        _anonKeyState.value = ""
    }

    fun isConfigured(): Boolean {
        return _urlState.value.isNotBlank() && _anonKeyState.value.isNotBlank()
    }
}
