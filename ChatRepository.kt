// ChatRepository.kt
package com.clawdbot.data.repository

import com.clawdbot.data.api.ClawdBotApiService
import com.clawdbot.data.model.ChatRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String
) {

    /**
     * Streams the AI response via SSE (Server-Sent Events).
     * Emits each token chunk as it arrives so the UI can update in real-time.
     */
    fun streamMessage(userMessage: String): Flow<String> = flow {
        val request = Request.Builder()
            .url("${baseUrl}/api/v1/chat/stream")
            .post(
                okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("application/json"),
                    """{"message": "${userMessage.replace("\"", "\\\"")}"}"""
                )
            )
            .addHeader("Authorization", "Bearer ${getAuthToken()}")
            .addHeader("Accept", "text/event-stream")
            .build()

        val response = okHttpClient.newCall(request).execute()

        if (!response.isSuccessful) {
            emit("❌ Server error: ${response.code()}")
            return@flow
        }

        val reader = BufferedReader(InputStreamReader(response.body()!!.byteStream()))

        var line: String?
        while (reader.readLine().also { line = it } != null) {
            val currentLine = line ?: continue
            // SSE format: "data: <content>"
            if (currentLine.startsWith("data: ")) {
                val data = currentLine.removePrefix("data: ")
                emit(data)
                if (data == "[DONE]") break
            }
        }
        response.body()?.close()
    }.flowOn(Dispatchers.IO)

    private fun getAuthToken(): String {
        // In production: retrieve from encrypted SharedPreferences / DataStore
        return "stored_jwt_token_here"
    }
}
