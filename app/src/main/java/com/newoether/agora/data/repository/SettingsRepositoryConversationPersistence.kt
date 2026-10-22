package com.newoether.agora.data.repository

import com.newoether.agora.data.SettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * File-private persistence helpers extracted from [SettingsRepository] to keep that
 * file under the enforced source-size limit. These are same-package top-level
 * functions (not extension functions on any public type), so no public/internal
 * member signature on [SettingsRepository] changed and no call site needs new
 * imports. Behavior is byte-for-byte identical to the former private methods.
 */
internal suspend fun persistConversationSettingsWrite(
    settingsManager: SettingsManager,
    state: ConversationSettingsState,
    writeMutex: Mutex,
    touchConversationData: suspend (String) -> Unit,
    write: ConversationSettingsWrite,
) {
    writeMutex.withLock {
        if (!state.isLatest(write)) return@withLock
        try {
            val persisted = settingsManager.saveConversationSettings(
                conversationId = write.conversationId,
                settings = write.settings,
            )
            touchConversationData(write.conversationId)
            state.complete(write, persisted)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val persisted = runCatching {
                settingsManager.conversationSettings.first()
            }.getOrNull()
            state.fail(write, persisted)
            throw error
        }
    }
}
