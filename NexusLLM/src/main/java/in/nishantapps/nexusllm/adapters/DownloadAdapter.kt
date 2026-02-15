package `in`.nishantapps.nexusllm.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.R

class DownloadAdapter(private val listener: OnDownloadActionListener?) :
    RecyclerView.Adapter<DownloadAdapter.DownloadViewHolder>() {
    private val downloads: MutableList<DownloadItem>

    interface OnDownloadActionListener {
        fun onCancelDownload(item: DownloadItem?)
    }

    init {
        this.downloads = ArrayList<DownloadItem>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DownloadViewHolder {
        val view: View = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_download, parent, false)
        return DownloadViewHolder(view)
    }

    override fun onBindViewHolder(holder: DownloadViewHolder, position: Int) {
        val item: DownloadItem = downloads.get(position)
        holder.bind(item, listener)
    }

    override fun getItemCount(): Int {
        return downloads.size
    }

    fun addDownload(item: DownloadItem) {
        downloads.add(item)
        notifyItemInserted(downloads.size - 1)
    }

    fun updateDownload(position: Int, item: DownloadItem) {
        if (position >= 0 && position < downloads.size) {
            downloads.set(position, item)
            notifyItemChanged(position)
        }
    }

    fun removeDownload(position: Int) {
        if (position >= 0 && position < downloads.size) {
            downloads.removeAt(position)
            notifyItemRemoved(position)
        }
    }

    fun findDownloadPosition(downloadId: Long): Int {
        for (i in downloads.indices) {
            if (downloads.get(i).downloadId == downloadId) {
                return i
            }
        }
        return -1
    }

    class DownloadViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var fileName: TextView
        var repo: TextView
        var status: TextView
        var speed: TextView
        var size: TextView
        var progressBar: ProgressBar
        var cancelButton: MaterialButton

        init {
            fileName = itemView.findViewById<TextView>(R.id.download_file_name)
            repo = itemView.findViewById<TextView>(R.id.download_repo)
            status = itemView.findViewById<TextView>(R.id.download_status)
            speed = itemView.findViewById<TextView>(R.id.download_speed)
            size = itemView.findViewById<TextView>(R.id.download_size)
            progressBar = itemView.findViewById<ProgressBar>(R.id.download_progress)
            cancelButton = itemView.findViewById<MaterialButton>(R.id.btn_cancel)
        }

        fun bind(item: DownloadItem, listener: OnDownloadActionListener?) {
            fileName.setText(item.fileName)
            repo.setText(item.repo)
            status.setText(item.status)
            speed.setText(item.formattedSpeed)
            size.setText(item.formattedSize)
            progressBar.setProgress(item.progress)

            cancelButton.setOnClickListener {
                listener?.onCancelDownload(item)
            }
        }
    }
}
