// ChatViewModel.kt
package com.clawdbot.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clawdbot.data.model.ChatMessage
import com.clawdbot.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    private val _messages  = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun sendMessage(userText: String) {
        viewModelScope.launch {
            // 1. Add user message immediately
            addMessage(ChatMessage(role = "user", content = userText))

            // 2. Add placeholder bot message (will be updated as stream comes in)
            val botMsgId = UUID.randomUUID().toString()
            addMessage(ChatMessage(id = botMsgId, role = "assistant", content = ""))
            _isLoading.value = true

            // 3. Stream the response token-by-token
            repository.streamMessage(userText)
                .catch { e ->
                    updateBotMessage(botMsgId, "❌ Error: ${e.message}")
                }
                .collect { chunk ->
                    if (chunk == "[DONE]") {
                        _isLoading.value = false
                    } else {
                        appendToBotMessage(botMsgId, chunk)
                    }
                }

            _isLoading.value = false
        }
    }

    private fun addMessage(message: ChatMessage) {
        _messages.update { it + message }
    }

    private fun updateBotMessage(id: String, content: String) {
        _messages.update { msgs ->
            msgs.map { if (it.id == id) it.copy(content = content) else it }
        }
    }

    private fun appendToBotMessage(id: String, chunk: String) {
        _messages.update { msgs ->
            msgs.map {
                if (it.id == id) it.copy(content = it.content + chunk)
                else it
            }
        }
    }
}
