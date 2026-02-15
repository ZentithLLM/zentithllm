package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.HuggingFaceModel
import kotlin.math.min

class ModelBrowserAdapter(private val listener: OnModelClickListener?) :
    RecyclerView.Adapter<ModelBrowserAdapter.ModelViewHolder?>() {
    private var models: MutableList<HuggingFaceModel>

    interface OnModelClickListener {
        fun onModelClick(model: HuggingFaceModel?)
    }

    init {
        this.models = ArrayList<HuggingFaceModel>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModelViewHolder {
        val view: View = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_model_browser, parent, false)
        return ModelViewHolder(view)
    }

    override fun onBindViewHolder(holder: ModelViewHolder, position: Int) {
        val model: HuggingFaceModel = models.get(position)
        holder.bind(model, listener)
    }

    override fun getItemCount(): Int {
        return models.size
    }

    fun setModels(models: List<HuggingFaceModel>?) {
        this.models = if (models != null) ArrayList(models) else ArrayList<HuggingFaceModel>()
        notifyDataSetChanged()
    }

    fun clearModels() {
        this.models.clear()
        notifyDataSetChanged()
    }

    class ModelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var modelName: TextView
        var downloads: TextView
        var likes: TextView
        var fileCount: TextView
        var tags: TextView

        init {
            modelName = itemView.findViewById<TextView>(R.id.model_name)
            downloads = itemView.findViewById<TextView>(R.id.model_downloads)
            likes = itemView.findViewById<TextView>(R.id.model_likes)
            fileCount = itemView.findViewById<TextView>(R.id.file_count)
            tags = itemView.findViewById<TextView>(R.id.model_tags)
        }

        fun bind(model: HuggingFaceModel, listener: OnModelClickListener?) {
            modelName.setText(model.fullName)


            // Format downloads
            downloads.setText(formatNumber(model.downloads))


            // Format likes
            likes.setText(model.likes.toString())


            // File count
            val ggufCount: Int = model.ggufFileCount
            val taskCount: Int = model.taskFileCount
            val fileText = StringBuilder()
            if (ggufCount > 0) {
                fileText.append(ggufCount).append(" .gguf")
            }
            if (taskCount > 0) {
                if (fileText.length > 0) fileText.append(", ")
                fileText.append(taskCount).append(" .task")
            }
            if (fileText.length == 0) {
                fileText.append("No files")
            }
            fileCount.setText(fileText.toString())


            // Tags
            val modelTags = model.tags
            if (modelTags != null && !modelTags.isEmpty()) {
                val tagText = StringBuilder()
                val maxTags = min(modelTags.size, 5)
                for (i in 0..<maxTags) {
                    if (i > 0) tagText.append(" • ")
                    tagText.append(modelTags.get(i))
                }
                tags.setText(tagText.toString())
                tags.setVisibility(View.VISIBLE)
            } else {
                tags.setVisibility(View.GONE)
            }

            itemView.setOnClickListener { v: View? ->
                if (listener != null) {
                    listener.onModelClick(model)
                }
            }
        }

        private fun formatNumber(number: Int): String {
            if (number < 1000) return number.toString()
            if (number < 1000000) return String.format(java.util.Locale.US, "%.1fK", number / 1000.0)
            return String.format(java.util.Locale.US, "%.1fM", number / 1000000.0)
        }
    }
}
