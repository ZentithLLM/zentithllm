package `in`.nishantapps.nexusllm.adapters

import android.content.DialogInterface
import android.graphics.PorterDuff
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.CircularProgressIndicator
import `in`.nishantapps.nexusllm.R
import kotlin.collections.ArrayList
import kotlin.collections.HashMap
import kotlin.collections.HashSet
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet

class FileSelectionAdapter(private val listener: OnFileSelectedListener?) :
    RecyclerView.Adapter<FileSelectionAdapter.FileViewHolder?>() {
    class FileInfo(var name: String, var type: String?, var size: String?) {
        var isRecommended: Boolean = false
        var quantization: String
        var progress: Int = 0
        var isDownloading: Boolean = false
        var status: String? = ""

        init {
            this.quantization = extractQuantization(
                name
            )
        }

        companion object {
            private fun extractQuantization(filename: String): String {
                // Extract quantization from filename (e.g., Q4_K_M, Q5_K_M, F16, etc.)
                if (filename.contains("Q4_K_M")) return "Q4_K_M"
                if (filename.contains("Q5_K_M")) return "Q5_K_M"
                if (filename.contains("Q6_K")) return "Q6_K"
                if (filename.contains("Q8_0")) return "Q8_0"
                if (filename.contains("Q4_0")) return "Q4_0"
                if (filename.contains("Q3_K_M")) return "Q3_K_M"
                if (filename.contains("F16") || filename.contains("BF16")) return "F16"
                if (filename.contains("F32")) return "F32"
                return "Unknown"
            }
        }
    }

    private var files: MutableList<FileInfo>
    private val holderMap: MutableMap<String?, FileViewHolder?>
    private val hideButtonRunnables: MutableMap<String?, Runnable?>?
    private var downloadedFiles: MutableSet<String?> = HashSet<String?>()

    interface OnFileSelectedListener {
        fun onFileSelected(fileName: String?)
        fun onDownloadRequested(fileName: String?)
        fun onCancelRequested(fileName: String?)
    }

    init {
        this.files = ArrayList<FileInfo>()
        this.holderMap = HashMap<String?, FileViewHolder?>()
        this.hideButtonRunnables = HashMap<String?, Runnable?>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val view: View = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_file_selection, parent, false)
        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val file = files.get(position)
        // Provide downloaded set reference to holder
        holder.setDownloadedFiles(downloadedFiles)
        holder.bind(file, listener)
        // Store holder reference for direct updates
        holderMap.put(file.name, holder)
    }

    override fun getItemCount(): Int {
        return files.size
    }

    fun setFiles(newFiles: MutableList<FileInfo>) {
        this.files = ArrayList<FileInfo>(newFiles)
        notifyDataSetChanged()
    }

    fun setDownloadedFiles(files: MutableSet<String?>?) {
        this.downloadedFiles = if (files != null) HashSet<String?>(files) else HashSet<String?>()
        notifyDataSetChanged()
    }

    fun updateProgress(fileName: String?, progress: Int, status: String?) {
        for (info in files) {
            if (info.name == fileName) {
                info.progress = progress
                info.isDownloading = progress > 0 && progress < 100
                info.status = status


                // Update UI directly on the holder without rebinding
                val holder = holderMap.get(fileName)
                if (holder != null) {
                    holder.updateProgressUI(info)
                }
                break
            }
        }
    }

    class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var fileName: TextView
        var fileSize: TextView
        var fileType: TextView
        var recommendedBadge: TextView
        var progressText: TextView
        var progressIndicator: CircularProgressIndicator
        var downloadImage: ImageView
        var cardView: MaterialCardView
        private val handler = Handler(Looper.getMainLooper())
        private var showingCancelButton = false
        private var downloadedFiles: MutableSet<String?>? = null

        fun setDownloadedFiles(downloadedFiles: MutableSet<String?>?) {
            this.downloadedFiles = downloadedFiles
        }

        init {
            cardView = itemView as MaterialCardView
            fileName = itemView.findViewById<TextView>(R.id.file_name_text)
            fileSize = itemView.findViewById<TextView>(R.id.file_size_text)
            fileType = itemView.findViewById<TextView>(R.id.file_type_text)
            recommendedBadge = itemView.findViewById<TextView>(R.id.recommended_badge)
            progressIndicator =
                itemView.findViewById<CircularProgressIndicator>(R.id.circularProgressIndicator)
            progressText = itemView.findViewById<TextView>(R.id.textView3)
            downloadImage = itemView.findViewById<ImageView>(R.id.download_button_image)
        }

        fun bind(file: FileInfo, listener: OnFileSelectedListener?) {
            fileName.setText(file.name)
            fileSize.setText(file.size)


            // Show quantization in file type if available
            var typeText = file.type
            if (file.quantization != "Unknown") {
                typeText += " • " + file.quantization
            }
            fileType.setText(typeText)


            // Show/hide recommended badge
            if (file.isRecommended) {
                recommendedBadge.setVisibility(View.VISIBLE)
                cardView.setCardBackgroundColor(
                    itemView.getContext().getColor(android.R.color.holo_green_light)
                )
                itemView.setAlpha(1.0f)
            } else {
                recommendedBadge.setVisibility(View.GONE)
                cardView.setCardBackgroundColor(itemView.getContext().getColor(R.color.bg_new))
                itemView.setAlpha(0.7f)
            }

            // Initial UI setup
            updateProgressUI(file)

            // If file is already downloaded, highlight and lock button as tick
            val isDownloaded = downloadedFiles != null && downloadedFiles!!.contains(file.name)
            if (isDownloaded) {
                cardView.setStrokeWidth(3)
                cardView.setStrokeColor(itemView.getContext().getColor(R.color.text_color))
                downloadImage.setVisibility(View.VISIBLE)
                downloadImage.setImageResource(R.drawable.ic_check)
                downloadImage.setColorFilter(
                    itemView.getContext().getColor(R.color.text_color),
                    PorterDuff.Mode.SRC_IN
                )
                downloadImage.setEnabled(false)
                downloadImage.setClickable(false)
                progressIndicator.setVisibility(View.INVISIBLE)
                progressText.setVisibility(View.INVISIBLE)
            } else {
                cardView.setStrokeWidth(0)
                downloadImage.setColorFilter(null)
                downloadImage.setEnabled(true)
                downloadImage.setClickable(true)
            }

            // Download image click to start download (disabled if already downloaded)
            downloadImage.setOnClickListener {
                val isDownloadedNow =
                    downloadedFiles != null && downloadedFiles!!.contains(file.name)
                if (!isDownloadedNow && !file.isDownloading && listener != null) {
                    listener.onDownloadRequested(file.name)
                }
            }

            // Text view click to show cancel button
            progressText.setOnClickListener {
                if (file.isDownloading && !showingCancelButton) {
                    showCancelButton(file, listener)
                }
            }

            itemView.setOnClickListener {
                if (!file.isDownloading && listener != null) {
                    listener.onFileSelected(file.name)
                }
            }
        }

        fun updateProgressUI(file: FileInfo) {
            // Only update progress, don't rebind everything
            if (file.isDownloading && !showingCancelButton) {
                // Keep text visible during download
                fileName.setVisibility(View.VISIBLE)
                fileSize.setVisibility(View.VISIBLE)
                fileType.setVisibility(View.VISIBLE)

                progressIndicator.setVisibility(View.VISIBLE)
                // Show indeterminate until we get actual progress
                if (file.progress <= 0) {
                    progressIndicator.setIndeterminate(true)
                    progressText.setVisibility(View.VISIBLE)
                    progressText.setText("Starting...")
                } else {
                    progressIndicator.setIndeterminate(false)
                    progressIndicator.setProgress(file.progress)
                    progressText.setVisibility(View.VISIBLE)
                    progressText.setText(file.progress.toString() + "%")
                }


                // Hide download image until user requests cancel
                downloadImage.setVisibility(View.GONE)
            } else if (!file.isDownloading) {
                // Show all text content when not downloading
                fileName.setVisibility(View.VISIBLE)
                fileSize.setVisibility(View.VISIBLE)
                fileType.setVisibility(View.VISIBLE)

                progressIndicator.setVisibility(View.INVISIBLE)
                progressIndicator.setIndeterminate(false)
                progressIndicator.setProgress(0)
                progressText.setVisibility(View.INVISIBLE)


                // Show download button (unless already marked downloaded externally)
                val isDownloaded = downloadedFiles != null && downloadedFiles!!.contains(file.name)
                downloadImage.setVisibility(View.VISIBLE)
                if (isDownloaded) {
                    downloadImage.setImageResource(android.R.drawable.checkbox_on_background)
                    downloadImage.setColorFilter(
                        itemView.getContext().getColor(R.color.text_color),
                        PorterDuff.Mode.SRC_IN
                    )
                    downloadImage.setEnabled(false)
                    downloadImage.setClickable(false)
                } else {
                    downloadImage.setImageResource(R.drawable.ic_download)
                    downloadImage.setColorFilter(null)
                    downloadImage.setEnabled(true)
                    downloadImage.setClickable(true)
                }
            }
        }

        private fun showCancelButton(file: FileInfo, listener: OnFileSelectedListener?) {
            showingCancelButton = true


            // Hide progress text and show cancel button
            progressText.setVisibility(View.GONE)
            downloadImage.setVisibility(View.VISIBLE)
            downloadImage.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)

            downloadImage.setOnClickListener {
                // Show confirmation dialog
                AlertDialog.Builder(itemView.getContext())
                    .setTitle("Cancel Download?")
                    .setMessage("Are you sure you want to cancel downloading " + file.name + "?")
                    .setPositiveButton(
                        "Cancel Download"
                    ) { dialog: DialogInterface?, which: Int ->
                        if (listener != null) {
                            listener.onCancelRequested(file.name)
                        }
                    }
                    .setNegativeButton("Keep Downloading", null)
                    .show()
            }

            // Auto-hide cancel button after 5 seconds
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({
                if (showingCancelButton) {
                    showingCancelButton = false
                    progressText.setVisibility(View.VISIBLE)
                    downloadImage.setVisibility(View.GONE)
                }
            }, 5000)
        }
    }
}
