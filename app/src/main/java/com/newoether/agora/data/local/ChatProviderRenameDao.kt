package com.newoether.agora.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * Provider-identity rename queries extracted from [ChatDao] to keep the aggregate DAO within the
 * project's handwritten Kotlin source-size budget. They are composed into [ChatDao] via interface
 * inheritance, so Room generates them as part of the same DAO implementation and the cross-DAO
 * calls in [renameConfiguredProviderModelReferences] resolve against the same instance.
 */
@Dao
interface ChatProviderRenameDao : ChatAutomationDao, NewChatPersistDao {
    @Query(
        """
        UPDATE conversations
        SET modelId = :newProvider || substr(modelId, length(:oldProvider) + 1),
            dataChangedAt = MAX(dataChangedAt + 1, :at)
        WHERE substr(modelId, 1, length(:oldProvider) + 1) = :oldProvider || ':'
        """
    )
    suspend fun renameConversationProviderModelReferences(
        oldProvider: String,
        newProvider: String,
        at: Long,
    ): Int

    /** Marks conversations whose messages name [oldProvider] before those names are rewritten. */
    @Query(
        """
        UPDATE conversations
        SET dataChangedAt = MAX(dataChangedAt + 1, :at)
        WHERE id IN (
            SELECT conversationId FROM messages
            WHERE substr(modelName, 1, length(:oldProvider) + 1) = :oldProvider || ':'
        )
        """
    )
    suspend fun touchConversationsWithMessageProvider(oldProvider: String, at: Long): Int

    @Query(
        """
        UPDATE new_chat_persist
        SET modelId = :newProvider || substr(modelId, length(:oldProvider) + 1)
        WHERE id = 0
          AND substr(modelId, 1, length(:oldProvider) + 1) = :oldProvider || ':'
        """
    )
    suspend fun renameNewChatProviderModelReference(
        oldProvider: String,
        newProvider: String,
    ): Int

    @Query(
        """
        UPDATE messages
        SET modelName = :newProvider || substr(modelName, length(:oldProvider) + 1)
        WHERE substr(modelName, 1, length(:oldProvider) + 1) = :oldProvider || ':'
        """
    )
    suspend fun renameMessageProviderModelReferences(
        oldProvider: String,
        newProvider: String,
    ): Int

    @Transaction
    suspend fun renameConfiguredProviderModelReferences(oldProvider: String, newProvider: String) {
        val at = System.currentTimeMillis()
        renameConversationProviderModelReferences(oldProvider, newProvider, at)
        renameNewChatProviderModelReference(oldProvider, newProvider)
        renameTaskProviderModelReferences(oldProvider, newProvider)
        touchConversationsWithMessageProvider(oldProvider, at)
        renameMessageProviderModelReferences(oldProvider, newProvider)
    }
}
