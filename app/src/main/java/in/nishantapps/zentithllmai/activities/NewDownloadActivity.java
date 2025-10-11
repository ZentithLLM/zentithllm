package in.nishantapps.zentithllmai.activities;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.graphics.Canvas;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.DownloadService;
import in.nishantapps.zentithllmai.extras.urlParser;

public class NewDownloadActivity extends AppCompatActivity {

    private RecyclerView modelsRecyclerView;
    private TextInputLayout searchEditText;
    private ModelsAdapter modelsAdapter;
    private final List<ModelEntry> allModels = new ArrayList<>();
    private LoadingIndicator loadingModelsProgression;

    // Broadcast receiver for download progress
    private BroadcastReceiver downloadProgressReceiver;
    private boolean isDownloadServiceRunning = false;
    private String currentDownloadingUrl = null;
    private SharedPreferences downloadPrefs;

    // Cache expiry (1 day)
    private static final long CACHE_MAX_AGE = 24 * 60 * 60 * 1000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_download);

        searchEditText = findViewById(R.id.modelSearch);
        modelsRecyclerView = findViewById(R.id.modelLists);
        loadingModelsProgression = findViewById(R.id.loadingModelsProgression);


        modelsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        modelsAdapter = new ModelsAdapter(new ArrayList<>());
        modelsRecyclerView.setAdapter(modelsAdapter);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Get the EditText from TextInputLayout and add TextWatcher
        if (searchEditText.getEditText() != null) {
            searchEditText.getEditText().addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                filterModels(s != null ? s.toString() : "");
            }
            });
        }


        // Initialize shared preferences for download state
        downloadPrefs = getSharedPreferences("download_state", MODE_PRIVATE);
        
        // Check for active downloads and set up broadcast receiver
        setupDownloadMonitoring();
        checkForActiveDownload();
        restoreDownloadState();

        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.VISIBLE);
        new Thread(this::loadRemoteModels).start();
    }

    private File getCacheFile(String name) {
        return new File(getCacheDir(), name);
    }

    private String readFile(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedReader br = new BufferedReader(new InputStreamReader(fis))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void writeFile(File file, String content) {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(content.getBytes());
        } catch (Exception ignored) {}
    }

    private void loadRemoteModels() {
        try {
            File cacheFile = getCacheFile("litert_models.json");
            String jsonResponse = null;

            if (cacheFile.exists() &&
                    (System.currentTimeMillis() - cacheFile.lastModified()) < CACHE_MAX_AGE) {
                jsonResponse = readFile(cacheFile);
            }

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                URL url = new URL("https://huggingface.co/api/models?author=litert-community&sort=lastModified&direction=-1&limit=100");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                int code = conn.getResponseCode();
                if (code != 200) return;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                jsonResponse = sb.toString();
                writeFile(cacheFile, jsonResponse);
            }

            org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
            List<ModelEntry> fetched = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("modelId", o.optString("id", null));
                if (id == null || !id.startsWith("litert-community/")) continue;
                ModelEntry entry = new ModelEntry();
                entry.name = id.substring(id.indexOf('/') + 1);
                entry.repoId = id;
                entry.files = fetchModelFiles(id);
                fetched.add(entry);
            }

            String finalJsonResponse = jsonResponse;
            runOnUiThread(() -> {
                allModels.clear();
                allModels.addAll(fetched);
                String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                filterModels(q);
                if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);
            });
        } catch (Exception ignored) {}
    }

    private List<FileEntry> fetchModelFiles(String repoId) {
        try {
            File cacheFile = getCacheFile(repoId.replace("/", "_") + ".json");
            String jsonResponse = null;

            if (cacheFile.exists() &&
                    (System.currentTimeMillis() - cacheFile.lastModified()) < CACHE_MAX_AGE) {
                jsonResponse = readFile(cacheFile);
            }

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                URL url = new URL("https://huggingface.co/api/models/" + repoId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(20000);
                int code = conn.getResponseCode();
                if (code != 200) return null;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                jsonResponse = sb.toString();
                writeFile(cacheFile, jsonResponse);
            }

            org.json.JSONObject obj = new org.json.JSONObject(jsonResponse);
            org.json.JSONArray siblings = obj.optJSONArray("siblings");
            List<FileEntry> files = new ArrayList<>();
            if (siblings != null) {
                for (int i = 0; i < siblings.length(); i++) {
                    org.json.JSONObject s = siblings.optJSONObject(i);
                    if (s == null) continue;
                    String filename = s.optString("rfilename", null);
                    if (filename == null) continue;
                    if (filename.endsWith(".task")) {
                        FileEntry fe = new FileEntry();
                        fe.displayName = filename;
                        fe.downloadUrl = "https://huggingface.co/" + repoId + "/resolve/main/" + filename;
                        org.json.JSONObject tagData = generateModelTag(filename);
                        fe.tags = tagData.optString("tag", "unknown");
                        fe.context = tagData.optInt("context", 0);
                        fe.description = tagData.optString("description", "No description");
                        files.add(fe);
                    }
                }
            }
            return files;
        } catch (Exception e) {
            return null;
        }
    }

    private void filterModels(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<ModelEntry> result = new ArrayList<>();
        if (q.isEmpty()) {
            for (ModelEntry m : allModels) {
                ModelEntry copy = new ModelEntry();
                copy.name = m.name;
                copy.files = m.files != null ? new ArrayList<>(m.files) : new ArrayList<>();
                result.add(copy);
            }
            modelsAdapter.updateData(result);
            modelsAdapter.expanded.clear();
            modelsAdapter.notifyDataSetChanged();
            return;
        }
        for (ModelEntry m : allModels) {
            boolean nameMatches = m.name != null && m.name.toLowerCase().contains(q);
            List<FileEntry> filesMatched = new ArrayList<>();
            if (m.files != null) {
                for (FileEntry f : m.files) {
                    String base = f.displayName != null ? f.displayName : "";
                    String pretty = prettyName(base);
                    if (base.toLowerCase().contains(q) || pretty.toLowerCase().contains(q)) {
                        filesMatched.add(f);
                    }
                }
            }
            if (nameMatches || !filesMatched.isEmpty()) {
                ModelEntry copy = new ModelEntry();
                copy.name = m.name;
                copy.files = nameMatches ? (m.files != null ? new ArrayList<>(m.files) : new ArrayList<>()) : filesMatched;
                result.add(copy);
            }
        }
        modelsAdapter.updateData(result);
        modelsAdapter.expanded.clear();
        for (ModelEntry m : result) modelsAdapter.expanded.add(m.name);
        modelsAdapter.notifyDataSetChanged();
    }

    private class ModelsAdapter extends RecyclerView.Adapter<ModelsAdapter.ModelViewHolder> {
        private final List<ModelEntry> items;
        private final Set<String> expanded = new HashSet<>();

        ModelsAdapter(List<ModelEntry> items) {
            this.items = items != null ? items : new ArrayList<>();
        }

        void updateData(List<ModelEntry> newItems) {
            this.items.clear();
            if (newItems != null) {
                for (ModelEntry m : newItems) {
                    if (m != null && m.files != null && !m.files.isEmpty()) {
                        this.items.add(m);
                    }
                }
            }
            notifyDataSetChanged();
        }

        @Override
        public ModelViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.new_download_ui, parent, false);
            return new ModelViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ModelViewHolder holder, int position) {
            ModelEntry model = items.get(position);
            holder.modelName.setText(prettyModelName(model.name));
            holder.filesRecycler.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
            FilesInnerAdapter filesAdapter = new FilesInnerAdapter(model.files);
            holder.filesRecycler.setAdapter(filesAdapter);
            
            // Add swipe gesture to files RecyclerView
            ItemTouchHelper itemTouchHelper = new ItemTouchHelper(createSwipeCallback(filesAdapter));
            itemTouchHelper.attachToRecyclerView(holder.filesRecycler);
            
            boolean isExpanded = expanded.contains(model.name);
            holder.filesRecycler.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.itemView.setOnClickListener(v -> {
                if (expanded.contains(model.name)) {
                    expanded.remove(model.name);
                } else {
                    expanded.add(model.name);
                }
                notifyItemChanged(holder.getAdapterPosition());
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class ModelViewHolder extends RecyclerView.ViewHolder {
            TextView modelName;
            RecyclerView filesRecycler;
            ModelViewHolder(View itemView) {
                super(itemView);
                modelName = itemView.findViewById(R.id.modelNameNew);
                filesRecycler = itemView.findViewById(R.id.avilableFIles);
            }
        }
    }

    private class FilesInnerAdapter extends RecyclerView.Adapter<FilesInnerAdapter.FileVH> {
        private final List<FileEntry> files;
        private RecyclerView recyclerView;
        
        FilesInnerAdapter(List<FileEntry> files) { this.files = files != null ? files : new ArrayList<>(); }
        
        @Override
        public void onAttachedToRecyclerView(RecyclerView recyclerView) {
            super.onAttachedToRecyclerView(recyclerView);
            this.recyclerView = recyclerView;
        }
        
        public RecyclerView getRecyclerView() {
            return recyclerView;
        }
        
        public List<FileEntry> getFiles() {
            return files;
        }

        @Override
        public FileVH onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.download_list, parent, false);
            return new FileVH(view);
        }

        @Override
        public void onBindViewHolder(FileVH holder, int position) {
            FileEntry f = files.get(position);
            holder.title.setText(prettyName(f.displayName));
            holder.modelDesc.setText(f.description);
            //convert int to string
            String conxtNo = f.context > 0 ? String.valueOf(f.context) : "N/A";
            holder.contextNumber.setText(conxtNo);
            holder.tagName.setText(f.tags != null ? f.tags : "unknown");



            // Check if this file is currently being downloaded
            boolean isDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(f.downloadUrl);
            boolean isFileDownloaded = isFileDownloaded(f);
            android.util.Log.d("NewDownloadActivity", "File: " + f.displayName + ", isDownloading: " + isDownloading + ", isDownloaded: " + isFileDownloaded + ", currentUrl: " + currentDownloadingUrl);
            
            // Check if any download is active (not just this file)
            boolean anyDownloadActive = currentDownloadingUrl != null;
            
            if (isDownloading) {
                // Currently downloading - show download progress (blue)
                android.util.Log.d("NewDownloadActivity", "Showing download progress for: " + f.displayName);
                holder.downloadIcon.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.VISIBLE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.fileDownloadProgress.setProgress(0);
                holder.fileProgressPercentage.setText("0%");
                holder.itemView.setTag(f.downloadUrl);
            } else if (isFileDownloaded) {
                // File is downloaded - show arrow button
                holder.downloadIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setAlpha(1.0f);
                holder.itemView.setTag(null);
                holder.arrowIcon.setOnClickListener(v -> {
                    // Show loading indicator while launching model
                    showModelLoading(holder);
                    
                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Only pass the essential model path, not download parameters
                    uiIntent.putExtra("loaded_model_path", f.downloadUrl);
                    uiIntent.putExtra("loaded_model_name", prettyName(f.displayName));
                    holder.itemView.getContext().startActivity(uiIntent);
                });
            } else if (anyDownloadActive) {
                // Another file is downloading, disable this download button
                holder.downloadIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.itemView.setTag(null);
                // Make download icon appear disabled
                holder.downloadIcon.setAlpha(0.3f);
                holder.downloadIcon.setOnClickListener(v -> {
                    Toast.makeText(holder.itemView.getContext(), "Another download is in progress. Please wait.", Toast.LENGTH_SHORT).show();
                });
            } else {
                // No downloads active, enable download button
                holder.downloadIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.itemView.setTag(null);
                holder.downloadIcon.setAlpha(1.0f);
                holder.downloadIcon.setOnClickListener(v -> {
                    onRemoteFileSelected(f);
                });
            }
            
            holder.itemView.setOnClickListener(v -> {
                if (isDownloading) {
                    // Do nothing if this file is downloading
                    return;
                } else if (isFileDownloaded) {
                    // Show loading indicator while launching model
                    showModelLoading(holder);
                    
                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Only pass the essential model path, not download parameters
                    uiIntent.putExtra("loaded_model_path", f.downloadUrl);
                    uiIntent.putExtra("loaded_model_name", prettyName(f.displayName));
                    holder.itemView.getContext().startActivity(uiIntent);
                } else if (anyDownloadActive) {
                    // Show message if another download is active
                    Toast.makeText(holder.itemView.getContext(), "Another download is in progress. Please wait.", Toast.LENGTH_SHORT).show();
                } else {
                    // No downloads active, allow download
                    onRemoteFileSelected(f);
                }
            });
        }

        @Override
        public int getItemCount() { return files.size(); }

        class FileVH extends RecyclerView.ViewHolder {
            TextView title, modelDesc, contextNumber, tagName;
            ImageView downloadIcon;
            ImageView arrowIcon;
            CircularProgressIndicator fileDownloadProgress;
            TextView fileProgressPercentage;
            View progressLayout;
            CircularProgressIndicator fileLoadingProgress;
            TextView fileLoadingText;
            View loadingLayout;
            View swipeActionBackground;
            ImageView swipeActionIcon;


            public FileVH(View itemView) {
                super(itemView);
                this.title = itemView.findViewById(R.id.fileName);
                this.modelDesc = itemView.findViewById(R.id.model_desc);
                this.contextNumber = itemView.findViewById(R.id.contextNumber);
                this.tagName = itemView.findViewById(R.id.tagName);
                this.downloadIcon = itemView.findViewById(R.id.fileDownload);
                this.arrowIcon = itemView.findViewById(R.id.fileArrow);
                this.progressLayout = itemView.findViewById(R.id.progressLayout);
                this.fileDownloadProgress = itemView.findViewById(R.id.fileDownloadProgress);
                this.fileProgressPercentage = itemView.findViewById(R.id.fileProgressPercentage);
                this.loadingLayout = itemView.findViewById(R.id.loadingLayout);
                this.fileLoadingProgress = itemView.findViewById(R.id.fileLoadingProgress);
                this.fileLoadingText = itemView.findViewById(R.id.fileLoadingText);
                this.swipeActionBackground = itemView.findViewById(R.id.swipeActionBackground);
                this.swipeActionIcon = itemView.findViewById(R.id.swipeActionIcon);
            }
        }
    }

    private String prettyName(String filename) {
        if (filename == null) return "";
        String name = filename;
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        name = name.replace('-', ' ').replace('_', ' ').trim();
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            String out = p.substring(0, 1).toUpperCase() + p.substring(1).toLowerCase();
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        return sb.toString();
    }

    private void onRemoteFileSelected(FileEntry file) {
        if (file == null || file.downloadUrl == null) {
            Toast.makeText(this, "Invalid file", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Set the downloading URL immediately when user selects a file
        currentDownloadingUrl = file.downloadUrl;
        android.util.Log.d("NewDownloadActivity", "Setting currentDownloadingUrl to: " + currentDownloadingUrl);
        
        // Save download state to preferences
        saveDownloadState(file.downloadUrl);
        
        // Update UI to show progress state immediately
        modelsAdapter.notifyDataSetChanged();
        Toast.makeText(this, "Starting download...", Toast.LENGTH_SHORT).show();
        
        // Start download service first
        String modelName = prettyModelName(file.displayName != null ? file.displayName : "Model");
        String fileName = file.displayName != null ? file.displayName : urlParser.getRepoName(file.downloadUrl);
        
        Intent downloadIntent = new Intent(this, DownloadService.class);
        downloadIntent.putExtra("url", file.downloadUrl);
        downloadIntent.putExtra("fileName", fileName);
        downloadIntent.putExtra("modelName", modelName);
        downloadIntent.putExtra("modelImage", "");
        downloadIntent.putExtra("modelCompany", "LiteRT");
        downloadIntent.putExtra("modelSize", "-");
        downloadIntent.putExtra("modelDownloadUrl", file.downloadUrl);
        
        startService(downloadIntent);
        
        // Wait a moment for UI to update, then navigate
        new android.os.Handler().postDelayed(() -> {
            Intent uiIntent = new Intent(this, NewUIActivity.class);
            uiIntent.putExtra("model_url", file.downloadUrl);
            uiIntent.putExtra("model_fileName", fileName);
            uiIntent.putExtra("model_modelName", modelName);
            uiIntent.putExtra("model_modelImage", "");
            uiIntent.putExtra("model_modelCompany", "LiteRT");
            uiIntent.putExtra("model_modelSize", "-");
            uiIntent.putExtra("model_modelDownloadUrl", file.downloadUrl);
            startActivity(uiIntent);
        }, 500); // 500ms delay to see progress bar
    }

    private static class ModelEntry {
        String name;
        List<FileEntry> files;
        String repoId;
    }

    private static class FileEntry {
        int context;
         String description;
        String displayName;
        String downloadUrl;
        String tags;

    }

    private String prettyModelName(String raw) {
        if (raw == null) return "";
        String name = raw.replace('-', ' ').replace('_', ' ').trim();
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            String out = p.substring(0, 1).toUpperCase() + (p.length() > 1 ? p.substring(1).toLowerCase() : "");
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        return sb.toString();
    }

    private void showModelLoading(FilesInnerAdapter.FileVH holder) {
        // Hide other UI elements and show loading indicator
        holder.downloadIcon.setVisibility(View.GONE);
        holder.arrowIcon.setVisibility(View.GONE);
        holder.progressLayout.setVisibility(View.GONE);
        holder.loadingLayout.setVisibility(View.VISIBLE);
        
        // Auto-hide loading after 2 seconds (model should be launching)
        new Handler(getMainLooper()).postDelayed(() -> {
            if (holder.loadingLayout != null) {
                holder.loadingLayout.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.VISIBLE);
            }
        }, 2000);
    }

    private ItemTouchHelper.SimpleCallback createSwipeCallback(FilesInnerAdapter adapter) {
        return new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position >= 0 && position < adapter.files.size()) {
                    FileEntry file = adapter.files.get(position);
                    handleSwipeAction(file, adapter, position);
                }
            }

            @Override
            public void onChildDraw(Canvas c, RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    View itemView = viewHolder.itemView;
                    View foregroundCard = itemView.findViewById(R.id.foregroundCard);
                    View swipeBackground = itemView.findViewById(R.id.swipeActionBackground);
                    ImageView swipeIcon = itemView.findViewById(R.id.swipeActionIcon);
                    
                    if (foregroundCard != null && swipeBackground != null && swipeIcon != null) {
                        // Determine which action to show based on file state
                        int position = viewHolder.getAdapterPosition();
                        if (position >= 0 && position < adapter.files.size()) {
                            FileEntry file = adapter.files.get(position);
                            boolean isCurrentlyDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(file.downloadUrl);
                            
                            if (isCurrentlyDownloading) {
                                // Show cancel icon and red background
                                swipeBackground.setBackgroundColor(0xFFFF5722); // Red
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
                            } else if (isFileDownloaded(file)) {
                                // Show delete icon and red background
                                swipeBackground.setBackgroundColor(0xFFFF5722); // Red
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_delete);
                            } else {
                                // Show disabled state
                                swipeBackground.setBackgroundColor(0xFF9E9E9E); // Gray
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_info_details);
                            }
                        }
                        
                        // Limit swipe distance to show partial reveal
                        float maxSwipe = itemView.getWidth() * 0.3f; // 30% of width
                        float clampedDX = Math.max(-maxSwipe, dX);
                        
                        // Show background when swiping left
                        if (clampedDX < 0) {
                            swipeBackground.setVisibility(View.VISIBLE);
                        } else {
                            swipeBackground.setVisibility(View.GONE);
                        }
                        
                        // Move the foreground card
                        foregroundCard.setTranslationX(clampedDX);
                        
                        // Don't call super to prevent default behavior
                        return;
                    }
                }
                
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }

            @Override
            public float getSwipeThreshold(RecyclerView.ViewHolder viewHolder) {
                return 0.3f; // Trigger action at 30% swipe
            }

            @Override
            public void clearView(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                
                // Reset the view position when swipe is released
                View itemView = viewHolder.itemView;
                View foregroundCard = itemView.findViewById(R.id.foregroundCard);
                View swipeBackground = itemView.findViewById(R.id.swipeActionBackground);
                
                if (foregroundCard != null) {
                    foregroundCard.setTranslationX(0);
                }
                if (swipeBackground != null) {
                    swipeBackground.setVisibility(View.GONE);
                }
            }
        };
    }

    private void handleSwipeAction(FileEntry file, FilesInnerAdapter adapter, int position) {
        boolean isCurrentlyDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(file.downloadUrl);
        
        if (isCurrentlyDownloading) {
            // Cancel download
            showCancelDownloadDialog(adapter, position);
        } else {
            // Check if file is downloaded and show delete option
            if (isFileDownloaded(file)) {
                showDeleteFileDialog(file, adapter, position);
            } else {
                // File not downloaded, restore item
                adapter.notifyItemChanged(position);
                Toast.makeText(this, "File not downloaded yet", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showCancelDownloadDialog(FilesInnerAdapter adapter, int position) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancel Download")
                .setMessage("Are you sure you want to cancel the current download?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    // Send cancel broadcast
                    Intent cancelIntent = new Intent("CANCEL_DOWNLOAD");
                    LocalBroadcastManager.getInstance(this).sendBroadcast(cancelIntent);
                    
                    currentDownloadingUrl = null;
                    clearDownloadState();
                    
                    // Refresh UI
                    runOnUiThread(() -> {
                        modelsAdapter.notifyDataSetChanged();
                        Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("No", (dialog, which) -> {
                    // Restore item position
                    adapter.notifyItemChanged(position);
                })
                .setOnCancelListener(dialog -> {
                    // Restore item position if dialog is cancelled
                    adapter.notifyItemChanged(position);
                })
                .show();
    }

    private void showDeleteFileDialog(FileEntry file, FilesInnerAdapter adapter, int position) {
        String fileName = file.displayName != null ? file.displayName : "file";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete File")
                .setMessage("Are you sure you want to delete " + fileName + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (deleteDownloadedFile(file)) {
                        Toast.makeText(this, "File deleted successfully", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show();
                    }
                    adapter.notifyItemChanged(position);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    adapter.notifyItemChanged(position);
                })
                .setOnCancelListener(dialog -> {
                    adapter.notifyItemChanged(position);
                })
                .show();
    }

    private boolean isFileDownloaded(FileEntry file) {
        try {
            // Use the same URL parsing logic as DownloadService
            String repoName = urlParser.getRepoName(file.downloadUrl);
            String fileName = urlParser.getFilename(file.downloadUrl);
            
            // Create directory path: llms/reponame_split_by_first_dot_lowercase
            String dirName = repoName.split("\\.")[0].toLowerCase();
            File modelDir = new File(getFilesDir(), "llms/" + dirName);
            
            if (!modelDir.exists()) {
                android.util.Log.d("NewDownloadActivity", "Model directory doesn't exist: " + modelDir.getAbsolutePath());
                return false;
            }
            
            File downloadedFile = new File(modelDir, fileName);
            boolean exists = downloadedFile.exists() && downloadedFile.length() > 0;
            
            android.util.Log.d("NewDownloadActivity", "Checking file: " + downloadedFile.getAbsolutePath() + ", exists: " + exists);
            return exists;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error checking if file is downloaded for URL: " + file.downloadUrl, e);
            return false;
        }
    }

    private boolean deleteDownloadedFile(FileEntry file) {
        try {
            // Use the same URL parsing logic as DownloadService
            String repoName = urlParser.getRepoName(file.downloadUrl);
            String fileName = urlParser.getFilename(file.downloadUrl);
            
            // Create directory path: llms/reponame_split_by_first_dot_lowercase
            String dirName = repoName.split("\\.")[0].toLowerCase();
            File modelDir = new File(getFilesDir(), "llms/" + dirName);
            
            if (!modelDir.exists()) {
                android.util.Log.d("NewDownloadActivity", "Model directory doesn't exist for deletion: " + modelDir.getAbsolutePath());
                return false;
            }
            
            File downloadedFile = new File(modelDir, fileName);
            File modelInfoFile = new File(modelDir, "model_info.json");
            
            boolean success = true;
            if (downloadedFile.exists()) {
                success &= downloadedFile.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted model file: " + downloadedFile.getAbsolutePath());
            }
            if (modelInfoFile.exists()) {
                success &= modelInfoFile.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted model info file: " + modelInfoFile.getAbsolutePath());
            }
            
            // Try to delete the directory if it's empty
            if (modelDir.exists() && modelDir.listFiles() != null && modelDir.listFiles().length == 0) {
                boolean dirDeleted = modelDir.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted empty directory: " + modelDir.getAbsolutePath() + ", success: " + dirDeleted);
            }
            
            return success;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error deleting file", e);
            return false;
        }
    }

    private void updateFileProgress(int progress) {
        if (currentDownloadingUrl == null) {
            android.util.Log.d("NewDownloadActivity", "No current downloading URL, skipping progress update");
            return;
        }
        
        android.util.Log.d("NewDownloadActivity", "Updating progress to " + progress + "% for URL: " + currentDownloadingUrl);
        
        runOnUiThread(() -> {
            // Find and update all visible file items
            for (int i = 0; i < modelsRecyclerView.getChildCount(); i++) {
                View modelView = modelsRecyclerView.getChildAt(i);
                RecyclerView filesRecycler = modelView.findViewById(R.id.avilableFIles);
                
                if (filesRecycler != null) {
                    updateProgressInFilesRecycler(filesRecycler, progress);
                }
            }
        });
    }
    
    private void updateProgressInFilesRecycler(RecyclerView filesRecycler, int progress) {
        for (int j = 0; j < filesRecycler.getChildCount(); j++) {
            View fileView = filesRecycler.getChildAt(j);
            
            // Check if this view is for the downloading file
            String viewTag = (String) fileView.getTag();
            if (viewTag != null && viewTag.equals(currentDownloadingUrl)) {
                View progressLayout = fileView.findViewById(R.id.progressLayout);
                CircularProgressIndicator progressIndicator = fileView.findViewById(R.id.fileDownloadProgress);
                TextView percentageText = fileView.findViewById(R.id.fileProgressPercentage);
                
                if (progressLayout != null && progressIndicator != null && percentageText != null) {
                    progressLayout.setVisibility(View.VISIBLE);
                    progressIndicator.setProgress(progress);
                    percentageText.setText(progress + "%");
                    
                    // Hide download icon
                    ImageView downloadIcon = fileView.findViewById(R.id.fileDownload);
                    if (downloadIcon != null) {
                        downloadIcon.setVisibility(View.GONE);
                    }
                }
                break;
            }
        }
    }
    
    private void updateAdapterForDownloadStart() {
        modelsAdapter.notifyDataSetChanged();
    }
    
    private void updateAdapterForDownloadEnd() {
        modelsAdapter.notifyDataSetChanged();
    }

    private void setupDownloadMonitoring() {
        downloadProgressReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (action == null) return;

                switch (action) {
                    case DownloadService.ACTION_PROGRESS:
                        int progress = intent.getIntExtra(DownloadService.EXTRA_PROGRESS, 0);
                        android.util.Log.d("NewDownloadActivity", "Progress received: " + progress + "% for URL: " + currentDownloadingUrl);
                        updateFileProgress(progress);
                        break;
                    case "DOWNLOAD_STARTED":
                        String downloadUrl = intent.getStringExtra("download_url");
                        android.util.Log.d("NewDownloadActivity", "Download started for URL: " + downloadUrl);
                        if (downloadUrl != null) {
                            currentDownloadingUrl = downloadUrl;
                            runOnUiThread(() -> {
                                modelsAdapter.notifyDataSetChanged();
                                Toast.makeText(NewDownloadActivity.this, "Download started", Toast.LENGTH_SHORT).show();
                            });
                        }
                        isDownloadServiceRunning = true;
                        break;
                    case "DOWNLOAD_COMPLETED":
                        runOnUiThread(() -> {
                            Toast.makeText(NewDownloadActivity.this, "Download completed", Toast.LENGTH_SHORT).show();
                        });
                        // Fall through
                    case "DOWNLOAD_CANCELLED":
                        currentDownloadingUrl = null;
                        isDownloadServiceRunning = false;
                        clearDownloadState();
                        runOnUiThread(() -> {
                            modelsAdapter.notifyDataSetChanged();
                        });
                        break;
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(DownloadService.ACTION_PROGRESS);
        filter.addAction("DOWNLOAD_STARTED");
        filter.addAction("DOWNLOAD_COMPLETED");
        filter.addAction("DOWNLOAD_CANCELLED");
        LocalBroadcastManager.getInstance(this).registerReceiver(downloadProgressReceiver, filter);
    }

    private void checkForActiveDownload() {
        // Check if DownloadService is running
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null) {
            for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
                if (DownloadService.class.getName().equals(service.service.getClassName())) {
                    isDownloadServiceRunning = true;
                    showActiveDownloadAlert();
                    break;
                }
            }
        }
    }

    private void showActiveDownloadAlert() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Active Download Detected")
                .setMessage("There is an active model download in progress. You can see its progress on the downloading file.")
                .setPositiveButton("OK", null)
                .setIcon(android.R.drawable.stat_sys_download)
                .show();
    }

    private void saveDownloadState(String downloadUrl) {
        downloadPrefs.edit()
                .putString("current_download_url", downloadUrl)
                .putBoolean("is_downloading", true)
                .apply();
        android.util.Log.d("NewDownloadActivity", "Saved download state: " + downloadUrl);
    }
    
    private void clearDownloadState() {
        downloadPrefs.edit()
                .remove("current_download_url")
                .putBoolean("is_downloading", false)
                .apply();
        android.util.Log.d("NewDownloadActivity", "Cleared download state");
    }
    
    private void restoreDownloadState() {
        if (downloadPrefs.getBoolean("is_downloading", false)) {
            String savedUrl = downloadPrefs.getString("current_download_url", null);
            if (savedUrl != null) {
                // Validate if DownloadService is actually running
                if (isDownloadServiceActuallyRunning()) {
                    currentDownloadingUrl = savedUrl;
                    android.util.Log.d("NewDownloadActivity", "Restored download state: " + savedUrl);
                    modelsAdapter.notifyDataSetChanged();
                } else {
                    // Download service is not running, clear stale state
                    android.util.Log.d("NewDownloadActivity", "Download service not running, clearing stale download state");
                    clearDownloadState();
                    currentDownloadingUrl = null;
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Validate and clean up download state on resume
        validateDownloadState();
        restoreDownloadState();
        if (isDownloadServiceRunning && currentDownloadingUrl != null) {
            modelsAdapter.notifyDataSetChanged();
        }
    }

    /**
     * Validates download state and cleans up if service is not running
     */
    private void validateDownloadState() {
        if (downloadPrefs.getBoolean("is_downloading", false)) {
            if (!isDownloadServiceActuallyRunning()) {
                android.util.Log.d("NewDownloadActivity", "Detected stale download state, cleaning up");
                clearDownloadState();
                currentDownloadingUrl = null;
                
                // Show toast to inform user
                runOnUiThread(() -> {
                    Toast.makeText(this, "Previous download was interrupted. You can start a new download.", Toast.LENGTH_LONG).show();
                });
            }
        }
    }
    
    /**
     * Checks if DownloadService is actually running using ActivityManager
     */
    private boolean isDownloadServiceActuallyRunning() {
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager != null) {
                for (ActivityManager.RunningServiceInfo service : activityManager.getRunningServices(Integer.MAX_VALUE)) {
                    if (DownloadService.class.getName().equals(service.service.getClassName())) {
                        android.util.Log.d("NewDownloadActivity", "DownloadService is running");
                        return true;
                    }
                }
            }
            android.util.Log.d("NewDownloadActivity", "DownloadService is not running");
            return false;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error checking service status: " + e.getMessage());
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadProgressReceiver != null) {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(downloadProgressReceiver);
        }
    }

    private org.json.JSONObject generateModelTag(String fileName) {
        org.json.JSONObject obj = new org.json.JSONObject();
        try {
            if (fileName.contains("f32")) obj.put("tag", "high_quality");
            else if (fileName.contains("q8")) obj.put("tag", "balanced");
            else if (fileName.contains("q4") || fileName.contains("int4")) obj.put("tag", "fast");
            else obj.put("tag", "unknown");

            if (fileName.contains("ekv4096")) obj.put("context", 4096);
            else if (fileName.contains("ekv2048")) obj.put("context", 2048);
            else if (fileName.contains("ekv1280")) obj.put("context", 1280);
            else obj.put("context", 0);

            if (fileName.contains("multi-prefill"))
                obj.put("description", "Optimized for multi-turn chat");
            else
                obj.put("description", "Standard sequential model");

        } catch (org.json.JSONException e) {
            e.printStackTrace();
        }
        return obj;
    }

}
