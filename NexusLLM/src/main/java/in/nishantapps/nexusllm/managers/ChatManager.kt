package `in`.nishantapps.nexusllm.managers

import android.content.ContentValues
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.TextView
import `in`.nishantapps.nexusllm.models.ChatItem
import `in`.nishantapps.nexusllm.models.Message
import `in`.nishantapps.nexusllm.utils.SecureStorage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FilenameFilter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import kotlin.Boolean
import kotlin.Comparator
import kotlin.Exception
import kotlin.String
import kotlin.also
import kotlin.plus

/**
 * Manages chat persistence, history, and title animations
 */
class ChatManager(private val context: Context) {
    // Getters and setters
    var currentChatId: String? = null
        private set
    var isChatModified: Boolean = false

    // Chat title typing animation
    private val typingHandler: Handler? = Handler(Looper.getMainLooper())
    private var typingRunnable: Runnable? = null
    var fullChatTitle: String = ""
        private set
    private var typingIndex = 0
    private var showCursor = false
    private var chatTitle: TextView? = null

    private var callback: ChatChangeCallback? = null

    interface ChatChangeCallback {
        fun onChatSaved(chatId: String?)
        fun onChatLoaded(chatId: String?, messages: MutableList<Message?>?, title: String?, modelName: String?, modelPath: String?, modelConfig: Map<String, Any>? = null)
        fun onChatCleared()
        fun onChatTitleUpdated(title: String?)
    }

    fun setCallback(callback: ChatChangeCallback?) {
        this.callback = callback
    }

    fun setChatTitleView(chatTitle: TextView?) {
        this.chatTitle = chatTitle
    }

    /**
     * Updates the chat title
     */
    fun updateChatTitle(title: String) {
        this.fullChatTitle = title
        this.isChatModified = true

        if (chatTitle != null) {
            chatTitle!!.setText(title)
        }

        if (callback != null) {
            callback!!.onChatTitleUpdated(title)
        }
    }

    /**
     * Creates a new chat session with unique ID
     */
    fun createNewChat() {
        // Save current chat if it exists
        if (currentChatId != null && this.isChatModified) {
            saveCurrentChat(null)
        }

        // Generate new chat ID
        currentChatId = "chat_" + System.currentTimeMillis()
        this.isChatModified = false
    }

    /**
     * Helper to read chat file content (Encrypted -> Plain fallback)
     */
    private fun readChatFile(file: File): String {
        return try {
            val encryptedFile = SecureStorage.getEncryptedFile(context, file)
            val inputStream = encryptedFile.openFileInput()
            BufferedReader(InputStreamReader(inputStream)).use { it.readText() }
        } catch (e: Exception) {
            // Fallback to plain text (migration scenario)
            val content = BufferedReader(FileReader(file)).use { it.readText() }
            // Migrate to encrypted immediately
            try {
                writeChatFile(file, content)
            } catch (e: Exception) {
                // Ignore write error during read, but log it
                e.printStackTrace()
            }
            content
        }
    }

    /**
     * Helper to write chat file content (Encrypted)
     */
    private fun writeChatFile(file: File, content: String) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }

        // If file exists and we are writing, we just overwrite.
        // If it was plain text, the new file will be encrypted.
        val encryptedFile = SecureStorage.getEncryptedFile(context, file)

        // Use delete() before writing if you want to ensure no corruption if encryption format differs,
        // but openFileOutput usually handles it.
        // However, EncryptedFile.Builder ensures correct file.
        // Note: EncryptedFile stores IV in the file. Overwriting works fine.

        val outputStream = encryptedFile.openFileOutput()
        OutputStreamWriter(outputStream).use { it.write(content) }
    }

    /**
     * Saves current chat to a JSON file
     */
    fun saveCurrentChat(messages: MutableList<Message>?, modelName: String? = null, modelPath: String? = null, modelConfig: Map<String, Any>? = null) {
        if (currentChatId == null || messages == null || messages.isEmpty()) {
            return
        }

        try {
            // Create chat storage directory
            val chatDir = File(context.getFilesDir(), CHAT_STORAGE_DIR)
            if (!chatDir.exists()) {
                chatDir.mkdirs()
            }

            // Create JSON object for chat
            val chatData = JSONObject()

            // Preserve flags and existing data if file exists
            val chatFile = File(chatDir, currentChatId + ".json")
            var oldData: JSONObject? = null
            if (chatFile.exists()) {
                try {
                    val content = readChatFile(chatFile)
                    oldData = JSONObject(content)

                    if (oldData.has("isPinned")) chatData.put("isPinned", oldData.getBoolean("isPinned"))
                    if (oldData.has("isArchived")) chatData.put("isArchived", oldData.getBoolean("isArchived"))
                } catch (e: Exception) {
                    // Ignore read errors, proceed with new
                }
            }

            chatData.put("chatId", currentChatId)
            chatData.put("timestamp", System.currentTimeMillis())
            chatData.put("title", if (fullChatTitle.isEmpty()) "New Chat" else fullChatTitle)
            if (modelName != null) chatData.put("modelName", modelName)
            if (modelPath != null) chatData.put("modelPath", modelPath)

            // Save model configuration
            if (modelConfig != null) {
                val configJson = JSONObject()
                for ((k, v) in modelConfig) {
                    configJson.put(k, v)
                }
                chatData.put("modelConfig", configJson)
            } else if (oldData != null && oldData.has("modelConfig")) {
                chatData.put("modelConfig", oldData.getJSONObject("modelConfig"))
            }

            // Convert messages to JSON array
            val messagesArray = JSONArray()
            for (message in messages) {
                val messageObj = JSONObject()
                messageObj.put("text", message.text)
                messageObj.put("isUser", message.isUser)
                messageObj.put("timestamp", System.currentTimeMillis())

                // Add AI response metadata if available
                if (!message.isUser) {
                    messageObj.put("responseTime", message.responseTime)
                    messageObj.put("firstTokenTime", message.firstTokenTime)
                    messageObj.put("prefillSpeed", message.prefillSpeed)
                    messageObj.put("decodeSpeed", message.decodeSpeed)
                    messageObj.put("latency", message.latency)

                    if (message.thinkingDuration > 0) {
                        messageObj.put("thinkingDuration", message.thinkingDuration)
                    }
                    if (message.thinkingContent != null) {
                        messageObj.put("thinkingContent", message.thinkingContent)
                    }
                }

                messagesArray.put(messageObj)
            }
            chatData.put("messages", messagesArray)

            // Save to file (Encrypted)
            writeChatFile(chatFile, chatData.toString(2))

            this.isChatModified = false

            if (callback != null) {
                callback!!.onChatSaved(currentChatId)
            }
        } catch (e: JSONException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /**
     * Loads a chat from file by chat ID
     */
    fun loadChatFromFile(chatId: String?) {
        try {
            val chatDir = File(context.getFilesDir(), CHAT_STORAGE_DIR)
            val chatFile = File(chatDir, chatId + ".json")

            if (!chatFile.exists()) {
                return
            }

            // Read file content (Encrypted with fallback)
            val content = readChatFile(chatFile)

            // Parse JSON
            val chatData = JSONObject(content)
            val title = chatData.optString("title", "")
            val modelName = chatData.optString("modelName", null)
            val modelPath = chatData.optString("modelPath", null)
            val messagesArray = chatData.getJSONArray("messages")

            var modelConfig: MutableMap<String, Any>? = null
            if (chatData.has("modelConfig")) {
                val configJson = chatData.getJSONObject("modelConfig")
                modelConfig = HashMap()
                val keys = configJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    modelConfig[key] = configJson.get(key)
                }
            }

            // Load messages
            val messages: MutableList<Message?> = ArrayList<Message?>()
            for (i in 0..<messagesArray.length()) {
                val messageObj = messagesArray.getJSONObject(i)
                val text = messageObj.getString("text")
                val isUser = messageObj.getBoolean("isUser")

                val message = Message(text, isUser)

                // Load AI response metadata if available
                if (!isUser) {
                    message.responseTime = messageObj.optLong("responseTime", 0)
                    message.firstTokenTime = messageObj.optDouble("firstTokenTime", 0.0)
                    message.prefillSpeed = messageObj.optDouble("prefillSpeed", 0.0)
                    message.decodeSpeed = messageObj.optDouble("decodeSpeed", 0.0)
                    message.latency = messageObj.optDouble("latency", 0.0)
                    message.thinkingDuration = messageObj.optLong("thinkingDuration", 0)
                    if (messageObj.has("thinkingContent")) {
                        message.thinkingContent = messageObj.getString("thinkingContent")
                    }
                    message.isDone = true // Loaded messages are complete
                }

                messages.add(message)
            }

            currentChatId = chatId
            this.isChatModified = false
            fullChatTitle = title

            if (callback != null) {
                callback!!.onChatLoaded(chatId, messages, title, modelName, modelPath, modelConfig)
            }

            // Update chat title if available
            if (!title.isEmpty() && chatTitle != null) {
                chatTitle!!.post(Runnable {
                    chatTitle!!.setText(title)
                    chatTitle!!.setVisibility(TextView.VISIBLE)
                })
            }
        } catch (e: JSONException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val savedChats: MutableList<String?>
        /**
         * Gets list of all saved chats
         */
        get() {
            val chatIds: MutableList<String?> =
                ArrayList<String?>()

            val chatDir =
                File(context.getFilesDir(), CHAT_STORAGE_DIR)
            if (chatDir.exists() && chatDir.isDirectory()) {
                val chatFiles =
                    chatDir.listFiles(FilenameFilter { dir: File?, name: String? ->
                        name!!.endsWith(".json")
                    })
                if (chatFiles != null) {
                    for (file in chatFiles) {
                        val chatId = file.getName().replace(".json", "")
                        chatIds.add(chatId)
                    }
                }
            }

            // Sort by creation time (newest first)
            chatIds.sortWith(Comparator { a: String?, b: String? ->
                val timeA = a!!.substring(5).toLong() // Remove "chat_" prefix
                val timeB = b!!.substring(5).toLong()
                // Use compareTo for Long comparison in Kotlin
                timeB.compareTo(timeA)
            })

            return chatIds
        }

    /**
     * Loads chat history and returns chat items
     */
    fun loadChatHistory(): MutableList<ChatItem> {
        val chatItems: MutableList<ChatItem> = ArrayList<ChatItem>()

        try {
            val savedChats = this.savedChats

            for (chatId in savedChats) {
                val chatDir = File(context.getFilesDir(), CHAT_STORAGE_DIR)
                val chatFile = File(chatDir, chatId + ".json")

                if (chatFile.exists()) {
                    // Read basic chat info (Encrypted with fallback)
                    val content = readChatFile(chatFile)

                    val chatData = JSONObject(content)
                    val title = chatData.optString("title", "New Chat")
                    val timestamp = chatData.optLong("timestamp", 0)
                    val modelName = chatData.optString("modelName", null)
                    val modelPath = chatData.optString("modelPath", null)
                    val isPinned = chatData.optBoolean("isPinned", false)
                    val isArchived = chatData.optBoolean("isArchived", false)

                    val messagesArray = chatData.optJSONArray("messages")

                    var preview = ""
                    var messageCount = 0

                    if (messagesArray != null && messagesArray.length() > 0) {
                        messageCount = messagesArray.length()
                        // Get first user message as preview
                        for (i in 0..<messagesArray.length()) {
                            val msgObj = messagesArray.getJSONObject(i)
                            if (msgObj.optBoolean("isUser", false)) {
                                preview = msgObj.optString("text", "")
                                break
                            }
                        }
                    }

                    val chatItem: ChatItem =
                        ChatItem(chatId, title, preview, timestamp, messageCount, modelName, modelPath, isPinned, isArchived)
                    chatItems.add(chatItem)
                }
            }

            // Sort: Pinned first, then normal, then Archived, all sorted by timestamp within groups
            chatItems.sortWith(Comparator { a, b ->
                // 1. Pinned status
                if (a.isPinned != b.isPinned) {
                    return@Comparator if (a.isPinned) -1 else 1
                }

                // 2. Archived status (Non-archived first)
                if (a.isArchived != b.isArchived) {
                    return@Comparator if (a.isArchived) 1 else -1
                }

                // 3. Timestamp (Newest first)
                b.timestamp.compareTo(a.timestamp)
            })

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return chatItems
    }

    private fun updateChatMetadata(chatId: String?, update: (JSONObject) -> Unit) {
        if (chatId == null) return
        try {
            val chatDir = File(context.filesDir, CHAT_STORAGE_DIR)
            val chatFile = File(chatDir, "$chatId.json")
            if (!chatFile.exists()) return

            // Read (Encrypted with fallback)
            val content = readChatFile(chatFile)

            val chatData = JSONObject(content)
            update(chatData)

            // Write (Encrypted)
            writeChatFile(chatFile, chatData.toString(2))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun renameChat(chatId: String?, newTitle: String) {
        updateChatMetadata(chatId) { json ->
            json.put("title", newTitle)
        }
    }

    fun pinChat(chatId: String?, isPinned: Boolean) {
        updateChatMetadata(chatId) { json ->
            json.put("isPinned", isPinned)
        }
    }

    fun archiveChat(chatId: String?, isArchived: Boolean) {
        updateChatMetadata(chatId) { json ->
            json.put("isArchived", isArchived)
        }
    }

    /**
     * Deletes a saved chat file
     */
    fun deleteChatFile(chatId: String?) {
        try {
            val chatDir = File(context.getFilesDir(), CHAT_STORAGE_DIR)
            val chatFile = File(chatDir, chatId + ".json")

            if (chatFile.exists()) {
                val deleted = chatFile.delete()
            }
        } catch (e: Exception) {
            Log.e(ContentValues.TAG, "Error deleting chat file: " + e.message)
        }
    }

    /**
     * Clears all saved chats
     */
    fun clearAllChats() {
        try {
            val chatDir = File(context.getFilesDir(), CHAT_STORAGE_DIR)
            if (chatDir.exists() && chatDir.isDirectory()) {
                val chatFiles = chatDir.listFiles(FilenameFilter { dir: File?, name: String? ->
                    name!!.endsWith(".json")
                })
                if (chatFiles != null) {
                    for (file in chatFiles) {
                        file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(ContentValues.TAG, "Error clearing all chats: " + e.message)
        }
    }

    /**
     * Updates chat title with first message (truncated to 17 characters) with typing animation
     */
    fun generateChatTitleFromMessage(firstMessage: String?) {
        if (chatTitle != null && firstMessage != null && !firstMessage.trim { it <= ' ' }
                .isEmpty()) {
            // Cancel any existing typing animation
            stopTypingAnimation()

            // Prepare the title text
            var title = firstMessage.trim { it <= ' ' }
            if (title.length > 17) {
                title = title.substring(0, 17) + "..."
            }

            fullChatTitle = title
            typingIndex = 0

            // Show the chat title container
            chatTitle!!.post(Runnable {
                chatTitle!!.setVisibility(TextView.VISIBLE)
                chatTitle!!.setText("") // Start with empty text
            })

            // Start typing animation
            startTypingAnimation()

            if (callback != null) {
                callback!!.onChatTitleUpdated(fullChatTitle)
            }
        }
    }

    /**
     * Starts the typing animation for chat title
     */
    private fun startTypingAnimation() {
        typingRunnable = object : Runnable {
            override fun run() {
                if (typingIndex <= fullChatTitle.length && chatTitle != null) {
                    // Update text with current characters
                    var currentText = fullChatTitle.substring(0, typingIndex)

                    // Add blinking cursor during typing
                    if (typingIndex < fullChatTitle.length) {
                        showCursor = !showCursor
                        currentText += (if (showCursor) "|" else "")
                    }

                    val finalText = currentText
                    chatTitle!!.post(Runnable { chatTitle!!.setText(finalText) })

                    if (typingIndex < fullChatTitle.length) {
                        // Still typing - continue animation
                        if (showCursor) {
                            // Just blinked cursor, advance to next character
                            typingIndex++
                            showCursor = false
                            // Vary typing speed slightly for more natural feel
                            val delay =
                                100 + (Math.random() * 50).toInt() // 100-150ms per character
                            typingHandler!!.postDelayed(this, delay.toLong())
                        } else {
                            // Show cursor for a bit
                            val blinkDelay = 150
                            typingHandler!!.postDelayed(this, blinkDelay.toLong())
                        }
                    } else {
                        // Typing finished, show final text without cursor
                        chatTitle!!.post(Runnable { chatTitle!!.setText(fullChatTitle) })
                    }
                }
            }
        }

        // Start with a small initial delay
        typingHandler!!.postDelayed(typingRunnable!!, 300)
    }

    /**
     * Stops the typing animation and shows full title
     */
    fun stopTypingAnimation() {
        if (typingRunnable != null) {
            typingHandler!!.removeCallbacks(typingRunnable!!)
            typingRunnable = null
        }

        if (chatTitle != null && !fullChatTitle.isEmpty()) {
            chatTitle!!.post(Runnable { chatTitle!!.setText(fullChatTitle) })
        }
    }

    /**
     * Clears current chat state
     */
    fun clearCurrentChat() {
        stopTypingAnimation()
        if (chatTitle != null) {
            chatTitle!!.post(Runnable { chatTitle!!.setVisibility(TextView.GONE) })
        }
        fullChatTitle = ""
        typingIndex = 0
        showCursor = false
        currentChatId = null
        this.isChatModified = false

        if (callback != null) {
            callback!!.onChatCleared()
        }
    }

    fun cleanup() {
        stopTypingAnimation()
        if (typingHandler != null) {
            typingHandler.removeCallbacksAndMessages(null)
        }
    }

    companion object {
        private const val CHAT_STORAGE_DIR = "saved_chats"
    }
}
