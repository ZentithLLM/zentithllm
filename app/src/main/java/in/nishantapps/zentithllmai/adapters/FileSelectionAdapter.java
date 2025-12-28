package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;

public class FileSelectionAdapter extends RecyclerView.Adapter<FileSelectionAdapter.FileViewHolder> {

    public static class FileInfo {
        public String name;
        public String type;
        public String size;

        public FileInfo(String name, String type, String size) {
            this.name = name;
            this.type = type;
            this.size = size;
        }
    }

    private List<FileInfo> files;
    private OnFileSelectedListener listener;

    public interface OnFileSelectedListener {
        void onFileSelected(String fileName);
    }

    public FileSelectionAdapter(OnFileSelectedListener listener) {
        this.files = new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file_selection, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        FileInfo file = files.get(position);
        holder.bind(file, listener);
    }

    @Override
    public int getItemCount() {
        return files.size();
    }

    public void setFiles(List<FileInfo> newFiles) {
        this.files = new ArrayList<>(newFiles);
        notifyDataSetChanged();
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {
        TextView fileName, fileSize, fileType;

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            fileName = itemView.findViewById(R.id.file_name_text);
            fileSize = itemView.findViewById(R.id.file_size_text);
            fileType = itemView.findViewById(R.id.file_type_text);
        }

        public void bind(FileInfo file, OnFileSelectedListener listener) {
            fileName.setText(file.name);
            fileSize.setText(file.size);
            fileType.setText(file.type);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onFileSelected(file.name);
                }
            });
        }
    }
}
