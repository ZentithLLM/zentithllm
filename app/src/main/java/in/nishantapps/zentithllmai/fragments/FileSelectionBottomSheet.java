package in.nishantapps.zentithllmai.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.FileSelectionAdapter;
import in.nishantapps.zentithllmai.models.HFFileInfo;

public class FileSelectionBottomSheet extends BottomSheetDialogFragment implements 
        FileSelectionAdapter.OnFileSelectedListener {

    private RecyclerView filesRecycler;
    private FileSelectionAdapter adapter;
    private OnFileSelectedCallback callback;

    public interface OnFileSelectedCallback {
        void onFileSelected(String fileName);
    }

    public static FileSelectionBottomSheet newInstance(List<String> files, OnFileSelectedCallback callback) {
        FileSelectionBottomSheet fragment = new FileSelectionBottomSheet();
        fragment.callback = callback;
        
        Bundle args = new Bundle();
        args.putStringArrayList("files", new ArrayList<>(files));
        fragment.setArguments(args);
        
        return fragment;
    }

    public static FileSelectionBottomSheet newInstanceWithInfo(List<HFFileInfo> fileInfos, OnFileSelectedCallback callback) {
        FileSelectionBottomSheet fragment = new FileSelectionBottomSheet();
        fragment.callback = callback;
        
        Bundle args = new Bundle();
        ArrayList<String> filenames = new ArrayList<>();
        ArrayList<Long> sizes = new ArrayList<>();
        ArrayList<String> types = new ArrayList<>();
        
        for (HFFileInfo info : fileInfos) {
            filenames.add(info.filename);
            sizes.add(info.size);
            types.add(info.getFileType());
        }
        
        args.putStringArrayList("files", filenames);
        args.putSerializable("sizes", sizes);
        args.putStringArrayList("types", types);
        args.putBoolean("hasDetailedInfo", true);
        fragment.setArguments(args);
        
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_file_selection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        filesRecycler = view.findViewById(R.id.files_recycler);
        filesRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        
        adapter = new FileSelectionAdapter(this);
        filesRecycler.setAdapter(adapter);

        // Get files from arguments
        Bundle args = getArguments();
        if (args != null) {
            List<String> files = args.getStringArrayList("files");
            boolean hasDetailedInfo = args.getBoolean("hasDetailedInfo", false);
            
            if (files != null) {
                List<FileSelectionAdapter.FileInfo> fileInfos = new ArrayList<>();
                
                if (hasDetailedInfo) {
                    // Use actual data from API
                    ArrayList<Long> sizes = (ArrayList<Long>) args.getSerializable("sizes");
                    ArrayList<String> types = args.getStringArrayList("types");
                    
                    for (int i = 0; i < files.size(); i++) {
                        String filename = files.get(i);
                        String type = (types != null && i < types.size()) ? types.get(i) : "Unknown";
                        String size = "Unknown";
                        
                        if (sizes != null && i < sizes.size()) {
                            long sizeBytes = sizes.get(i);
                            size = formatBytes(sizeBytes);
                        }
                        
                        fileInfos.add(new FileSelectionAdapter.FileInfo(filename, type, size));
                    }
                } else {
                    // Legacy method - estimate sizes
                    for (String file : files) {
                        String type = file.endsWith(".gguf") ? "GGUF Model" : "Task File";
                        String size = estimateFileSize(file);
                        fileInfos.add(new FileSelectionAdapter.FileInfo(file, type, size));
                    }
                }
                
                adapter.setFiles(fileInfos);
            }
        }
    }

    @Override
    public void onFileSelected(String fileName) {
        if (callback != null) {
            callback.onFileSelected(fileName);
        }
        dismiss();
    }

    private String formatBytes(long bytes) {
        if (bytes == 0) return "Unknown";
        
        double size = bytes;
        if (size < 1024) {
            return String.format("%.0f B", size);
        }
        
        size /= 1024;
        if (size < 1024) {
            return String.format("%.1f KB", size);
        }
        
        size /= 1024;
        if (size < 1024) {
            return String.format("%.1f MB", size);
        }
        
        size /= 1024;
        return String.format("%.2f GB", size);
    }

    private String estimateFileSize(String fileName) {
        // This is a placeholder - in a real scenario you might want to fetch actual file size
        // from the HuggingFace API
        if (fileName.contains("7B") || fileName.contains("7b")) {
            return "~4.5 GB";
        } else if (fileName.contains("13B") || fileName.contains("13b")) {
            return "~8 GB";
        } else if (fileName.contains("3B") || fileName.contains("3b")) {
            return "~2 GB";
        } else if (fileName.contains("1B") || fileName.contains("1b")) {
            return "~500 MB";
        }
        return "Unknown";
    }
}
