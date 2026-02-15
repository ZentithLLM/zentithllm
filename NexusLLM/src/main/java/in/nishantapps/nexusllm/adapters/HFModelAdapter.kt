package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.models.HFModel
import java.util.Locale
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

class HFModelAdapter(private val listener: OnModelSelectListener?) :
    RecyclerView.Adapter<HFModelAdapter.ModelViewHolder>() {
    private var models: MutableList<HFModel>
    private var filteredModels: MutableList<HFModel>
    private val downloadStates: MutableMap<String?, DownloadItem?>
    private var downloadedRepos: MutableSet<String?> = HashSet<String?>()

    interface OnModelSelectListener {
        fun onModelSelected(model: HFModel?)
        fun onCancelDownload(model: HFModel?) {}
    }

    init {
        this.models = ArrayList<HFModel>()
        this.filteredModels = ArrayList<HFModel>()
        this.downloadStates = HashMap<String?, DownloadItem?>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val view: View = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_hf_model, parent, false)
        return ModelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        val model: HFModel = filteredModels.get(position)
        holder.bind(model, listener)
    }

    override fun getItemCount(): Int {
        return filteredModels.size
    }

    fun setModels(newModels: MutableList<HFModel?>) {
        val validModels = newModels.filterNotNull()
        this.models = ArrayList(validModels)
        this.filteredModels = ArrayList(validModels)
        sortModels()
        notifyDataSetChanged()
    }

    fun setDownloadedRepos(repos: MutableSet<String?>?) {
        this.downloadedRepos = if (repos != null) HashSet<String?>(repos) else HashSet<String?>()
        sortModels()
        notifyDataSetChanged()
    }

    private fun sortModels() {
        // Sort so downloaded models first, then downloading, then others
        filteredModels.sortWith { m1, m2 ->
            val m1Downloaded = downloadedRepos.contains(m1.id)
            val m2Downloaded = downloadedRepos.contains(m2.id)
            if (m1Downloaded && !m2Downloaded) return@sortWith -1
            if (!m1Downloaded && m2Downloaded) return@sortWith 1

            val m1Downloading =
                downloadStates.containsKey(m1.id) && (downloadStates[m1.id]?.progress ?: 0) < 100
            val m2Downloading =
                downloadStates.containsKey(m2.id) && (downloadStates[m2.id]?.progress ?: 0) < 100

            if (m1Downloading && !m2Downloading) return@sortWith -1
            if (!m1Downloading && m2Downloading) return@sortWith 1
            0
        }
    }

    fun updateDownloadState(repoId: String?, item: DownloadItem?) {
        downloadStates.put(repoId, item)
        sortModels()
        notifyDataSetChanged()
    }

    fun clearDownloadState(repoId: String?) {
        downloadStates.remove(repoId)
        sortModels()
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        filteredModels.clear()

        if (query.isEmpty()) {
            filteredModels.addAll(models)
        } else {
            val lowerQuery = query.lowercase(Locale.getDefault())
            for (model in models) {
                if (model.id?.lowercase(Locale.getDefault())?.contains(lowerQuery) == true ||
                    model.description?.lowercase(Locale.getDefault())?.contains(lowerQuery) == true
                ) {
                    filteredModels.add(model)
                }
            }
        }

        sortModels()
        notifyDataSetChanged()
    }



    fun filterBySize(sizeCategory: String?) {
        filteredModels.clear()

        if (sizeCategory == null || sizeCategory == "all") {
            filteredModels.addAll(models)
        } else {
            for (model in models) {
                val sizeInGB: Long = model.totalFileSize / (1024L * 1024L * 1024L)

                var matches = false
                when (sizeCategory.lowercase(Locale.getDefault())) {
                    "small" -> matches = sizeInGB < 4
                    "medium" -> matches = sizeInGB >= 4 && sizeInGB <= 8
                    "large" -> matches = sizeInGB > 8
                }

                if (matches) {
                    filteredModels.add(model)
                }
            }
        }

        sortModels()
        notifyDataSetChanged()
    }

    fun filterByRecommended() {
        filteredModels.clear()

        for (model in models) {
            if (model.likes > 100) {
                filteredModels.add(model)
            }
        }

        sortModels()
        notifyDataSetChanged()
    }

    fun removeModel(model: HFModel?) {
        models.remove(model)
        filteredModels.remove(model)
        notifyDataSetChanged()
    }

    fun notifyModelUpdated(model: HFModel?) {
        val index = filteredModels.indexOf(model)
        if (index >= 0) {
            notifyItemChanged(index)
        }
    }

    inner class ModelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var modelName: TextView
        var modelDescription: TextView
        var modelSize: TextView
        var modelRam: TextView
        var modelQuant: TextView
        var progressText: TextView
        var modelIcon: ImageView?
        var pauseButton: ImageButton
        var downloadProgress: ProgressBar
        var downloadButton: MaterialButton
        var badgeRecommended: CardView
        var badgeInstalled: CardView
        var progressLayout: View

        init {
            modelName = itemView.findViewById<TextView>(R.id.model_name)
            modelDescription = itemView.findViewById<TextView>(R.id.model_description)
            modelSize = itemView.findViewById<TextView>(R.id.model_size)
            modelRam = itemView.findViewById<TextView>(R.id.model_ram)
            modelQuant = itemView.findViewById<TextView>(R.id.model_quant)
            modelIcon = itemView.findViewById<ImageView?>(R.id.model_icon)
            progressLayout = itemView.findViewById<View>(R.id.progress_layout)
            downloadProgress = itemView.findViewById<ProgressBar>(R.id.download_progress)
            progressText = itemView.findViewById<TextView>(R.id.progress_text)
            pauseButton = itemView.findViewById<ImageButton>(R.id.pause_button)
            downloadButton = itemView.findViewById<MaterialButton>(R.id.download_button)
            badgeRecommended = itemView.findViewById<CardView>(R.id.badge_recommended)
            badgeInstalled = itemView.findViewById<CardView>(R.id.badge_installed)
        }

        fun bind(model: HFModel, listener: OnModelSelectListener?) {
            // Extract clean model name (remove author prefix)
            var displayName: String = model.id ?: "Unknown"
            if (displayName.contains("/")) {
                displayName = displayName.substring(displayName.lastIndexOf("/") + 1)
            }
            modelName.text = displayName


            // Set description
            val desc = model.description
            if (!desc.isNullOrEmpty()) {
                modelDescription.text = desc
                modelDescription.visibility = View.VISIBLE
            } else {
                modelDescription.text = "A GGUF quantized language model optimized for efficient inference."
                modelDescription.visibility = View.VISIBLE
            }


            // File size
            if (model.totalFileSize > 0) {
                modelSize.setText(formatFileSize(model.totalFileSize))
            } else {
                modelSize.setText("N/A")
            }


            // Estimate RAM (typically 1.2-1.5x file size)
            if (model.totalFileSize > 0) {
                val estimatedRamBytes = (model.totalFileSize * 1.3).toLong()
                modelRam.setText(formatFileSize(estimatedRamBytes) + " RAM")
            } else {
                modelRam.setText("N/A")
            }


            // Quantization - extract from filename or use default
            val quantization = extractQuantization(model.id ?: "")
            modelQuant.text = quantization


            // Show recommended badge for high-rated models
            if (model.likes > 100) {
                badgeRecommended.setVisibility(View.VISIBLE)
            } else {
                badgeRecommended.setVisibility(View.GONE)
            }

            // Handle download/progress state
            val state: DownloadItem? = downloadStates.get(model.id)
            val isAlreadyDownloaded = downloadedRepos.contains(model.id)
            if (isAlreadyDownloaded) {
                progressLayout.setVisibility(View.GONE)
                // Hide download button when already installed
            } else if (state != null) {
                if (state.progress >= 100 || "Completed" == state.status) {
                    badgeInstalled.setVisibility(View.VISIBLE)
                    progressLayout.setVisibility(View.GONE)

                    // Show tick button for completed state
                    downloadButton.setVisibility(View.VISIBLE)
                    downloadButton.setIconResource(R.drawable.ic_check)
                    downloadButton.setText("Ready")
                    downloadButton.isEnabled = false // Or make it open the chat?

                } else {
                    badgeInstalled.setVisibility(View.GONE)
                    downloadButton.setVisibility(View.GONE)
                    progressLayout.setVisibility(View.VISIBLE)

                    if (state.isIndeterminate) {
                        downloadProgress.isIndeterminate = true
                    } else {
                        downloadProgress.isIndeterminate = false
                        downloadProgress.progress = state.progress
                    }

                    var text = state.status ?: "Downloading..."
                    if (!state.formattedSpeed.isNullOrEmpty()) {
                        text += " • " + state.formattedSpeed
                    }
                    progressText.text = text

                    pauseButton.setOnClickListener { v: View? ->
                        if (listener != null) {
                            listener.onCancelDownload(model)
                        }
                    }
                }
            } else {
                badgeInstalled.setVisibility(View.GONE)
                progressLayout.setVisibility(View.GONE)
                downloadButton.setVisibility(View.VISIBLE)
                downloadButton.setEnabled(true)
                downloadButton.setClickable(true)
                downloadButton.setIconResource(0)
                pauseButton.setOnClickListener(null)
                downloadProgress.setProgress(0)
                progressText.setText("")
            }


            // Download button click
            downloadButton.setOnClickListener { v: View? ->
                if (listener != null) {
                    listener.onModelSelected(model)
                }
            }

            itemView.setOnClickListener { v: View? ->
                if (listener != null) {
                    listener.onModelSelected(model)
                }
            }
        }

        private fun extractQuantization(modelId: String): String {
            // Common quantization patterns
            val quants = arrayOf(
                "Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M",
                "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS",
                "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"
            )

            val upperModelId = modelId.uppercase(Locale.getDefault())
            for (quant in quants) {
                if (upperModelId.contains(quant)) {
                    return quant
                }
            }
            return "Q4_K_M" // Default
        }

        private fun formatFileSize(bytes: Long): String {
            if (bytes <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
            var digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
            digitGroups = min(digitGroups, units.size - 1)
            return String.format(
                Locale.getDefault(),
                "%.1f %s",
                bytes / 1024.0.pow(digitGroups.toDouble()),
                units[digitGroups]
            )
        }
    }
}
