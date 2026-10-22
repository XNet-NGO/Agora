package com.newoether.agora.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * File-private write helpers extracted from [SettingsManager] to keep that source file within the
 * project's handwritten file-size budget. These functions carry the exact behavior of the original
 * inline method bodies; the public [SettingsManager] methods delegate to them with identical
 * signatures so the public API and persisted representation are unchanged.
 */

internal suspend fun writeWebSearchApiKey(
    dataStore: DataStore<Preferences>,
    json: Json,
    provider: String,
    apiKey: String,
) {
    dataStore.edit { prefs ->
        val current = com.newoether.agora.util.SecretCrypto.decrypt(prefs[WEB_SEARCH_API_KEYS_JSON] ?: "{}")
        val map = try { json.decodeFromString<MutableMap<String, String>>(current) } catch (e: Exception) { mutableMapOf() }
        if (apiKey.isBlank()) map.remove(provider) else map[provider] = apiKey
        prefs[WEB_SEARCH_API_KEYS_JSON] = com.newoether.agora.util.SecretCrypto.encrypt(json.encodeToString(map))
    }
}

internal suspend fun writeConversationSettings(
    dataStore: DataStore<Preferences>,
    json: Json,
    conversationId: String,
    settings: ConversationSettings?,
): Map<String, ConversationSettings> {
    var updated: Map<String, ConversationSettings> = emptyMap()
    dataStore.edit { prefs ->
        val map = decodeConversationSettings(prefs, json).toMutableMap()
        if (settings == null || settings.isAllNull()) map.remove(conversationId)
        else map[conversationId] = settings.normalizedServiceTier()
        updated = map.toMap()
        prefs[CONVERSATION_SETTINGS_JSON] = json.encodeToString(map)
    }
    return updated
}

internal suspend fun writeConversationSettingsMap(
    dataStore: DataStore<Preferences>,
    json: Json,
    settings: Map<String, ConversationSettings>,
) {
    val nonEmpty = settings.filterValues { !it.isAllNull() }
        .mapValues { (_, value) -> value.normalizedServiceTier() }
    dataStore.edit { prefs ->
        if (nonEmpty.isEmpty()) {
            prefs.remove(CONVERSATION_SETTINGS_JSON)
        } else {
            prefs[CONVERSATION_SETTINGS_JSON] = json.encodeToString(nonEmpty)
        }
    }
}
