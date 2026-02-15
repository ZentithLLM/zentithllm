package `in`.nishantapps.nexusllm.models

class ChatMessage // Primary constructor
// Convenience constructor: uses current time
@JvmOverloads constructor(
    val role: Role?, // Accessors for adapter and other code
    var text: String?, val timestamp: Long = System.currentTimeMillis(),
    var isThinkingExpanded: Boolean = false,
    var thinkingDuration: Long = 0,
    var isGenerating: Boolean = false
) {
    enum class Role {
        SYSTEM,
        USER,
        ASSISTANT
    }
}
