package in.nishantapps.zentithllmai.fragments;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.FileSelectionAdapter;
import in.nishantapps.zentithllmai.models.HFFileInfo;
import in.nishantapps.zentithllmai.services.ModelDownloadService;
import in.nishantapps.zentithllmai.services.ModelDownloadService;
import in.nishantapps.zentithllmai.utils.DownloadRegistry;

public class FileSelectionBottomSheet extends BottomSheetDialogFragment implements 
        FileSelectionAdapter.OnFileSelectedListener {

    private RecyclerView filesRecycler;
    private FileSelectionAdapter adapter;
    private OnFileSelectedCallback callback;
    private String repoId;
    private BroadcastReceiver downloadProgressReceiver;
    private Map<String, Long> downloadIds;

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

    public static FileSelectionBottomSheet newInstanceWithInfo(List<HFFileInfo> fileInfos, String repoId, OnFileSelectedCallback callback) {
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
        args.putString("repoId", repoId);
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
        downloadIds = new HashMap<>();

        // Get files and repo from arguments
        Bundle args = getArguments();
        if (args != null) {
            repoId = args.getString("repoId");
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
                
                // Mark recommended files based on device capability
                markRecommendedFiles(fileInfos);
                
                adapter.setFiles(fileInfos);

                // Mark already-downloaded files for this repo and highlight
                if (repoId != null) {
                    DownloadRegistry registry = new DownloadRegistry(requireContext());
                    java.util.Set<String> downloaded = new java.util.HashSet<>();
                    java.util.Map<String, DownloadRegistry.DownloadRecord> all = registry.getAllRecords();
                    for (Map.Entry<String, DownloadRegistry.DownloadRecord> e : all.entrySet()) {
                        DownloadRegistry.DownloadRecord rec = e.getValue();
                        if (rec != null && repoId.equals(rec.repo)) {
                            downloaded.add(rec.fileName);
                        }
                    }
                    adapter.setDownloadedFiles(downloaded);
                }
            }
        }

        // Register broadcast receiver for download progress
        registerDownloadProgressReceiver();
    }

    private void registerDownloadProgressReceiver() {
        downloadProgressReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (ModelDownloadService.ACTION_PROGRESS.equals(intent.getAction())) {
                    String fileName = intent.getStringExtra(ModelDownloadService.EXTRA_FILE);
                    int progress = intent.getIntExtra(ModelDownloadService.EXTRA_PROGRESS, 0);
                    String status = intent.getStringExtra(ModelDownloadService.EXTRA_STATUS);
                    String repo = intent.getStringExtra(ModelDownloadService.EXTRA_REPO);

                    // Store download ID if available
                    long downloadId = intent.getLongExtra("downloadId", -1);
                    if (downloadId > 0) {
                        downloadIds.put(fileName, downloadId);
                    }

                    adapter.updateProgress(fileName, progress, status);
                }
            }
        };

        IntentFilter filter = new IntentFilter(ModelDownloadService.ACTION_PROGRESS);
        ContextCompat.registerReceiver(
                requireContext(),
                downloadProgressReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
        );
    }
    
    /**
     * Mark recommended files based on device RAM and quantization quality
     */
    private void markRecommendedFiles(List<FileSelectionAdapter.FileInfo> fileInfos) {
        long deviceRamMB = getDeviceRamMB();
        
        // Determine best quantization based on device RAM
        String[] recommendedQuants;
        if (deviceRamMB >= 8192) {
            // 8GB+ RAM: Q6_K, Q5_K_M, Q8_0
            recommendedQuants = new String[]{"Q6_K", "Q5_K_M", "Q8_0"};
        } else if (deviceRamMB >= 6144) {
            // 6-8GB RAM: Q5_K_M, Q4_K_M
            recommendedQuants = new String[]{"Q5_K_M", "Q4_K_M"};
        } else if (deviceRamMB >= 4096) {
            // 4-6GB RAM: Q4_K_M, Q5_K_M
            recommendedQuants = new String[]{"Q4_K_M", "Q5_K_M"};
        } else {
            // <4GB RAM: Q4_0, Q3_K_M
            recommendedQuants = new String[]{"Q4_0", "Q3_K_M", "Q4_K_M"};
        }
        
        // Mark files that match recommended quantizations
        for (FileSelectionAdapter.FileInfo file : fileInfos) {
            for (String quant : recommendedQuants) {
                if (file.quantization.equals(quant)) {
                    file.isRecommended = true;
                    break;
                }
            }
        }
        
        // Sort: recommended first, then by quantization quality
        fileInfos.sort((f1, f2) -> {
            if (f1.isRecommended != f2.isRecommended) {
                return f1.isRecommended ? -1 : 1;
            }
            return getQuantizationScore(f2.quantization) - getQuantizationScore(f1.quantization);
        });
    }
    
    /**
     * Get device RAM in MB
     */
    private long getDeviceRamMB() {
        ActivityManager activityManager = (ActivityManager) requireContext().getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memoryInfo);
        return memoryInfo.totalMem / (1024 * 1024);
    }
    
    /**
     * Score quantization quality (higher = better quality)
     */
    private int getQuantizationScore(String quant) {
        switch (quant) {
            case "F32": return 100;
            case "F16": return 90;
            case "Q8_0": return 80;
            case "Q6_K": return 70;
            case "Q5_K_M": return 60;
            case "Q4_K_M": return 50;
            case "Q4_0": return 40;
            case "Q3_K_M": return 30;
            default: return 0;
        }
    }

    @Override
    public void onFileSelected(String fileName) {
        if (callback != null) {
            callback.onFileSelected(fileName);
        }
        dismiss();
    }

    @Override
    public void onDownloadRequested(String fileName) {
        if (repoId == null) {
            android.widget.Toast.makeText(requireContext(), "Download not available", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        Intent downloadIntent = new Intent(requireContext(), ModelDownloadService.class);
        downloadIntent.setAction(ModelDownloadService.ACTION_START);
        downloadIntent.putExtra(ModelDownloadService.EXTRA_REPO, repoId);
        downloadIntent.putExtra(ModelDownloadService.EXTRA_FILE, fileName);

        ContextCompat.startForegroundService(requireContext(), downloadIntent);
    }

    @Override
    public void onCancelRequested(String fileName) {
        Intent cancelIntent = new Intent(requireContext(), ModelDownloadService.class);
        cancelIntent.setAction(ModelDownloadService.ACTION_CANCEL);
        cancelIntent.putExtra(ModelDownloadService.EXTRA_FILE, fileName);
        cancelIntent.putExtra(ModelDownloadService.EXTRA_REPO, repoId);
        requireContext().startService(cancelIntent);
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (downloadProgressReceiver != null) {
            requireContext().unregisterReceiver(downloadProgressReceiver);
        }
    }
}
