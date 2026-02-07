package `in`.nishantapps.nexusllm.models

class ChatItem(
    val chatId: String?,
    val title: String?,
    val preview: String?,
    val timestamp: Long,
    val messageCount: Int,
    val modelName: String? = null,
    val modelPath: String? = null,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false
)
