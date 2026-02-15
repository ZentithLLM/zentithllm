package `in`.nishantapps.nexusllm.core

import `in`.nishantapps.nexusllm.models.ChatMessage

object PromptNormalizer {
    val SYSTEM_PROMPT: String = "You are ZentithLLM, an offline and private AI assistant. " +
            "Be helpful, concise, and accurate."

    fun buildPrompt(history: MutableList<ChatMessage>): String {
        val sb = StringBuilder()

        sb.append("System:\n")
        sb.append(SYSTEM_PROMPT).append("\n\n")

        for (msg in history) {
            when (msg.role) {
                ChatMessage.Role.USER -> sb.append("User:\n")
                ChatMessage.Role.ASSISTANT -> sb.append("Assistant:\n")
                else -> continue
            }
            sb.append(msg.text).append("\n\n")
        }

        sb.append("Assistant:\n")
        return sb.toString()
    }
}
