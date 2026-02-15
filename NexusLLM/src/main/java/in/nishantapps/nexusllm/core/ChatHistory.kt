package `in`.nishantapps.nexusllm.core

import `in`.nishantapps.nexusllm.models.ChatMessage

class ChatHistory {
    private val messages: MutableList<ChatMessage?> = ArrayList<ChatMessage?>()

    fun add(role: ChatMessage.Role?, content: String?) {
        messages.add(ChatMessage(role, content))
    }

    fun getMessages(): MutableList<ChatMessage?> {
        return messages
    }

    fun clear() {
        messages.clear()
    }
}
