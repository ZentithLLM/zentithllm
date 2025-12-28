package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.DownloadItem;

public class DownloadAdapter extends RecyclerView.Adapter<DownloadAdapter.DownloadViewHolder> {

    private List<DownloadItem> downloads;
    private OnDownloadActionListener listener;

    public interface OnDownloadActionListener {
        void onCancelDownload(DownloadItem item);
    }

    public DownloadAdapter(OnDownloadActionListener listener) {
        this.downloads = new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public DownloadViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_download, parent, false);
        return new DownloadViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DownloadViewHolder holder, int position) {
        DownloadItem item = downloads.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return downloads.size();
    }

    public void addDownload(DownloadItem item) {
        downloads.add(item);
        notifyItemInserted(downloads.size() - 1);
    }

    public void updateDownload(int position, DownloadItem item) {
        if (position >= 0 && position < downloads.size()) {
            downloads.set(position, item);
            notifyItemChanged(position);
        }
    }

    public void removeDownload(int position) {
        if (position >= 0 && position < downloads.size()) {
            downloads.remove(position);
            notifyItemRemoved(position);
        }
    }

    public int findDownloadPosition(long downloadId) {
        for (int i = 0; i < downloads.size(); i++) {
            if (downloads.get(i).downloadId == downloadId) {
                return i;
            }
        }
        return -1;
    }

    public DownloadItem getDownload(int position) {
        if (position >= 0 && position < downloads.size()) {
            return downloads.get(position);
        }
        return null;
    }

    static class DownloadViewHolder extends RecyclerView.ViewHolder {
        TextView fileName, repo, status, speed, size;
        ProgressBar progressBar;
        MaterialButton cancelButton;

        public DownloadViewHolder(@NonNull View itemView) {
            super(itemView);
            fileName = itemView.findViewById(R.id.download_file_name);
            repo = itemView.findViewById(R.id.download_repo);
            status = itemView.findViewById(R.id.download_status);
            speed = itemView.findViewById(R.id.download_speed);
            size = itemView.findViewById(R.id.download_size);
            progressBar = itemView.findViewById(R.id.download_progress);
            cancelButton = itemView.findViewById(R.id.btn_cancel);
        }

        public void bind(DownloadItem item, OnDownloadActionListener listener) {
            fileName.setText(item.fileName);
            repo.setText(item.repo);
            status.setText(item.status);
            speed.setText(item.speed);
            size.setText(item.getFormattedSize());
            progressBar.setProgress(item.progress);

            cancelButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCancelDownload(item);
                }
            });
        }
    }
}
