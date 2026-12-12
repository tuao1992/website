package com.weldrite.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
)

/** Details the user chooses to save so forms arrive pre-filled. Stored only on the device. */
data class Profile(
    val name: String = "",
    val company: String = "",
    val phone: String = "",
    val email: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val role: String = "",
) {
    val isEmpty: Boolean get() = listOf(name, company, phone, email, city, state, pincode, role).all { it.isBlank() }
}

/** When the cached catalogue was last confirmed against the website, and where it came from. */
data class CatalogFreshness(val updatedAtMillis: Long, val fromLiveSite: Boolean)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "weldrite_preferences")

class UserPreferences(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.dataStore)

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            themeMode = p[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            notificationsEnabled = p[NOTIFICATIONS] ?: true,
        )
    }.distinctUntilChanged()

    val profile: Flow<Profile> = store.data.map { p ->
        Profile(
            name = p[NAME].orEmpty(), company = p[COMPANY].orEmpty(), phone = p[PHONE].orEmpty(),
            email = p[EMAIL].orEmpty(), city = p[CITY].orEmpty(), state = p[STATE].orEmpty(),
            pincode = p[PINCODE].orEmpty(), role = p[ROLE].orEmpty(),
        )
    }.distinctUntilChanged()

    /** True once the user answered (or dismissed) the in-app notification prompt. */
    val notificationPromptDone: Flow<Boolean> = store.data.map { it[NOTIFICATION_PROMPT_DONE] ?: false }.distinctUntilChanged()

    suspend fun setNotificationPromptDone() = store.edit { it[NOTIFICATION_PROMPT_DONE] = true }

    val recentSearches: Flow<List<String>> = store.data
        .map { p -> p[RECENT_SEARCHES]?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty() }
        .distinctUntilChanged()

    val catalogFreshness: Flow<CatalogFreshness?> = store.data.map { p ->
        p[CATALOG_UPDATED_AT]?.let { CatalogFreshness(it, p[CATALOG_LIVE] ?: false) }
    }.distinctUntilChanged()

    suspend fun catalogFreshnessNow(): CatalogFreshness? = catalogFreshness.first()

    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[THEME] = mode.name }

    suspend fun setNotificationsEnabled(enabled: Boolean) = store.edit { it[NOTIFICATIONS] = enabled }

    suspend fun saveProfile(profile: Profile) = store.edit { p ->
        p[NAME] = profile.name.trim(); p[COMPANY] = profile.company.trim(); p[PHONE] = profile.phone.trim()
        p[EMAIL] = profile.email.trim(); p[CITY] = profile.city.trim(); p[STATE] = profile.state.trim()
        p[PINCODE] = profile.pincode.trim(); p[ROLE] = profile.role.trim()
    }

    suspend fun clearProfile() = store.edit { p -> listOf(NAME, COMPANY, PHONE, EMAIL, CITY, STATE, PINCODE, ROLE).forEach(p::remove) }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim().replace(SEPARATOR, " ")
        if (clean.length < 2) return
        store.edit { p ->
            val current = p[RECENT_SEARCHES]?.split(SEPARATOR).orEmpty()
            p[RECENT_SEARCHES] = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) })
                .take(MAX_RECENT).joinToString(SEPARATOR)
        }
    }

    suspend fun clearRecentSearches() = store.edit { it.remove(RECENT_SEARCHES) }

    suspend fun setCatalogFreshness(freshness: CatalogFreshness) = store.edit {
        it[CATALOG_UPDATED_AT] = freshness.updatedAtMillis
        it[CATALOG_LIVE] = freshness.fromLiveSite
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_PROMPT_DONE = booleanPreferencesKey("notification_prompt_done")
        val NAME = stringPreferencesKey("profile_name")
        val COMPANY = stringPreferencesKey("profile_company")
        val PHONE = stringPreferencesKey("profile_phone")
        val EMAIL = stringPreferencesKey("profile_email")
        val CITY = stringPreferencesKey("profile_city")
        val STATE = stringPreferencesKey("profile_state")
        val PINCODE = stringPreferencesKey("profile_pincode")
        val ROLE = stringPreferencesKey("profile_role")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val CATALOG_UPDATED_AT = longPreferencesKey("catalog_updated_at")
        val CATALOG_LIVE = booleanPreferencesKey("catalog_from_live_site")
        const val SEPARATOR = "\u001F"
        const val MAX_RECENT = 8
    }
}
