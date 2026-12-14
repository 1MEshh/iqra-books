package com.iqra.books.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.iqra.books.data.model.AppLanguage
import com.iqra.books.data.model.BookSortOrder
import com.iqra.books.data.model.GridDensity
import com.iqra.books.data.model.ThemeMode
import com.iqra.books.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.iqraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "iqra_local_preferences"
)

class UserPreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.iqraDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_SORT = stringPreferencesKey("default_sort")
        val GRID_DENSITY = stringPreferencesKey("grid_density")
        val ANNUAL_READING_GOAL = intPreferencesKey("annual_reading_goal")
        val CATALOG_VERSION = intPreferencesKey("catalog_version")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = prefs[Keys.THEME_MODE]?.let { ThemeMode.fromString(it) } ?: ThemeMode.CRIMSON_MIDNIGHT,
                language = AppLanguage.fromString(prefs[Keys.LANGUAGE]),
                defaultSort = BookSortOrder.fromString(prefs[Keys.DEFAULT_SORT]),
                gridDensity = GridDensity.fromString(prefs[Keys.GRID_DENSITY]),
                annualReadingGoal = (prefs[Keys.ANNUAL_READING_GOAL] ?: 24).coerceIn(1, 365)
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDefaultSort(sortOrder: BookSortOrder) {
        dataStore.edit { it[Keys.DEFAULT_SORT] = sortOrder.name }
    }

    suspend fun setGridDensity(density: GridDensity) {
        dataStore.edit { it[Keys.GRID_DENSITY] = density.name }
    }

    suspend fun setAnnualReadingGoal(goal: Int) {
        dataStore.edit { it[Keys.ANNUAL_READING_GOAL] = goal.coerceIn(1, 365) }
    }

    suspend fun getCatalogVersion(): Int =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .first()[Keys.CATALOG_VERSION] ?: 1

    suspend fun setCatalogVersion(version: Int) {
        dataStore.edit { it[Keys.CATALOG_VERSION] = version }
    }

    suspend fun clearAllPreferences() {
        dataStore.edit { it.clear() }
    }
}
