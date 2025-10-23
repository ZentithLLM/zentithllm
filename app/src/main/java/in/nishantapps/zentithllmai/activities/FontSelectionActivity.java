package in.nishantapps.zentithllmai.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.FontAdapter;
import in.nishantapps.zentithllmai.models.FontVariant;
import in.nishantapps.zentithllmai.models.GoogleFont;
import in.nishantapps.zentithllmai.utils.BillingManager;

public class FontSelectionActivity extends AppCompatActivity {

    private static final String TAG = "FontSelectionActivity";
    private static final String GOOGLE_FONTS_API_URL = "https://www.googleapis.com/webfonts/v1/webfonts?key=AIzaSyDELcqGfKH8WAXNN7KbLO1A1uGOhaMVk7M";
    
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyStateText;
    private EditText searchEditText;
    private ImageView clearSearchButton;
    private Button unlockFontsButton;
    private FontAdapter fontAdapter;
    private List<GoogleFont> fontList;
    private List<GoogleFont> filteredFontList;
    private ExecutorService executorService;
    private Handler mainHandler;
    private BillingManager billingManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_font_selection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupBilling();
        setupRecyclerView();
        setupSearchBar();
        setupUnlockButton();
        fetchGoogleFonts();
    }

    private void initViews() {
        recyclerView = findViewById(R.id.fonts_all);
        progressBar = findViewById(R.id.progress_bar);
        emptyStateText = findViewById(R.id.empty_state_text);
        searchEditText = findViewById(R.id.search_edit_text);
        clearSearchButton = findViewById(R.id.clear_search_button);
        unlockFontsButton = findViewById(R.id.unlock_fonts_button);
        
        fontList = new ArrayList<>();
        filteredFontList = new ArrayList<>();
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    private void setupBilling() {
        billingManager = new BillingManager(this);
        
        // Check if premium is already unlocked
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            updatePremiumStatus();
        }, 1000);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        fontAdapter = new FontAdapter(this, filteredFontList, new FontAdapter.OnFontVariantClickListener() {
            @Override
            public void onFontVariantClick(GoogleFont font, FontVariant variant) {
                onFontSelected(font, variant);
            }

            @Override
            public void onPremiumFontClicked() {
                showPurchaseDialog();
            }
        });
        recyclerView.setAdapter(fontAdapter);
    }

    private void setupSearchBar() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterFonts(s.toString());
                clearSearchButton.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        clearSearchButton.setOnClickListener(v -> {
            searchEditText.setText("");
            clearSearchButton.setVisibility(View.GONE);
        });
    }

    private void setupUnlockButton() {
        updateUnlockButtonState();
        
        unlockFontsButton.setOnClickListener(v -> {
            showPurchaseDialog();
        });
    }

    private void updateUnlockButtonState() {
        if (billingManager.isPremiumUnlocked()) {
            unlockFontsButton.setVisibility(View.GONE);
        } else {
            unlockFontsButton.setVisibility(View.VISIBLE);
            unlockFontsButton.setText("🔓 Unlock All Fonts - " + billingManager.getPrice());
        }
    }

    private void showPurchaseDialog() {
        if (billingManager.isPremiumUnlocked()) {
            Toast.makeText(this, "Premium fonts already unlocked!", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Unlock Premium Fonts")
                .setMessage("Get access to 1000+ premium Google Fonts!\n\n" +
                        "• All font families\n" +
                        "• All variants (Regular, Bold, Italic, etc.)\n" +
                        "• Lifetime access\n" +
                        "• One-time payment\n\n" +
                        "Price: " + billingManager.getPrice())
                .setPositiveButton("Unlock Now", (dialog, which) -> {
                    launchPurchase();
                })
                .setNegativeButton("Maybe Later", null)
                .setIcon(android.R.drawable.ic_lock_idle_lock)
                .show();
    }

    private void showPurchaseDialog(GoogleFont font) {
        new AlertDialog.Builder(this)
                .setTitle("Purchase Font")
                .setMessage("Do you want to purchase the font: " + font.getFamily() + "?")
                .setPositiveButton("Purchase", (dialog, which) -> {
                    launchIndividualFontPurchase(font);
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_lock_idle_lock)
                .show();
    }

    private void launchPurchase() {
        showLoading(true);
        
        billingManager.launchPurchaseFlow(this, new BillingManager.PurchaseListener() {
            @Override
            public void onPurchaseSuccess() {
                showLoading(false);
                updatePremiumStatus();
                Toast.makeText(FontSelectionActivity.this, 
                        "✅ Premium fonts unlocked!", 
                        Toast.LENGTH_LONG).show();
                
                // Show success dialog
                new AlertDialog.Builder(FontSelectionActivity.this)
                        .setTitle("Success! 🎉")
                        .setMessage("You now have access to all premium fonts!")
                        .setPositiveButton("Awesome!", null)
                        .show();
            }

            @Override
            public void onPurchaseFailed(String error) {
                showLoading(false);
                Toast.makeText(FontSelectionActivity.this, 
                        "Purchase failed: " + error, 
                        Toast.LENGTH_LONG).show();
            }

            @Override
            public void onPurchaseCancelled() {
                showLoading(false);
                Toast.makeText(FontSelectionActivity.this, 
                        "Purchase cancelled", 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void launchIndividualFontPurchase(GoogleFont font) {
        showLoading(true);
        billingManager.launchPurchaseFlow(this, new BillingManager.PurchaseListener() {
            @Override
            public void onPurchaseSuccess() {
                showLoading(false);
                Toast.makeText(FontSelectionActivity.this, 
                        "✅ Font \"" + font.getFamily() + "\" purchased!", 
                        Toast.LENGTH_LONG).show();
            }

            @Override
            public void onPurchaseFailed(String error) {
                showLoading(false);
                Toast.makeText(FontSelectionActivity.this, 
                        "Purchase failed: " + error, 
                        Toast.LENGTH_LONG).show();
            }

            @Override
            public void onPurchaseCancelled() {
                showLoading(false);
                Toast.makeText(FontSelectionActivity.this, 
                        "Purchase cancelled", 
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updatePremiumStatus() {
        boolean isPremium = billingManager.isPremiumUnlocked();
        fontAdapter.setPremiumUnlocked(isPremium);
        updateUnlockButtonState();
        
        Log.d(TAG, "Premium status updated: " + isPremium);
    }

    private void filterFonts(String query) {
        filteredFontList.clear();
        
        if (query.isEmpty()) {
            filteredFontList.addAll(fontList);
        } else {
            String lowerCaseQuery = query.toLowerCase().trim();
            for (GoogleFont font : fontList) {
                if (font.getFamily() != null && 
                    font.getFamily().toLowerCase().contains(lowerCaseQuery)) {
                    filteredFontList.add(font);
                }
            }
        }
        
        fontAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (filteredFontList.isEmpty() && !fontList.isEmpty()) {
            emptyStateText.setVisibility(View.VISIBLE);
            emptyStateText.setText("No fonts found for \"" + searchEditText.getText().toString() + "\"");
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyStateText.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void fetchGoogleFonts() {
        showLoading(true);
        
        executorService.execute(() -> {
            try {
                @SuppressWarnings("deprecation")
                URL url = new URL(GOOGLE_FONTS_API_URL);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    List<GoogleFont> fonts = parseFontsFromJson(response.toString());
                    
                    mainHandler.post(() -> {
                        fontList.clear();
                        fontList.addAll(fonts);
                        filteredFontList.clear();
                        filteredFontList.addAll(fonts);
                        fontAdapter.notifyDataSetChanged();
                        showLoading(false);
                        updateEmptyState();
                        Toast.makeText(FontSelectionActivity.this, 
                                "Loaded " + fonts.size() + " fonts", 
                                Toast.LENGTH_SHORT).show();
                    });
                } else {
                    mainHandler.post(() -> {
                        showLoading(false);
                        Toast.makeText(FontSelectionActivity.this, 
                                "Failed to fetch fonts. Response code: " + responseCode, 
                                Toast.LENGTH_LONG).show();
                    });
                }
                
                connection.disconnect();
            } catch (Exception e) {
                Log.e(TAG, "Error fetching fonts", e);
                mainHandler.post(() -> {
                    showLoading(false);
                    Toast.makeText(FontSelectionActivity.this, 
                            "Error: " + e.getMessage(), 
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private List<GoogleFont> parseFontsFromJson(String jsonString) {
        List<GoogleFont> fonts = new ArrayList<>();
        
        try {
            JSONObject rootObject = new JSONObject(jsonString);
            JSONArray itemsArray = rootObject.getJSONArray("items");
            
            for (int i = 0; i < itemsArray.length(); i++) {
                JSONObject fontObject = itemsArray.getJSONObject(i);
                GoogleFont font = new GoogleFont();
                
                // Parse basic fields
                font.setFamily(fontObject.optString("family"));
                font.setCategory(fontObject.optString("category"));
                font.setVersion(fontObject.optString("version"));
                font.setLastModified(fontObject.optString("lastModified"));
                font.setKind(fontObject.optString("kind"));
                font.setMenu(fontObject.optString("menu"));
                
                // Parse variants array
                JSONArray variantsArray = fontObject.optJSONArray("variants");
                if (variantsArray != null) {
                    List<String> variants = new ArrayList<>();
                    for (int j = 0; j < variantsArray.length(); j++) {
                        variants.add(variantsArray.getString(j));
                    }
                    font.setVariants(variants);
                }
                
                // Parse subsets array
                JSONArray subsetsArray = fontObject.optJSONArray("subsets");
                if (subsetsArray != null) {
                    List<String> subsets = new ArrayList<>();
                    for (int j = 0; j < subsetsArray.length(); j++) {
                        subsets.add(subsetsArray.getString(j));
                    }
                    font.setSubsets(subsets);
                }
                
                // Parse files object
                JSONObject filesObject = fontObject.optJSONObject("files");
                if (filesObject != null) {
                    Map<String, String> files = new HashMap<>();
                    Iterator<String> keys = filesObject.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        files.put(key, filesObject.getString(key));
                    }
                    font.setFiles(files);
                }
                
                fonts.add(font);
            }
            
            Log.d(TAG, "Parsed " + fonts.size() + " fonts from JSON");
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON", e);
        }
        
        return fonts;
    }

    private void onFontSelected(GoogleFont font, FontVariant variant) {
        Toast.makeText(this, 
                "Selected: " + font.getFamily() + " - " + variant.getDisplayName(), 
                Toast.LENGTH_SHORT).show();
        
        Log.d(TAG, "Font URL: " + variant.getFontUrl());
        
        // TODO: Implement font download and application logic
    }

    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        recyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
        if (billingManager != null) {
            billingManager.destroy();
        }
    }
}