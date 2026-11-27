package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RootMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rootforge_prefs")

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val SELECTED_METHOD = stringPreferencesKey("selected_guide_method")
    val COMPLETED_STEPS = stringSetPreferencesKey("completed_guide_steps")
    val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
  }

  val selectedGuideMethod: Flow<RootMethod> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.SELECTED_METHOD] ?: RootMethod.MAGISK.name
      runCatching { RootMethod.valueOf(raw) }.getOrDefault(RootMethod.MAGISK)
    }

  val completedGuideSteps: Flow<Set<String>> =
    context.dataStore.data.map { prefs -> prefs[Keys.COMPLETED_STEPS] ?: emptySet() }

  val darkThemeEnabled: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.DARK_THEME] ?: true }

  suspend fun setSelectedGuideMethod(method: RootMethod) {
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_METHOD] = method.name }
  }

  suspend fun toggleGuideStep(stepKey: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.COMPLETED_STEPS] ?: emptySet()
      prefs[Keys.COMPLETED_STEPS] =
        if (current.contains(stepKey)) current - stepKey else current + stepKey
    }
  }

  suspend fun setDarkThemeEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.DARK_THEME] = enabled }
  }
}
