package `in`.nishantapps.nexusllm.activities

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.LinearLayoutCompat
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.play.core.splitcompat.SplitCompat
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.ChatAdapter
import `in`.nishantapps.nexusllm.adapters.ChatHistoryAdapter
import `in`.nishantapps.nexusllm.managers.ChatManager
import `in`.nishantapps.nexusllm.managers.ModelManager
import `in`.nishantapps.nexusllm.models.ChatItem
import `in`.nishantapps.nexusllm.models.ChatMessage
import `in`.nishantapps.nexusllm.models.Message
import io.aatricks.llmedge.SmolLM
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

class ChatActivity : AppCompatActivity() {
    private val llmExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeGeneration: Future<*>? = null
    private var userPrompt: TextInputEditText? = null
    private var messageSendCardView: CardView? = null
    private var modelChooseCardView: CardView? = null
    private var drawerLayout: DrawerLayout? = null
    private var chatsRecyclerView: RecyclerView? = null
    private var chatRecycleView: RecyclerView? = null
    private var chatAdapter: ChatAdapter? = null
    private var chatHistoryAdapter: ChatHistoryAdapter? = null
    // Remove local smol instance
    // private val smol = SmolLM(useVulkan = true)
    private var isModelLoaded = false
    private var chatManager: ChatManager? = null
    private var menuIcon: ImageView? = null
    private var welcomeImage: ImageView? = null
    private var welcomeText: TextView? = null
    private var privacyText: TextView? = null
    private var inputContainer: CardView? = null
    private var llama_model_name: TextView? = null
    private var aiChatTitle: TextView? = null
    private val recordingHandler = Handler(Looper.getMainLooper())
    private val playbackHandler = Handler(Looper.getMainLooper())
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null

    // Model info persistence
    private var currentModelId: String? = null
    private var currentModelLocalPath: String? = null
    private var currentModelName: String? = null

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        SplitCompat.installActivity(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(R.layout.activity_chat)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById<View>(R.id.main)!!,
            OnApplyWindowInsetsListener { v: View?, insets: WindowInsetsCompat? ->
                val systemBars = insets!!.getInsets(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
                )
                v!!.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            })

        initViews()
        setupChatList()
        setupDrawer()

        // Get model data passed from the previous selection activity
        val intent = getIntent()
        val modelId = intent.getStringExtra("model_id")
        val modelLocalPath = intent.getStringExtra("model_local_path")
        val modelFileName = if (modelLocalPath != null) File(modelLocalPath).getName() else null
        val modelName = intent.getStringExtra("model_name") ?: "Choose a model"

        this.currentModelId = modelId
        this.currentModelLocalPath = modelLocalPath
        this.currentModelName = modelName

        // Initialize ChatManager
        chatManager = ChatManager(this)
        chatManager?.setChatTitleView(aiChatTitle)
        chatManager?.createNewChat()
        chatManager?.setCallback(object : ChatManager.ChatChangeCallback {
            override fun onChatSaved(chatId: String?) {
                loadChatHistory()
            }

            override fun onChatLoaded(chatId: String?, messages: MutableList<Message?>?, title: String?, modelName: String?, modelPath: String?) {
                 if (messages != null) {
                     chatAdapter?.clear()
                     for (m in messages) {
                         if (m != null) {
                             val role = if (m.isUser) ChatMessage.Role.USER else ChatMessage.Role.ASSISTANT
                             val cm = ChatMessage(role, m.text)
                             if (!m.isUser) {
                                 cm.thinkingDuration = m.responseTime // Assuming responseTime maps to thinking duration loosely or just load it
                                 // Ideally pass other metrics too if UI needs them
                             }
                             chatAdapter?.addMessage(cm)
                         }
                     }

                     // Handle model switch if needed
                     if (modelPath != null && modelPath != currentModelLocalPath) {
                         // Warn user or reload model?
                         // For now just toast
                         Toast.makeText(this@ChatActivity, "This chat used model: $modelName", Toast.LENGTH_LONG).show()
                         // Optionally: currentModelLocalPath = modelPath; currentModelName = modelName
                     }
                 }
            }

            override fun onChatCleared() {
                chatManager?.createNewChat()
            }

            override fun onChatTitleUpdated(title: String?) {
                aiChatTitle?.text = title
            }
        })

        // Pass thinking setting to Adapter
        val isThinkingEnabled = intent.getBooleanExtra("thinking", false)
        chatAdapter?.setThinkingEnabled(isThinkingEnabled)

        if (modelLocalPath != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    // Check if already loaded
                    if (ModelManager.isModelLoaded(modelLocalPath)) {
                        isModelLoaded = true
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@ChatActivity, "Model already loaded", Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }

                    // Check available memory
                    val actManager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                    val memInfo = android.app.ActivityManager.MemoryInfo()
                    actManager.getMemoryInfo(memInfo)
                    val availMb = memInfo.availMem / (1024 * 1024)

                    // Check model size heuristic
                    val modelFile = File(modelLocalPath)
                    val modelSizeMb = modelFile.length() / (1024 * 1024)

                    if (availMb < modelSizeMb + 500) {
                         withContext(Dispatchers.Main) {
                             Toast.makeText(this@ChatActivity, "Warning: Low RAM for this model (${availMb}MB avail)", Toast.LENGTH_LONG).show()
                         }
                    }

                    // Dynamic context size adjustment
                    val contextSize = when {
                        availMb > 8000 -> 16384L
                        availMb > 4000 -> 8192L
                        availMb > 2000 -> 4096L
                        else -> 2048L
                    }

                    //claculate reasoning budget based on available memory
                    val reasoningBudget = when {
                        availMb > 8000 -> 2048
                        availMb > 4000 -> 1024
                        availMb > 2000 -> 512
                        else -> 256
                    }

                    val params = SmolLM.InferenceParams(
                        contextSize = contextSize,
                        storeChats = false,
                        thinkingMode = if (intent.getBooleanExtra("thinking", false)) SmolLM.ThinkingMode.DEFAULT else SmolLM.ThinkingMode.DISABLED,
                        reasoningBudget = if (intent.getBooleanExtra("thinking", false)) reasoningBudget else 0,
                        temperature = intent.getFloatExtra("temperature", 0.7f)
                    )
                    Log.d("ChatActivity", "Loading model with params: $params")

                    // Use ModelManager
                    ModelManager.load(modelLocalPath, params)

                    isModelLoaded = true
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ChatActivity, "Model loaded (ctx: $contextSize)", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.e("ChatActivity", "Failed to load model", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ChatActivity, "Failed to load model: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        messageSendCardView!!.setOnClickListener(View.OnClickListener { v: View? ->
            sendPrompt()
        })
        //trunacate the model name to 15 characters if model character is more than 15
        if (modelName.length > 15) {
            llama_model_name!!.setText(modelName.substring(0, 15) + "...")
        }else{
            llama_model_name!!.setText(modelName)
        }

    }

    private fun saveChat() {
        if (chatAdapter == null || chatAdapter!!.itemCount == 0) return

        val messages = ArrayList<Message>()
        for (i in 0 until chatAdapter!!.itemCount) {
            val cm = chatAdapter!!.getMessage(i)
            if (cm != null) {
                val m = Message(cm.text, cm.role == ChatMessage.Role.USER)
                // Map metrics if needed
                if (cm.role != ChatMessage.Role.USER) {
                    m.responseTime = cm.thinkingDuration
                }
                messages.add(m)
            }
        }

        chatManager?.isChatModified = true
        chatManager?.saveCurrentChat(messages, currentModelName, currentModelLocalPath)
    }

    private fun sendPrompt() {
        val prompt = userPrompt?.text?.toString()?.trim() ?: ""
        if (prompt.isEmpty()) return

        if (!isModelLoaded) {
            Toast.makeText(this, "Model not loaded yet", Toast.LENGTH_SHORT).show()
            return
        }

        if (chatAdapter?.itemCount == 0) {
            chatManager?.generateChatTitleFromMessage(prompt)
        }

        addMessageToChat("user", prompt)
        userPrompt?.setText("")

        val botMessagePosition = addMessageToChat("bot", "...")
        var accumulatedResponse = ""
        val generationStartTime = System.currentTimeMillis()
        var thinkingFinishTime = 0L

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("ChatActivity", "AI starting to generate for prompt: $prompt")

                // Save chat with user message
                withContext(Dispatchers.Main) {
                    saveChat()
                }

                ModelManager.smol.addUserMessage(prompt)

                ModelManager.smol.getResponseAsFlow(prompt).collect { newToken ->
                    accumulatedResponse += newToken
                    Log.d("LLMRESPONSE", accumulatedResponse) // Optional logging

                    if (thinkingFinishTime == 0L && accumulatedResponse.contains("</think>")) {
                        thinkingFinishTime = System.currentTimeMillis()
                    }

                    val duration = if (thinkingFinishTime > 0L) thinkingFinishTime - generationStartTime else 0L

                    withContext(Dispatchers.Main) {
                        updateBotMessage(botMessagePosition, accumulatedResponse, duration)
                    }
                }

                Log.d("ChatActivity", "AI Response received: $accumulatedResponse")
                withContext(Dispatchers.Main) {
                    Log.i("ChatActivity", "Response Generation finished")
                    // Save chat with bot response
                    saveChat()
                }
            } catch (e: Exception) {
                Log.e("ChatActivity", "Error during generation", e)

                withContext(Dispatchers.Main) {
                    updateBotMessage(botMessagePosition, "Error: ${e.message}")
                }
            }
        }
    }

    private fun addMessageToChat(sender: String?, message: String?): Int {
        if (welcomeImage!!.getVisibility() == View.VISIBLE) {
            welcomeImage!!.setVisibility(View.GONE)
            welcomeText!!.setVisibility(View.GONE)
            privacyText!!.setVisibility(View.GONE)

            // Move input area to bottom and remove margins/radius
            if (inputContainer!!.getLayoutParams() is ConstraintLayout.LayoutParams) {
                val params = inputContainer!!.getLayoutParams() as ConstraintLayout.LayoutParams
                params.topToTop = ConstraintLayout.LayoutParams.UNSET
                params.setMargins(0, 0, 0, 0)
                inputContainer!!.setLayoutParams(params)
                inputContainer!!.setBackgroundResource(R.drawable.bg_input_area_top_rounded)
            }
        }

        val role = if ("user".equals(
                sender,
                ignoreCase = true
            )
        ) ChatMessage.Role.USER else ChatMessage.Role.ASSISTANT
        val chatMessage = ChatMessage(role, message)
        chatAdapter?.addMessage(chatMessage)

        val position = (chatAdapter?.itemCount ?: 0) - 1
        chatRecycleView!!.scrollToPosition(position)
        return position
    }

    private fun updateBotMessage(position: Int, newMessage: String?, duration: Long = 0) {
        val message = chatAdapter?.getMessage(position)
        if (message != null) {
            message.text = newMessage
            if (duration > 0) {
                message.thinkingDuration = duration
            }
            chatAdapter!!.updateMessage(position, message)
        }
    }

    // ==================== UI INITIALIZATION ====================
    private fun initViews() {
        chatManager = ChatManager(this)
        userPrompt = findViewById<TextInputEditText>(R.id.userPrompt)
        messageSendCardView = findViewById<CardView>(R.id.messageSendCardView)
        modelChooseCardView = findViewById<CardView>(R.id.modelChooseCardView)
        drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)
        chatsRecyclerView = findViewById<RecyclerView>(R.id.chats_recycler_view)
        chatRecycleView = findViewById<RecyclerView>(R.id.chatRecycleView)
        menuIcon = findViewById<ImageView>(R.id.imageView14)
        welcomeImage = findViewById<ImageView>(R.id.imageView16)
        welcomeText = findViewById<TextView>(R.id.textView18)
        privacyText = findViewById<TextView>(R.id.textView21)
        inputContainer = findViewById<CardView>(R.id.cardView4)
        llama_model_name = findViewById<TextView>(R.id.llama_model_name)
        aiChatTitle = findViewById<TextView>(R.id.ai_chat_title)


        userPrompt!!.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                messageSendCardView!!.setVisibility(if (s.length == 0) View.GONE else View.VISIBLE)
                modelChooseCardView!!.setVisibility(if (s.length == 0) View.VISIBLE else View.GONE)
            }
        })

        menuIcon!!.setOnClickListener(View.OnClickListener { v: View? -> openMenu() })

        modelChooseCardView!!.setOnClickListener(View.OnClickListener { v: View? ->
            val intent = Intent(this@ChatActivity, DownloadedModelsActivity::class.java)
            startActivity(intent)
        })
    }

    private fun setupChatList() {
        chatRecycleView!!.setLayoutManager(LinearLayoutManager(this))
        chatAdapter = ChatAdapter(this)
        chatRecycleView!!.setAdapter(chatAdapter)
    }

    private fun setupDrawer() {
        chatsRecyclerView!!.setLayoutManager(LinearLayoutManager(this))
        // Note: Using a separate list for history vs current chat
        val historyItems: MutableList<ChatItem> = ArrayList<ChatItem>()
        chatHistoryAdapter = ChatHistoryAdapter(this, historyItems)
        chatsRecyclerView!!.setAdapter(chatHistoryAdapter)

        chatHistoryAdapter!!.setOnChatClickListener(object : ChatHistoryAdapter.OnChatClickListener {
            override fun onChatClick(chatItem: ChatItem?) {
                if (chatItem != null) {
                    chatManager?.loadChatFromFile(chatItem.chatId)
                    drawerLayout!!.closeDrawers()
                }
            }
        })

        chatHistoryAdapter!!.setOnChatDeleteListener(object : ChatHistoryAdapter.OnChatDeleteListener {
            override fun onChatDelete(chatItem: ChatItem?) {
                if (chatItem != null) {
                    chatManager?.deleteChatFile(chatItem.chatId)
                    loadChatHistory()
                }
            }
        })

        chatHistoryAdapter!!.setOnChatLongClickListener(object : ChatHistoryAdapter.OnChatLongClickListener {
            override fun onChatLongClick(view: View, chatItem: ChatItem?): Boolean {
                if (chatItem == null) return false

                val popup = PopupMenu(this@ChatActivity, view)
                popup.menu.add("Rename")
                popup.menu.add(if (chatItem.isPinned) "Unpin" else "Pin")
                popup.menu.add(if (chatItem.isArchived) "Unarchive" else "Archive")
                popup.menu.add("Delete")

                popup.setOnMenuItemClickListener { item ->
                    when (item.title.toString()) {
                        "Rename" -> {
                            showRenameDialog(chatItem)
                            true
                        }
                        "Pin", "Unpin" -> {
                            chatManager?.pinChat(chatItem.chatId, !chatItem.isPinned)
                            loadChatHistory()
                            true
                        }
                        "Archive", "Unarchive" -> {
                            chatManager?.archiveChat(chatItem.chatId, !chatItem.isArchived)
                            loadChatHistory()
                            true
                        }
                        "Delete" -> {
                            chatManager?.deleteChatFile(chatItem.chatId)
                            loadChatHistory()
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
                return true
            }
        })

        loadChatHistory()
    }

    private fun showRenameDialog(chatItem: ChatItem) {
        val input = TextInputEditText(this)
        input.setText(chatItem.title)

        val container = LinearLayoutCompat(this)
        val params = LinearLayoutCompat.LayoutParams(
             ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        input.layoutParams = params
        container.addView(input)
        container.setPadding(50, 40, 50, 20)

        AlertDialog.Builder(this)
            .setTitle("Rename Chat")
            .setView(container)
            .setPositiveButton("Rename") { _, _ ->
                val newTitle = input.text.toString().trim()
                if (newTitle.isNotEmpty()) {
                    chatManager?.renameChat(chatItem.chatId, newTitle)
                    loadChatHistory()
                    if(chatManager?.currentChatId == chatItem.chatId) {
                         chatManager?.updateChatTitle(newTitle)
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadChatHistory() {
        val history = chatManager?.loadChatHistory()
        if (history != null) {
            chatHistoryAdapter?.updateChatItems(history)
        }
    }
    private fun openMenu() {
        drawerLayout!!.openDrawer(findViewById<View>(R.id.nav_drawer)!!)
    }

    // ==================== LIFECYCLE & CLEANUP ====================
    override fun onDestroy() {
        super.onDestroy()
        if (activeGeneration != null) {
            activeGeneration!!.cancel(true)
        }
        llmExecutor.shutdownNow()

        recordingHandler.removeCallbacksAndMessages(null)
        playbackHandler.removeCallbacksAndMessages(null)

        try {
            mediaRecorder?.release()
        } catch (ignored: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (ignored: Exception) {
        }
    }
    companion object {
        // ==================== LLM & THREADING ====================
        private const val GENERATION_TIMEOUT_MS = 90000L // 90 seconds for slower devices
    }
}
