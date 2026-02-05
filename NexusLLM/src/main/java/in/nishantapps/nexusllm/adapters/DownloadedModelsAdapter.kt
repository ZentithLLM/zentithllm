package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.managers.ModelManager
import java.util.Locale

class DownloadedModelsAdapter(
    private val models: MutableList<ModelSpec>,
    private val listener: OnModelClickListener?,
    private val chatListener: OnChatClickListener?, // Add chat listener
    private val longListener: OnModelLongClickListener?,
    private val settingsListener: OnModelSettingsClickListener?
) : RecyclerView.Adapter<DownloadedModelsAdapter.ModelViewHolder?>() {

    // Track active model
    private var activeModelPath: String? = null

    // Method to update active model and refresh
    fun updateActiveModel(path: String?) {
        activeModelPath = path
        notifyDataSetChanged()
    }

    fun interface OnModelClickListener {
        fun onModelClick(model: ModelSpec?)
    }

    fun interface OnChatClickListener {
        fun onChatClick(model: ModelSpec?)
    }

    fun interface OnModelLongClickListener {
        fun onModelLongClick(model: ModelSpec?)
    }

    fun interface OnModelSettingsClickListener {
        fun onModelSettingsClick(model: ModelSpec?)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val view: View = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_downloaded_model, parent, false)
        return ModelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        val model = models.get(position)
        holder.title.setText(if (model.modelName != null) model.modelName else model.modelId)

        val subtitle = buildMeta(model)
        if (!subtitle.isEmpty()) {
            holder.subtitle!!.setText(subtitle)
            holder.subtitle.setVisibility(View.VISIBLE)
        } else {
            holder.subtitle!!.setVisibility(View.GONE)
        }

        holder.loadUnloadModel.setOnClickListener {
            listener?.onModelClick(model)
        }

        // Click on item to open chat
        holder.itemView.setOnClickListener {
             chatListener?.onChatClick(model)
        }

        // Check if this model is loaded
        val isLoaded = model.localPath != null && model.localPath == activeModelPath && ModelManager.isLoaded.value

        // Find TextView inside loadUnloadModel layout
        val loadText = holder.loadUnloadModel.findViewById<TextView>(R.id.textView2)
        if (loadText != null) {
            loadText.text = if (isLoaded) "Unload" else "Load"
        }

        holder.settingsButton.setOnClickListener {
            settingsListener?.onModelSettingsClick(model)
        }

        holder.itemView.setOnLongClickListener {
            if (longListener != null) {
                longListener.onModelLongClick(model)
                true
            } else {
                false
            }
        }
    }

    private fun buildMeta(model: ModelSpec): String {
        // Show only file size; omit path and RAM to keep UI clean
        if (model.fileSizeBytes > 0) {
            return humanSize(model.fileSizeBytes)
        }
        return ""
    }

    private fun humanSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        if (gb >= 1) return String.format(Locale.US, "%.2f GB", gb)
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb)
        if (kb >= 1) return String.format(Locale.US, "%.0f KB", kb)
        return bytes.toString() + " B"
    }

    override fun getItemCount(): Int {
        return models.size
    }

    class ModelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView
        val subtitle: TextView?
        val loadUnloadModel: View
        val settingsButton: View

        init {
            title = itemView.findViewById<TextView>(R.id.model_title)
            subtitle = itemView.findViewById<TextView?>(R.id.model_subtitle)
            loadUnloadModel = itemView.findViewById(R.id.load_unload_model)
            settingsButton = itemView.findViewById(R.id.imageView4)
        }
    }
}
