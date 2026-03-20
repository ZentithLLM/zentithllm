package `in`.nishantapps.nexusllm.activities

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.RotateDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.play.core.splitcompat.SplitCompat
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.DownloadedModelsAdapter
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.storage.ModelListCache
import `in`.nishantapps.nexusllm.storage.ModelStorage
import `in`.nishantapps.nexusllm.utils.DownloadedModelsManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import `in`.nishantapps.nexusllm.managers.ModelManager
import io.aatricks.llmedge.SmolLM

class DownloadedModelsActivity : AppCompatActivity() {
    private var splitInstallManager: SplitInstallManager? = null

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        SplitCompat.installActivity(this)
    }

    private var exportLauncher: ActivityResultLauncher<Intent>? = null
    private var importLauncher: ActivityResultLauncher<Intent>? = null
    private var modelToExport: ModelSpec? = null

    // ---- UI ----
    private var fabMain: FloatingActionButton? = null
    private var fabDownload: FloatingActionButton? = null
    private var fabRefresh: FloatingActionButton? = null
    private var fabImport: FloatingActionButton? = null
    private var fabDownloadLabel: TextView? = null
    private var fabRefreshLabel: TextView? = null
    private var fabImportLabel: TextView? = null
    private var fabOverlay: View? = null
    private var isFabMenuOpen = false
    private var originalFabIcon: Drawable? = null

    private var adapter: DownloadedModelsAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(R.layout.activity_downloaded_models)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById<View>(R.id.main)
        ) { v: View?, insets: WindowInsetsCompat? ->
            val systemBars = insets!!.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v!!.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        exportLauncher = registerForActivityResult<Intent, ActivityResult>(
            StartActivityForResult()
        ) { result: ActivityResult? ->
            if (result!!.resultCode == RESULT_OK && result.data != null) {
                val uri = result.data!!.getData()
                if (uri != null && modelToExport != null) {
                    performExport(modelToExport!!, uri)
                }
            }
        }

        importLauncher = registerForActivityResult<Intent, ActivityResult>(
            StartActivityForResult()
        ) { result: ActivityResult? ->
            if (result!!.resultCode == RESULT_OK && result.data != null) {
                 result.data!!.data?.let { uri ->
                     importModelFromUri(uri)
                 }
            }
        }


        handleIncomingIntent(getIntent())

        splitInstallManager = SplitInstallManagerFactory.create(this)

        val recyclerView = findViewById<RecyclerView>(R.id.downloaded_models_recycler)
        recyclerView.setLayoutManager(LinearLayoutManager(this))

        val models = ModelStorage.getDownloadedModels(this).filterNotNull().toMutableList()

        adapter = DownloadedModelsAdapter(
            models,
            { model: ModelSpec? ->
                if (model != null) handleLoadUnload(model)
            },
            { model: ModelSpec? ->
                if (model != null) handleChatClick(model)
            },
            { model: ModelSpec? -> this.handleModelLongClick(model!!) },
            { model: ModelSpec? -> this.handleModelSettingsClick(model!!) })
        recyclerView.setAdapter(adapter)

        initializeFabMenu()

        // Observe model state
        lifecycleScope.launch {
            ModelManager.currentModelPath.collectLatest { path ->
                adapter?.updateActiveModel(path)
            }
        }

        lifecycleScope.launch {
             ModelManager.isLoaded.collectLatest { loaded ->
                 adapter?.notifyDataSetChanged()
             }
        }
    }
    private fun handleChatClick(model: ModelSpec) {
        val intent = Intent(this@DownloadedModelsActivity, ChatActivity::class.java)
        intent.putExtra(
            "model_name",
            if (model.modelName != null) model.modelName else model.modelId
        )
        intent.putExtra("model_id", model.modelId)
        intent.putExtra("model_local_path", model.localPath)

        // Pass the settings to ChatActivity
        val prefs = getSharedPreferences("model_settings_" + model.modelId!!.hashCode(), MODE_PRIVATE)
        intent.putExtra("temperature", prefs.getFloat("temperature", 0.7f))
        intent.putExtra("minP", prefs.getFloat("minP", 0.05f))
        intent.putExtra("thinking", prefs.getBoolean("thinking", false))
        intent.putExtra("storeChats", prefs.getBoolean("storeChats", false))
        intent.putExtra("useMmap", prefs.getBoolean("useMmap", true)) // ChatActivity might need this if it reloads
        intent.putExtra("useMlock", prefs.getBoolean("useMlock", false))
        intent.putExtra("numThreads", prefs.getInt("numThreads", Runtime.getRuntime().availableProcessors()))
        intent.putExtra("chatTemplate", prefs.getString("chatTemplate", ""))
        intent.putExtra("contextSize", prefs.getLong("contextSize", -1L))
        intent.putExtra("reasoningBudget", prefs.getInt("reasoningBudget", -1))


        startActivity(intent)
    }

    private fun handleLoadUnload(model: ModelSpec) {
        if (model.localPath == null) return

        if (ModelManager.isModelLoaded(model.localPath)) {
            // Unload
            ModelManager.unload()
            Toast.makeText(this, "Model unloaded", Toast.LENGTH_SHORT).show()
        } else {
            // Show settings before loading
            showSettingsDialog(model, true)
        }
    }

    private fun handleModelSettingsClick(model: ModelSpec) {
        showSettingsDialog(model, false)
    }

    private fun showSettingsDialog(model: ModelSpec, isPreLoad: Boolean) {
        val prefs = getSharedPreferences("model_settings_" + model.modelId!!.hashCode(), MODE_PRIVATE)

        // --- Current Values ---
        val currentTemp = prefs.getFloat("temperature", 0.7f)
        val currentMinP = prefs.getFloat("minP", 0.05f)
        val currentThreads = prefs.getInt("numThreads", Runtime.getRuntime().availableProcessors())
        val currentContext = prefs.getLong("contextSize", -1L) // -1 for Auto
        val currentReasoning = prefs.getInt("reasoningBudget", -1) // -1 for Auto
        val currentMmap = prefs.getBoolean("useMmap", true)
        val currentMlock = prefs.getBoolean("useMlock", false)
        val currentThinking = prefs.getBoolean("thinking", false)
        val currentStoreChats = prefs.getBoolean("storeChats", false)
        val currentChatTemplate = prefs.getString("chatTemplate", " ") ?: ""
        val hasVulkan = packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)

        val scrollView = android.widget.ScrollView(this)
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 48)
        }
        scrollView.addView(container)

        // --- Helper Functions for Styling ---
        fun createSectionHeader(title: String) = com.google.android.material.textview.MaterialTextView(this).apply {
            text = title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
            setTextColor(getColor(com.google.android.material.R.color.material_dynamic_primary50))
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 48, 0, 16) }
        }

        fun createAutoManualSection(label: String, currentValue: Long, onManualEnabled: (Boolean) -> Unit): Pair<com.google.android.material.button.MaterialButtonToggleGroup, com.google.android.material.textfield.TextInputLayout> {
            container.addView(com.google.android.material.textview.MaterialTextView(this).apply { text = label })
            val group = com.google.android.material.button.MaterialButtonToggleGroup(this).apply {
                isSingleSelection = true; isSelectionRequired = true
                layoutParams = android.widget.LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 8, 0, 16) }
            }
            val autoBtn = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply { text = "Auto"; id = View.generateViewId() }
            val manualBtn = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply { text = "Manual"; id = View.generateViewId() }
            group.addView(autoBtn); group.addView(manualBtn)

            val inputLayout = com.google.android.material.textfield.TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle).apply {
                visibility = if (currentValue == -1L) View.GONE else View.VISIBLE
                layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 24) }
            }
            val editText = com.google.android.material.textfield.TextInputEditText(inputLayout.context).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(if (currentValue == -1L) "" else currentValue.toString())
            }
            inputLayout.addView(editText)

            group.addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (isChecked) {
                    val isManual = checkedId == manualBtn.id
                    inputLayout.visibility = if (isManual) View.VISIBLE else View.GONE
                    onManualEnabled(isManual)
                }
            }
            group.check(if (currentValue == -1L) autoBtn.id else manualBtn.id)

            container.addView(group)
            container.addView(inputLayout)
            return Pair(group, inputLayout)
        }

        // --- 1. Generation Settings ---
        container.addView(createSectionHeader("Generation Parameters"))

        // Temperature
        val tempLabel = com.google.android.material.textview.MaterialTextView(this).apply { text = "Temperature: $currentTemp" }
        container.addView(tempLabel)
        val tempSeek = android.widget.SeekBar(this).apply {
            max = 200; progress = (currentTemp * 100).toInt()
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 24) }
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: android.widget.SeekBar?, p: Int, f: Boolean) { tempLabel.text = "Temperature: ${p / 100f}" }
                override fun onStartTrackingTouch(s: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(s: android.widget.SeekBar?) {}
            })
        }
        container.addView(tempSeek)

        // Min P
        val minPLabel = com.google.android.material.textview.MaterialTextView(this).apply { text = "Min P: $currentMinP" }
        container.addView(minPLabel)
        val minPSeek = android.widget.SeekBar(this).apply {
            max = 100; progress = (currentMinP * 100).toInt()
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 24) }
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: android.widget.SeekBar?, p: Int, f: Boolean) { minPLabel.text = "Min P: ${p / 100f}" }
                override fun onStartTrackingTouch(s: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(s: android.widget.SeekBar?) {}
            })
        }
        container.addView(minPSeek)

        // Chat Template
        val chatTemplateLayout = com.google.android.material.textfield.TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle).apply {
             hint = "Chat Template (Optional)"
             layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 24) }
        }
        val chatTemplateInput = com.google.android.material.textfield.TextInputEditText(chatTemplateLayout.context).apply {
             setText(currentChatTemplate)
        }
        chatTemplateLayout.addView(chatTemplateInput)
        container.addView(chatTemplateLayout)

        // --- 2. Memory & Hardware ---
        container.addView(createSectionHeader("Hardware & Context"))

        val contextSection = createAutoManualSection("Context Size", currentContext) {}

        // Threads
        val maxThreads = Runtime.getRuntime().availableProcessors()
        val threadsLabel = com.google.android.material.textview.MaterialTextView(this).apply { text = "Threads: $currentThreads" }
        container.addView(threadsLabel)
        val threadsSeek = android.widget.SeekBar(this).apply {
            max = maxThreads; progress = currentThreads
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                min = 1
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 24) }
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: android.widget.SeekBar?, p: Int, f: Boolean) {
                    val value = if (p < 1) 1 else p
                    threadsLabel.text = "Threads: $value"
                }
                override fun onStartTrackingTouch(s: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(s: android.widget.SeekBar?) {}
            })
        }
        container.addView(threadsSeek)


        if (hasVulkan) {
            container.addView(com.google.android.material.textview.MaterialTextView(this).apply { text = "Hardware Acceleration" })
            val accelGroup = com.google.android.material.button.MaterialButtonToggleGroup(this).apply {
                isSingleSelection = true; isSelectionRequired = true
                layoutParams = android.widget.LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 8, 0, 24) }
                val b1 = com.google.android.material.button.MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply { text = "CPU"; id = View.generateViewId() }
                val b2 = com.google.android.material.button.MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply { text = "GPU"; id = View.generateViewId() }
                val b2_id = b2.id // workaround for access in lambda
                addView(b1); addView(b2)
                check(if (prefs.getInt("acceleration", 0) == 0) b1.id else b2.id)

                // Save state on change for proper reading in save button (though relying on UI state is fine)
                addOnButtonCheckedListener { _, checkedId, isChecked ->
                    if (isChecked) {
                        val isGpu = checkedId == b2_id
                        prefs.edit().putInt("acceleration", if (isGpu) 1 else 0).apply()
                    }
                }
            }
            container.addView(accelGroup)
        }

        // --- 3. Advanced Features ---
        container.addView(createSectionHeader("Advanced Features"))

        val thinkSwitch = com.google.android.material.materialswitch.MaterialSwitch(this).apply {
            text = "Enable Thinking Mode"
            isChecked = currentThinking
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 16) }
        }
        container.addView(thinkSwitch)

        val budgetSection = createAutoManualSection("Reasoning Budget", currentReasoning.toLong()) {}
        // Initial visibility based on thinking switch
        budgetSection.first.visibility = if (currentThinking) View.VISIBLE else View.GONE

        thinkSwitch.setOnCheckedChangeListener { _, isChecked ->
            budgetSection.first.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) budgetSection.second.visibility = View.GONE
            else if (budgetSection.first.checkedButtonId != budgetSection.first.getChildAt(0).id) budgetSection.second.visibility = View.VISIBLE
        }

        val storeChatsSwitch = com.google.android.material.materialswitch.MaterialSwitch(this).apply {
            text = "Model Storage (Save Chat History)"
            isChecked = currentStoreChats
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 8) }
        }
        container.addView(storeChatsSwitch)

        val mmapSwitch = com.google.android.material.materialswitch.MaterialSwitch(this).apply {
            text = "Memory Mapping (MMAP)"; isChecked = currentMmap
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 8) }
        }
        container.addView(mmapSwitch)

        val mlockSwitch = com.google.android.material.materialswitch.MaterialSwitch(this).apply {
             text = "Memory Lock (MLOCK)"; isChecked = currentMlock
             layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 8, 0, 8) }
        }
        container.addView(mlockSwitch)

        // --- Dialog Creation ---
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(if (isPreLoad) "Load Configuration" else "Model Configuration")
            .setView(scrollView)
            .setPositiveButton(if (isPreLoad) "Load" else "Save") { _, _ ->
                val editor = prefs.edit()
                editor.putFloat("temperature", tempSeek.progress / 100f)
                editor.putFloat("minP", minPSeek.progress / 100f)
                editor.putString("chatTemplate", chatTemplateInput.text.toString())
                editor.putInt("numThreads", if (threadsSeek.progress < 1) 1 else threadsSeek.progress)
                editor.putBoolean("thinking", thinkSwitch.isChecked)
                editor.putBoolean("storeChats", storeChatsSwitch.isChecked)
                editor.putBoolean("useMmap", mmapSwitch.isChecked)
                editor.putBoolean("useMlock", mlockSwitch.isChecked)

                // Handle Auto/Manual Context
                val contextIsAuto = contextSection.first.checkedButtonId == contextSection.first.getChildAt(0).id
                editor.putLong("contextSize", if (contextIsAuto) -1L else contextSection.second.editText?.text.toString().toLongOrNull() ?: 2048L)

                // Handle Auto/Manual Budget
                val budgetIsAuto = budgetSection.first.checkedButtonId == budgetSection.first.getChildAt(0).id
                editor.putInt("reasoningBudget", if (budgetIsAuto) -1 else budgetSection.second.editText?.text.toString().toIntOrNull() ?: 1024)

                // Save Acceleration
                if (hasVulkan) {
                     // Use simpler way: iterate container children
                     for (i in 0 until container.childCount) {
                         val child = container.getChildAt(i)
                         if (child is com.google.android.material.button.MaterialButtonToggleGroup) {
                            if (child.childCount == 2 && (child.getChildAt(0) as com.google.android.material.button.MaterialButton).text == "CPU") {
                               val isGpu = child.checkedButtonId != child.getChildAt(0).id
                               editor.putInt("acceleration", if (isGpu) 1 else 0)
                               break
                            }
                         }
                     }
                }

                editor.apply()

                if (isPreLoad) {
                     loadModelAfterSettings(model)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadModelAfterSettings(model: ModelSpec) {
        val modelLocalPath = model.localPath!!
        Toast.makeText(this, "Loading model...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch(Dispatchers.IO) {
             try {
                // Check available memory and setup params (Logic copied/adapted from ChatActivity)
                val actManager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                val memInfo = android.app.ActivityManager.MemoryInfo()
                actManager.getMemoryInfo(memInfo)
                val availMb = memInfo.availMem / (1024 * 1024)

                // Get settings
                val prefs = getSharedPreferences("model_settings_" + model.modelId!!.hashCode(), MODE_PRIVATE)
                val temp = prefs.getFloat("temperature", 0.7f)
                val thinking = prefs.getBoolean("thinking", false)
                val storeChats = prefs.getBoolean("storeChats", false)
                val useMmap = prefs.getBoolean("useMmap", true)
                val useMlock = prefs.getBoolean("useMlock", false)
                val minP = prefs.getFloat("minP", 0.05f)
                val chatTemplate = prefs.getString("chatTemplate", "")
                val numThreads = prefs.getInt("numThreads", Runtime.getRuntime().availableProcessors())
                val prefContextSize = prefs.getLong("contextSize", -1L)
                val prefReasoningBudget = prefs.getInt("reasoningBudget", -1)

                val contextSize = if (prefContextSize != -1L) prefContextSize else when {
                    availMb > 8000 -> 16384L
                    availMb > 4000 -> 8192L
                    availMb > 2000 -> 4096L
                    else -> 2048L
                }

                val autoReasoningBudget = when {
                    availMb > 8000 -> 2048
                    availMb > 4000 -> 1024
                    availMb > 2000 -> 512
                    else -> 256
                }
                val reasoningBudget = if (prefReasoningBudget != -1) prefReasoningBudget else autoReasoningBudget

                val params = SmolLM.InferenceParams(
                    contextSize = contextSize,
                    storeChats = storeChats,
                    thinkingMode = if (thinking) SmolLM.ThinkingMode.DEFAULT else SmolLM.ThinkingMode.DISABLED,
                    reasoningBudget = if (thinking) reasoningBudget else 0,
                    temperature = temp,
                    minP = minP,
                    useMmap = useMmap,
                    useMlock = useMlock,
                    numThreads = numThreads,
                    chatTemplate = if (chatTemplate.isNullOrEmpty()) null else chatTemplate
                )
                ModelManager.load(modelLocalPath, params, prefs.getInt("acceleration", 0) == 1)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@DownloadedModelsActivity, "Model loaded", Toast.LENGTH_SHORT).show()
                    handleChatClick(model)
                }
             } catch (e: Exception) {
                 Log.e("ModelLoad", "Failed", e)
                 withContext(Dispatchers.Main) {
                     Toast.makeText(this@DownloadedModelsActivity, "Failed to load: ${e.message}", Toast.LENGTH_LONG).show()
                 }
             }
        }
    }

    private fun handleModelLongClick(model: ModelSpec) {
        val options = arrayOf("Export Model", "Delete Model") // Added delete for example

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Model Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        modelToExport = model
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_TITLE, File(model.localPath!!).name)
                        }
                        exportLauncher!!.launch(intent)
                    }
                    1 -> { /* Handle Delete */ }
                }
            }
            .show()
    }

    private fun performExport(model: ModelSpec, destUri: Uri) {
        Toast.makeText(this, "Exporting...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                FileInputStream(File(model.localPath!!)).use { `in` ->
                    getContentResolver().openOutputStream(destUri).use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while ((`in`.read(buffer).also { len = it }) > 0) {
                            out!!.write(buffer, 0, len)
                        }
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                this,
                                "Export complete",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("Export", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        this,
                        "Export failed: " + e.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent) {
        if ((Intent.ACTION_VIEW == intent.getAction() || Intent.ACTION_SEND == intent.getAction()) && intent.getData() != null) {
            importModelFromUri(intent.getData()!!)
        }
    }

    private fun importModelFromUri(uri: Uri) {
        var fileName = "unknown"
        getContentResolver().query(uri, null, null, null, null).use { cursor ->
            if (cursor != null && cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) fileName = cursor.getString(nameIndex)
            }
        }

        if (!fileName.endsWith(".gguf", ignoreCase = true)) {
            Toast.makeText(this, "Only .gguf files are supported", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Import Model")
            .setMessage("Do you want to import '$fileName'?")
            .setPositiveButton(
                "Import"
            ) { d: DialogInterface?, w: Int -> startImport(uri) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startImport(uri: Uri) {
        Toast.makeText(this, "Importing...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                var fileName = "imported_model.gguf"
                getContentResolver().query(uri, null, null, null, null).use { cursor ->
                    if (cursor != null && cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) fileName = cursor.getString(nameIndex)
                    }
                }
                val destDir = File(getFilesDir(), "models")
                if (!destDir.exists()) destDir.mkdirs()
                val destFile = File(destDir, fileName)

                getContentResolver().openInputStream(uri).use { `in` ->
                    FileOutputStream(destFile).use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while ((`in`!!.read(buffer).also { len = it }) > 0) {
                            out.write(buffer, 0, len)
                        }
                    }
                }
                val manager = DownloadedModelsManager(this)
                val info = DownloadedModelsManager.ModelInfo()
                info.modelId = fileName
                info.repo = "Imported"
                info.filePath = destFile.getAbsolutePath()
                info.fileSize = destFile.length()
                info.format = if (fileName.endsWith(".task")) "task" else "gguf"
                info.displayName = fileName
                info.quantization = "unknown"
                manager.addOrUpdateModel(info)

                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show()
                    refreshModelList()
                }
            } catch (e: Exception) {
                Log.e("Import", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        this,
                        "Import failed: " + e.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }


    // ----------------------------------------------------
    // FAB UI (unchanged logic, just cleaned)
    // ----------------------------------------------------
    private fun initializeFabMenu() {
        fabMain = findViewById<FloatingActionButton>(R.id.fab_main)
        fabDownload = findViewById<FloatingActionButton>(R.id.fab_download)
        fabRefresh = findViewById<FloatingActionButton>(R.id.fab_refresh)
        fabImport = findViewById<FloatingActionButton>(R.id.fab_import)
        fabDownloadLabel = findViewById<TextView>(R.id.fab_download_label)
        fabRefreshLabel = findViewById<TextView>(R.id.fab_refresh_label)
        fabImportLabel = findViewById<TextView>(R.id.fab_import_label)
        fabOverlay = findViewById<View>(R.id.fab_overlay)

        originalFabIcon = fabMain!!.getDrawable()

        fabMain!!.setOnClickListener { v: View? -> toggleFabMenu() }
        fabOverlay!!.setOnClickListener { v: View? -> closeFabMenu() }

        fabDownload!!.setOnClickListener { v: View? ->
            closeFabMenu()
            startActivity(Intent(this, ModelBrowserActivity::class.java))
        }

        fabRefresh!!.setOnClickListener { v: View? ->
            refreshModelList()
            closeFabMenu()
        }

        fabImport!!.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importLauncher?.launch(intent)
            closeFabMenu()
        }
    }

    private fun toggleFabMenu() {
        if (isFabMenuOpen) closeFabMenu()
        else openFabMenu()
    }

    private fun openFabMenu() {
        isFabMenuOpen = true
        fabOverlay!!.setVisibility(View.VISIBLE)
        fabDownload!!.setVisibility(View.VISIBLE)
        fabDownloadLabel!!.setVisibility(View.VISIBLE)
        fabRefresh!!.setVisibility(View.VISIBLE)
        fabRefreshLabel!!.setVisibility(View.VISIBLE)
        fabImport!!.setVisibility(View.VISIBLE)
        fabImportLabel!!.setVisibility(View.VISIBLE)

        rotateFabIconForward()
    }

    private fun closeFabMenu() {
        isFabMenuOpen = false
        rotateFabIconBack()
        fabOverlay!!.setVisibility(View.GONE)
        fabDownload!!.setVisibility(View.GONE)
        fabDownloadLabel!!.setVisibility(View.GONE)
        fabRefresh!!.setVisibility(View.GONE)
        fabRefreshLabel!!.setVisibility(View.GONE)
        fabImport!!.setVisibility(View.GONE)
        fabImportLabel!!.setVisibility(View.GONE)
    }

    private fun rotateFabIconForward() {
        val rotate = AppCompatResources.getDrawable(this, R.drawable.fab_main_rotate)
        if (rotate == null) return
        fabMain!!.setImageDrawable(rotate)
        ObjectAnimator.ofInt(rotate, "level", 0, 10000).setDuration(200).start()
    }

    private fun rotateFabIconBack() {
        val current = fabMain!!.getDrawable()
        if (current is RotateDrawable) {
            val anim =
                ObjectAnimator.ofInt(current, "level", 10000, 0)
            anim.setDuration(200)
            anim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    fabMain!!.setImageDrawable(originalFabIcon)
                }
            })
            anim.start()
        } else {
            fabMain!!.setImageDrawable(originalFabIcon)
        }
    }

    private fun refreshModelList() {
        ModelListCache(this).clearCache()
        val models = ModelStorage.getDownloadedModels(this).filterNotNull().toMutableList()
        adapter = DownloadedModelsAdapter(
            models,
            { model: ModelSpec? ->
                if (model != null) handleLoadUnload(model)
            },
            { model: ModelSpec? ->
                if (model != null) handleChatClick(model)
            },
            { model: ModelSpec? -> this.handleModelLongClick(model!!) },
            { model: ModelSpec? -> this.handleModelSettingsClick(model!!) })
        val recyclerView = findViewById<RecyclerView>(R.id.downloaded_models_recycler)
        recyclerView.setAdapter(adapter)

        // Update active model on new adapter
        adapter?.updateActiveModel(ModelManager.currentModelPath.value)
    }

    companion object {
        // ---- Dynamic Feature ----
        private const val LLAMA_MODULE = "llama_feature"
        private const val CHAT_ACTIVITY =
            "in.nishantapps.llama_feature.activities.LlamaChatActivity"
    }
}
