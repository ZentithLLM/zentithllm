package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.R
import java.util.Locale

class DownloadedModelsAdapter(
    private val models: MutableList<ModelSpec>,
    private val listener: OnModelClickListener?,
    private val longListener: OnModelLongClickListener?
) : RecyclerView.Adapter<DownloadedModelsAdapter.ModelViewHolder?>() {
    fun interface OnModelClickListener {
        fun onModelClick(model: ModelSpec?)
    }

    fun interface OnModelLongClickListener {
        fun onModelLongClick(model: ModelSpec?)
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

        holder.itemView.setOnClickListener {
            listener?.onModelClick(model)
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

        init {
            title = itemView.findViewById<TextView>(R.id.model_title)
            subtitle = itemView.findViewById<TextView?>(R.id.model_subtitle)
        }
    }
}
