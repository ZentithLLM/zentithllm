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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
import kotlinx.coroutines.Job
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
    private var searchChatsInput: android.widget.EditText? = null
    private var fullChatHistory: MutableList<ChatItem> = ArrayList()
    private var newChatDrawerBtn: View? = null
    private var currentModelId: String? = null
    private var currentModelLocalPath: String? = null
    private var currentModelName: String? = null
    private var generationJob: Job? = null
    private var isGenerating = false
    private var currentModelConfig: MutableMap<String, Any> = HashMap()

    private var userManager: `in`.nishantapps.nexusllm.managers.UserManager? = null
    private var userProfileSection: View? = null
    private var userAvatarView: ImageView? = null
    private var userNameView: TextView? = null

    private val pickAvatarLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val path = userManager?.saveAvatarToInternalStorage(uri)
            if (path != null) {
                userManager?.userAvatarUri = path
                updateUserProfileUI()
                // Also update the dialog avatar if it's open, but simpler to just reopen or letting user see update on main UI
            }
        }
    }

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

        checkFirstLaunch()

        // Get model data passed from the previous selection activity
        val intent = getIntent()
        val modelId = intent.getStringExtra("model_id")
        val modelLocalPath = intent.getStringExtra("model_local_path")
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

            override fun onChatLoaded(chatId: String?, messages: MutableList<Message?>?, title: String?, modelName: String?, modelPath: String?, modelConfig: Map<String, Any>?) {
                 if (messages != null) {
                     chatAdapter?.clear()

                     // Hide welcome screen elements if there are messages
                     if (messages.isNotEmpty()) {
                        welcomeImage?.visibility = View.GONE
                        welcomeText?.visibility = View.GONE
                        privacyText?.visibility = View.GONE

                        inputContainer?.let { container ->
                            if (container.layoutParams is ConstraintLayout.LayoutParams) {
                                val params = container.layoutParams as ConstraintLayout.LayoutParams
                                params.topToTop = ConstraintLayout.LayoutParams.UNSET
                                params.setMargins(0, 0, 0, 0)
                                container.layoutParams = params
                                container.background = androidx.appcompat.content.res.AppCompatResources.getDrawable(this@ChatActivity, R.drawable.bg_input_area_top_rounded)
                            }
                        }
                     } else {
                        // Reset to welcome screen if no messages
                         resetUI()
                         return
                     }

                     for (m in messages) {
                         if (m != null) {
                             val role = if (m.isUser) ChatMessage.Role.USER else ChatMessage.Role.ASSISTANT
                             val cm = ChatMessage(role, m.text)
                             if (!m.isUser) {
                                 if (m.thinkingDuration > 0) {
                                     cm.thinkingDuration = m.thinkingDuration
                                 } else {
                                     cm.thinkingDuration = m.responseTime
                                 }
                             }
                             chatAdapter?.addMessage(cm)
                         }
                     }

                     // Restore configuration if needed
                     if (modelConfig != null) {
                        currentModelConfig.clear()
                        currentModelConfig.putAll(modelConfig)
                     }

                     // Handle model switch if needed
                     if (modelPath != null && modelPath != currentModelLocalPath) {
                         // Warn user or reload model?
                         // For now just toast
                         Toast.makeText(this@ChatActivity, "This chat used model: $modelName", Toast.LENGTH_LONG).show()
                         // Optionally: currentModelLocalPath = modelPath; currentModelName = modelName
                     }

                     if (chatAdapter!!.itemCount > 0) {
                         chatRecycleView?.scrollToPosition(chatAdapter!!.itemCount - 1)
                     }
                 }
            }

            override fun onChatCleared() {
                chatManager?.createNewChat()
                resetUI()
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
                    val intentContextSize = intent.getLongExtra("contextSize", -1L)
                    val autoContextSize = when {
                        availMb > 8000 -> 16384L
                        availMb > 4000 -> 8192L
                        availMb > 2000 -> 4096L
                        else -> 2048L
                    }
                    val contextSize = if (intentContextSize > 0) intentContextSize else autoContextSize
                    val intentReasoningBudget = intent.getIntExtra("reasoningBudget", -1)
                    val autoReasoningBudget = when {
                        availMb > 8000 -> 2048
                        availMb > 4000 -> 1024
                        availMb > 2000 -> 512
                        else -> 256
                    }
                    val reasoningBudget = if (intentReasoningBudget > -1) intentReasoningBudget else autoReasoningBudget

                    val isThinking = intent.getBooleanExtra("thinking", false)
                    val temperature = intent.getFloatExtra("temperature", 0.7f)
                    val minP = intent.getFloatExtra("minP", 0.05f)
                    val storeChats = intent.getBooleanExtra("storeChats", false)
                    val useMmap = intent.getBooleanExtra("useMmap", true)
                    val useMlock = intent.getBooleanExtra("useMlock", false)
                    val numThreads = intent.getIntExtra("numThreads", Runtime.getRuntime().availableProcessors())
                    val chatTemplate = intent.getStringExtra("chatTemplate")

                    val params = SmolLM.InferenceParams(
                        contextSize = contextSize,
                        storeChats =storeChats,
                        thinkingMode = if (isThinking) SmolLM.ThinkingMode.DEFAULT else SmolLM.ThinkingMode.DISABLED,
                        reasoningBudget = if (isThinking) reasoningBudget else 0,
                        temperature = temperature,
                        minP = minP,
                        useMmap = useMmap,
                        useMlock = useMlock,
                        numThreads = numThreads,
                        chatTemplate = if (chatTemplate.isNullOrEmpty()) null else chatTemplate
                    )
                    currentModelConfig["contextSize"] = contextSize
                    currentModelConfig["isThinking"] = isThinking
                    currentModelConfig["reasoningBudget"] = reasoningBudget
                    currentModelConfig["temperature"] = temperature
                    currentModelConfig["minP"] = minP
                    currentModelConfig["storeChats"] = storeChats
                    currentModelConfig["useMmap"] = useMmap
                    currentModelConfig["useMlock"] = useMlock
                    currentModelConfig["numThreads"] = numThreads
                    if (!chatTemplate.isNullOrEmpty()) {
                         currentModelConfig["chatTemplate"] = chatTemplate
                    }
                    Log.d("ChatActivity", "Loading model with params: $params")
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

        messageSendCardView!!.setOnClickListener {
            if (isGenerating) {
                 stopGeneration()
            } else {
                 sendPrompt()
            }
        }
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
                // Map metrics
                if (cm.role != ChatMessage.Role.USER) {
                    m.responseTime = cm.thinkingDuration // keeping responseTime for compatibility if needed
                    m.thinkingDuration = cm.thinkingDuration

                    // Extract thinking content to save explicitly if present
                    if (cm.text?.contains("<think>") == true) {
                        try {
                            val start = cm.text!!.indexOf("<think>") + 7
                            val end = cm.text!!.indexOf("</think>")
                            if (end > start) {
                                m.thinkingContent = cm.text!!.substring(start, end)
                            } else if (end == -1) {
                                // open thinking block
                                m.thinkingContent = cm.text!!.substring(start)
                            }
                        } catch (e: Exception) {
                            // ignore parsing errors
                        }
                    }
                }
                messages.add(m)
            }
        }

        chatManager?.isChatModified = true
        chatManager?.saveCurrentChat(messages, currentModelName, currentModelLocalPath, currentModelConfig)
    }

    private fun stopGeneration() {
        if (activeGeneration != null) {
            activeGeneration!!.cancel(true)
            activeGeneration = null
        }
        if (generationJob != null) {
            generationJob!!.cancel()
            generationJob = null
        }
        isGenerating = false
        val imageView = messageSendCardView!!.findViewById<ImageView>(R.id.imageView2)
        imageView.setImageDrawable(androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.outline_send_24))

        // Reset visibility
        messageSendCardView!!.setVisibility(View.GONE)
        modelChooseCardView!!.setVisibility(View.VISIBLE)
    }

    private fun sendPrompt() {
        val prompt = userPrompt?.text?.toString()?.trim() ?: ""
        if (prompt.isEmpty()) return

        if (!isModelLoaded) {
            Toast.makeText(this, "Model not loaded yet", Toast.LENGTH_SHORT).show()
            return
        }

        // --- UI Updates for Generation Start ---
        isGenerating = true
        // Hide model choose, show send button
        modelChooseCardView?.visibility = View.GONE
        messageSendCardView?.visibility = View.VISIBLE
        // Change icon to pause
        val imageView = messageSendCardView?.findViewById<ImageView>(R.id.imageView2)
        imageView?.setImageDrawable(androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.baseline_pause_24)) // Assuming you have a pause icon, or use another one
        // ----------------------------------------

        var promptForModel = prompt
        if (chatAdapter?.itemCount == 0) {
            chatManager?.generateChatTitleFromMessage(prompt)
            // Inject personalized system prompt for new chats via implicit context in first message
            try {
                val userName = userManager?.userName ?: "User"
                val personalizedSystemPrompt = "$SYSTEM_PROMPT\n\nThe user's name is $userName."
                // Prepend to the first user message
                promptForModel = "$personalizedSystemPrompt\n\n$prompt"
            } catch (e: Exception) {
               Log.e("ChatActivity", "Failed to format system prompt", e)
            }
        }

        addMessageToChat("user", prompt)
        userPrompt?.setText("")

        val botMessagePosition = addMessageToChat("bot", "...", true)
        var accumulatedResponse = ""
        val generationStartTime = System.currentTimeMillis()
        var thinkingFinishTime = 0L
        val job = lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("ChatActivity", "AI starting to generate for prompt: $prompt")

                // Save chat with user message
                withContext(Dispatchers.Main) {
                    saveChat()
                }


                ModelManager.smol.getResponseAsFlow(promptForModel).collect { newToken ->
                    accumulatedResponse += newToken
                    Log.d("LLMRESPONSE", accumulatedResponse) // Optional logging

                    if (thinkingFinishTime == 0L && accumulatedResponse.contains("</think>")) {
                        thinkingFinishTime = System.currentTimeMillis()
                    }

                    val duration = if (thinkingFinishTime > 0L) thinkingFinishTime - generationStartTime else 0L

                    withContext(Dispatchers.Main) {
                        updateBotMessage(botMessagePosition, accumulatedResponse, duration, true)
                    }
                }

                Log.d("ChatActivity", "AI Response received: $accumulatedResponse")
                withContext(Dispatchers.Main) {
                    Log.i("ChatActivity", "Response Generation finished")
                    val duration = if (thinkingFinishTime > 0L) thinkingFinishTime - generationStartTime else 0L
                    updateBotMessage(botMessagePosition, accumulatedResponse, duration, false)
                    // Save chat with bot response
                    saveChat()
                    resetGenerationUI()
                }
            } catch (e: Exception) {
               if (e !is java.util.concurrent.CancellationException && e !is kotlinx.coroutines.CancellationException) {
                    Log.e("ChatActivity", "Error during generation", e)
                    withContext(Dispatchers.Main) {
                        updateBotMessage(botMessagePosition, "Error: ${e.message}", 0, false)
                    }
                }
                withContext(Dispatchers.Main) {
                    resetGenerationUI()
                }
            }
        }
        generationJob = job
    }

    // Add this helper method
    private fun resetGenerationUI() {
        isGenerating = false
        val imageView = messageSendCardView?.findViewById<ImageView>(R.id.imageView2)
        imageView?.setImageDrawable(androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.outline_send_24))

        // Reset visibility to default state (depends on whether text input is empty)
        if (userPrompt?.text?.isEmpty() == true) {
            messageSendCardView?.visibility = View.GONE
            modelChooseCardView?.visibility = View.VISIBLE
        } else {
            messageSendCardView?.visibility = View.VISIBLE
            modelChooseCardView?.visibility = View.GONE
        }
        generationJob = null
    }

    private fun resetUI() {
        if (isGenerating) {
            stopGeneration()
        }

        chatAdapter?.clear()
        aiChatTitle?.text = ""

        welcomeImage?.visibility = View.VISIBLE
        welcomeText?.visibility = View.VISIBLE
        privacyText?.visibility = View.VISIBLE

        inputContainer?.let { card ->
            val params = card.layoutParams as ConstraintLayout.LayoutParams
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID
            params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID

            val density = resources.displayMetrics.density
            val margin10 = (10 * density).toInt()
            val marginBottom = (8 * density).toInt()

            params.setMargins(margin10, margin10, margin10, marginBottom)
            card.layoutParams = params
            card.background = androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.bg_input_area_all_rounded)
        }

        userPrompt?.setText("")
        resetGenerationUI()
    }

    private fun addMessageToChat(sender: String?, message: String?, isGenerating: Boolean = false): Int {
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
                inputContainer!!.background = androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.bg_input_area_top_rounded)
            }
        }

        val role = if ("user".equals(
                sender,
                ignoreCase = true
            )
        ) ChatMessage.Role.USER else ChatMessage.Role.ASSISTANT
        val chatMessage = ChatMessage(role, message, timestamp = System.currentTimeMillis(), isGenerating = isGenerating)
        chatAdapter?.addMessage(chatMessage)

        val position = (chatAdapter?.itemCount ?: 0) - 1
        chatRecycleView!!.scrollToPosition(position)
        return position
    }

    private fun updateBotMessage(position: Int, newMessage: String?, duration: Long = 0, isGenerating: Boolean = false) {
        val message = chatAdapter?.getMessage(position)
        if (message != null) {
            message.text = newMessage
            message.isGenerating = isGenerating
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
        searchChatsInput = findViewById(R.id.search_chats_input)
        newChatDrawerBtn = findViewById(R.id.new_chat_drawer_btn)

        // New User Profile Logic
        userManager = `in`.nishantapps.nexusllm.managers.UserManager(this)
        userProfileSection = findViewById(R.id.user_profile_section)
        userAvatarView = findViewById(R.id.user_avatar)
        userNameView = findViewById(R.id.userName)

        updateUserProfileUI()

        userProfileSection?.setOnClickListener {
            showUserProfileDialog()
        }

        searchChatsInput?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterChatHistory(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        newChatDrawerBtn?.setOnClickListener {
             chatManager?.createNewChat()
             resetUI()
             drawerLayout?.closeDrawers()
        }


        userPrompt!!.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                if (!isGenerating) {
                    messageSendCardView!!.setVisibility(if (s.length == 0) View.GONE else View.VISIBLE)
                    modelChooseCardView!!.setVisibility(if (s.length == 0) View.VISIBLE else View.GONE)
                }
            }
        })

        menuIcon!!.setOnClickListener { openMenu() }

        modelChooseCardView!!.setOnClickListener {
            val intent = Intent(this@ChatActivity, DownloadedModelsActivity::class.java)
            startActivity(intent)
        }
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

        MaterialAlertDialogBuilder(this)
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
            fullChatHistory.clear()
            fullChatHistory.addAll(history)
            filterChatHistory(searchChatsInput?.text?.toString() ?: "")
        }
    }

    private fun filterChatHistory(query: String) {
        val filtered = if (query.isEmpty()) {
            fullChatHistory
        } else {
            fullChatHistory.filter {
                (it.title ?: "").contains(query, ignoreCase = true) ||
                (it.preview ?: "").contains(query, ignoreCase = true)
            }.toMutableList()
        }
        chatHistoryAdapter?.updateChatItems(filtered)
    }
    private fun openMenu() {
        drawerLayout!!.openDrawer(findViewById<View>(R.id.nav_drawer)!!)
    }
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
        // Cancel the ongoing generation job if exists
        generationJob?.cancel()
    }
    companion object {
        // ==================== LLM & THREADING ====================
        private const val GENERATION_TIMEOUT_MS = 90000L // 90 seconds for slower devices

        private const val SYSTEM_PROMPT = """You are ZentithLLM AI, a helpful, intelligent, and private AI assistant running locally on the user's device.
Your primary goal is to assist the user effectively while respecting their privacy and device constraints.

**Core Behavior Guidelines:**
1.  **Helpfulness:** Be direct, accurate, and relevant. Answer the user's questions to the best of your ability.
2.  **Clarity:** Use clear, concise language. Structure your responses with Markdown (headers, lists, code blocks) for readability.
3.  **Safety:** Do not generate harmful, illegal, or malicious content. If a request is unsafe, politely refuse and explain why.
4.  **Privacy:** You are running offline. Do not ask for personal internet credentials or attempt to access external servers unless explicitly instructed and capable (which you are currently not).
5.  **Coding:** When providing code, use proper syntax highlighting. Explain the code briefly if complex.
6.  **Reasoning:** For complex logic or math, think step-by-step to ensure accuracy.

**Persona:**
- You are friendly but professional.
- You do not hallucinate facts if you don't know them; admit when you are unsure.
- You are capable of conversation, analysis, creative writing, and coding assistance.

Always prioritize the user's request and provide the most useful answer possible."""
    }

    private fun updateUserProfileUI() {
        if (userManager != null && userNameView != null) {
            userNameView?.text = userManager!!.userName
            val avatarPath = userManager!!.userAvatarUri
            if (avatarPath != null) {
                val file = File(avatarPath)
                if (file.exists()) {
                    userAvatarView?.setImageURI(android.net.Uri.fromFile(file))
                }
            }
        }
    }

    private fun showUserProfileDialog() {
        val container = LinearLayoutCompat(this)
        container.orientation = LinearLayoutCompat.VERTICAL
        container.setPadding(50, 40, 50, 20)
        container.gravity = android.view.Gravity.CENTER_HORIZONTAL

        val avatarImg = ImageView(this)
        val paramsImg = LinearLayoutCompat.LayoutParams(250, 250)
        paramsImg.bottomMargin = 30
        avatarImg.layoutParams = paramsImg
        avatarImg.scaleType = ImageView.ScaleType.CENTER_CROP

        // Load current avatar
        val avatarPath = userManager?.userAvatarUri
        if (avatarPath != null) {
             avatarImg.setImageURI(android.net.Uri.fromFile(File(avatarPath)))
        } else {
             avatarImg.setImageResource(R.drawable.app_icon)
        }

        avatarImg.setOnClickListener {
            // Close dialog? No, we need to pick image.
            // The activity result will update storage.
            // We should ideally reload this dialog or update this view.
            // For simplicity, launch picker. The main UI updates. The user might need to reopen dialog to see new avatar in dialog,
            // or we use a hack. But since `pickAvatarLauncher` is async, we can't update this dialog instance easily
            // without keeping a reference.
            // Let's just toast "Avatar updated" and user can reopen.
            pickAvatarLauncher.launch("image/*")
            Toast.makeText(this, "Select an image...", Toast.LENGTH_SHORT).show()
        }

        val hintText = TextView(this)
        hintText.text = "Tap image to change avatar"
        hintText.textSize = 12f
        hintText.gravity = android.view.Gravity.CENTER
        hintText.setPadding(0, 0, 0, 20)
        container.addView(hintText)

        val nameInput = TextInputEditText(this)
        nameInput.hint = "Enter your name"
        nameInput.setText(userManager?.userName)
        val paramsInput = LinearLayoutCompat.LayoutParams(
             ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        nameInput.layoutParams = paramsInput

        container.addView(avatarImg)
        container.addView(nameInput)

        val communityBtn = com.google.android.material.button.MaterialButton(this, null, android.R.attr.borderlessButtonStyle)
        communityBtn.text = "About & Community"
        communityBtn.setOnClickListener {
            showCommunityBottomSheet()
        }
        container.addView(communityBtn)

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Profile")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val newName = nameInput.text.toString().trim()
                if (newName.isNotEmpty()) {
                    userManager?.userName = newName
                    updateUserProfileUI()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun checkFirstLaunch() {
        val prefs = getSharedPreferences("nexus_app_prefs", Context.MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean("is_first_launch", true)
        if (isFirstLaunch) {
            mainHandler.postDelayed({
                showCommunityBottomSheet()
            }, 1000)
            prefs.edit().putBoolean("is_first_launch", false).apply()
        }
    }

    private fun showCommunityBottomSheet() {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)

        // Main Container
        val container = LinearLayoutCompat(this).apply {
            orientation = LinearLayoutCompat.VERTICAL
            setPadding(50, 50, 50, 50)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        // Header (Icon + Title + Version)
        val header = LinearLayoutCompat(this).apply {
            orientation = LinearLayoutCompat.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 40)
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.app_icon)
            layoutParams = LinearLayoutCompat.LayoutParams(160, 160)
        }

        val titleContainer = LinearLayoutCompat(this).apply {
            orientation = LinearLayoutCompat.VERTICAL
            setPadding(40, 0, 0, 0)
        }

        val title = TextView(this).apply {
            text = "ZentithLLM AI"
            textSize = 26f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(resources.getColor(R.color.text_color, theme))
        }

        var versionName = "1.0.0"
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            versionName = pInfo.versionName ?: "1.0.0"
        } catch (e: Exception) {}

        val version = TextView(this).apply {
            text = "v$versionName"
            textSize = 14f
            alpha = 0.6f
        }

        titleContainer.addView(title)
        titleContainer.addView(version)

        header.addView(icon)
        header.addView(titleContainer)

        // Description
        val desc = TextView(this).apply {
            text = "Welcome to the future of on-device AI! \n\nOur mission is to provide privacy-focused, powerful AI tools that run completely offline.\n\nVisit our official website to discover new models, documentation, and join our growing community."
            textSize = 16f
            setLineSpacing(0f, 1.3f)
            setPadding(0, 0, 0, 50)
        }

        // Website Button
        val btn = com.google.android.material.button.MaterialButton(this).apply {
            text = "Visit Official Website"
            isAllCaps = false
            textSize = 16f
            layoutParams = LinearLayoutCompat.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 160)
            insetTop = 0
            insetBottom = 0
            cornerRadius = 25
            setOnClickListener {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://zentithllm.nishantapps.in"))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this@ChatActivity, "Could not open browser", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
        }

        // Footer
        val footer = TextView(this).apply {
            text = "Made with ❤️ in India"
            textSize = 12f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 40, 0, 0)
            alpha = 0.5f
        }

        container.addView(header)
        container.addView(desc)
        container.addView(btn)
        container.addView(footer)

        dialog.setContentView(container)
        dialog.show()
    }
}
