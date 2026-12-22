package com.phoneuse.auth

import com.phoneuse.i18n.tr
import com.phoneuse.model.ModelAuth

/** OpenAI Responses API credentials for a user-configured compatible endpoint. */
class CompatibleResponsesAuth(
    override val baseUrl: String,
    private val key: String,
) : ModelAuth {
    override val unauthorizedMessage = tr("Check the API key for this server", "이 서버의 API 키를 확인해 주세요")
    override suspend fun headers() = if (key.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer $key")
    override suspend fun onUnauthorized() = false
}
