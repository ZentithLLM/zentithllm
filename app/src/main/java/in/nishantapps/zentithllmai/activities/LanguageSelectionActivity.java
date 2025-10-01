package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.squareup.picasso.Picasso;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.MainActivity;
import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.LanguageAdapter;
import in.nishantapps.zentithllmai.models.Language;
import in.nishantapps.zentithllmai.utils.LanguageUtils;

public class LanguageSelectionActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "LanguagePrefs";
    private static final String SELECTED_LANGUAGE_KEY = "selected_language";

    private RecyclerView languagesRecyclerView;
    private ImageView flagImageView;
    private TextInputEditText searchEditText;
    private LanguageAdapter languageAdapter;
    private List<Language> languageList;
    private List<Language> allLanguages;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_language_selection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupRecyclerView();
        setupSearch();
        loadFlagImage();
        loadSampleLanguages();
        
        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    private void initViews() {
        languagesRecyclerView = findViewById(R.id.languagesRecyclerView);
        flagImageView = findViewById(R.id.flagImageView);
        searchEditText = findViewById(R.id.searchLang);
    }

    private void loadFlagImage() {
    }

    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterLanguages(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterLanguages(String searchQuery) {
        languageList.clear();
        
        if (searchQuery.isEmpty()) {
            languageList.addAll(allLanguages);
        } else {
            String query = searchQuery.toLowerCase().trim();
            for (Language language : allLanguages) {
                // Search in language name and language code
                if (language.getLanguageName().toLowerCase().contains(query) ||
                    language.getLanguageCode().toLowerCase().contains(query)) {
                    languageList.add(language);
                }
            }
        }
        
        // Update the adapter
        languageAdapter.notifyDataSetChanged();
    }

    private void setupRecyclerView() {
        languageList = new ArrayList<>();
        allLanguages = new ArrayList<>();
        languageAdapter = new LanguageAdapter(this, languageList);
        
        languagesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        languagesRecyclerView.setAdapter(languageAdapter);

        // Set click listener for language selection
        languageAdapter.setOnLanguageClickListener((language, position) -> {
            handleLanguageSelection(language, position);
        });
    }

    private void loadSampleLanguages() {
        allLanguages.clear();
        
        // Google Translate supported locales and languages
        String[] googleTranslateLocales = {
            "af_ZA", "sq_AL", "am_ET", "ar_SA", "hy_AM", "az_AZ", "eu_ES", "be_BY", "bn_BD",
            "bs_BA", "bg_BG", "ca_ES", "ceb_PH", "ny_MW", "zh_CN", "zh_TW", "co_FR", "hr_HR",
            "cs_CZ", "da_DK", "nl_NL", "en_US", "et_EE", "tl_PH", "fi_FI", "fr_FR",
            "fy_NL", "gl_ES", "ka_GE", "de_DE", "el_GR", "gu_IN", "ht_HT", "ha_NG", "haw_US",
            "he_IL", "hi_IN", "hmn_CN", "hu_HU", "is_IS", "id_ID", "ig_NG", "ga_IE", "it_IT",
            "ja_JP", "jw_ID", "kn_IN", "kk_KZ", "km_KH", "rw_RW", "ko_KR", "ku_TR", "ky_KG",
            "lo_LA", "la_VA", "lv_LV", "lt_LT", "lb_LU", "mk_MK", "mg_MG", "ms_MY", "ml_IN",
            "mt_MT", "mi_NZ", "mr_IN", "mn_MN", "my_MM", "ne_NP", "no_NO", "or_IN", "ps_AF",
            "fa_IR", "pl_PL", "pt_PT", "pt_BR", "pa_IN", "ro_RO", "ru_RU", "sm_WS", "gd_GB",
            "sr_RS", "st_LS", "sn_ZW", "sd_PK", "si_LK", "sk_SK", "sl_SI", "so_SO", "es_ES",
            "es_MX", "su_ID", "sw_KE", "sv_SE", "tg_TJ", "ta_IN", "tt_RU", "te_IN", "th_TH",
            "tr_TR", "tk_TM", "uk_UA", "ur_PK", "ug_CN", "uz_UZ", "vi_VN", "cy_GB", "xh_ZA",
            "yi_IL", "yo_NG", "zu_ZA"
        };

        String[] googleTranslateLanguages = {
            "Afrikaans", "Albanian", "Amharic", "Arabic", "Armenian", "Azerbaijani",
            "Basque", "Belarusian", "Bengali", "Bosnian", "Bulgarian", "Catalan", "Cebuano",
            "Chichewa", "Chinese (Simplified)", "Chinese (Traditional)", "Corsican",
            "Croatian", "Czech", "Danish", "Dutch", "English", "Estonian",
            "Filipino", "Finnish", "French", "Frisian", "Galician", "Georgian", "German",
            "Greek", "Gujarati", "Haitian Creole", "Hausa", "Hawaiian", "Hebrew", "Hindi",
            "Hmong", "Hungarian", "Icelandic", "Indonesian", "Igbo", "Irish", "Italian",
            "Japanese", "Javanese", "Kannada", "Kazakh", "Khmer", "Kinyarwanda", "Korean",
            "Kurdish", "Kyrgyz", "Lao", "Latin", "Latvian", "Lithuanian", "Luxembourgish",
            "Macedonian", "Malagasy", "Malay", "Malayalam", "Maltese", "Maori", "Marathi",
            "Mongolian", "Burmese", "Nepali", "Norwegian", "Odia", "Pashto", "Persian",
            "Polish", "Portuguese (Portugal)", "Portuguese (Brazil)", "Punjabi",
            "Romanian", "Russian", "Samoan", "Scots Gaelic", "Serbian", "Sesotho", "Shona",
            "Sindhi", "Sinhala", "Slovak", "Slovenian", "Somali", "Spanish (Spain)",
            "Spanish (Mexico)", "Sundanese", "Swahili", "Swedish", "Tajik", "Tamil", "Tatar",
            "Telugu", "Thai", "Turkish", "Turkmen", "Ukrainian", "Urdu", "Uyghur", "Uzbek",
            "Vietnamese", "Welsh", "Xhosa", "Yiddish", "Yoruba", "Zulu"
        };

        // Check if translation files already exist and set downloaded status accordingly
        for (int i = 0; i < googleTranslateLanguages.length; i++) {
            String locale = googleTranslateLocales[i].toLowerCase();
            boolean isDownloaded = isTranslationFileExists(locale);
            
            allLanguages.add(new Language(
                googleTranslateLanguages[i],
                googleTranslateLocales[i],
                "https://flagcdn.com/w1280/" + googleTranslateLocales[i].split("_")[1].toLowerCase() + ".png",
                isDownloaded,
                false  // isDownloading
            ));
        }

        // Initialize the displayed list with all languages
        languageList.addAll(allLanguages);

        // Update the adapter
        languageAdapter.notifyDataSetChanged();
    }

    private boolean isTranslationFileExists(String locale) {
        File translationFile = new File(getFilesDir(), "translations/" + locale + "/translation.json");
        return translationFile.exists();
    }

    private void handleLanguageSelection(Language language, int position) {
        if (language.isDownloaded()) {
            // Save selected language using utility class
            LanguageUtils.setSelectedLanguage(this, language.getLanguageCode());
            Toast.makeText(this, "Selected: " + language.getLanguageName() + " (" + language.getLanguageCode() + ")", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finishAfterTransition();

        } else if (language.isDownloading()) {
            Toast.makeText(this, language.getLanguageName() + " is currently downloading...", Toast.LENGTH_SHORT).show();
        } else {
            // Language is not downloaded, start download
            startLanguageDownload(language, position);
        }
    }

    private void startLanguageDownload(Language language, int position) {
        Toast.makeText(this, "Starting download for " + language.getLanguageName(), Toast.LENGTH_SHORT).show();

        // Update the language status to downloading
        language.setDownloading(true);
        language.setDownloaded(false);
        languageAdapter.notifyItemChanged(position);

        // Also update the same language in allLanguages list to keep sync
        for (Language lang : allLanguages) {
            if (lang.getLanguageCode().equals(language.getLanguageCode())) {
                lang.setDownloading(true);
                lang.setDownloaded(false);
                break;
            }
        }

        // Construct the download URL using the locale
        String locale = language.getLanguageCode().toLowerCase();
        String downloadUrl = "https://raw.githubusercontent.com/ZentithLLM/translations/refs/heads/main/" + locale + "/translation.json";

        // Create directory structure
        File translationsDir = new File(getFilesDir(), "translations/" + locale);
        if (!translationsDir.exists()) {
            translationsDir.mkdirs();
        }

        File translationFile = new File(translationsDir, "translation.json");

        // Download translation file with progress tracking
        new Thread(() -> {
            try {
                URL url = new URL(downloadUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();

                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new IOException("Server returned HTTP " + connection.getResponseCode()
                            + " " + connection.getResponseMessage());
                }

                int fileLength = connection.getContentLength();
                InputStream input = connection.getInputStream();
                FileOutputStream output = new FileOutputStream(translationFile);

                byte[] data = new byte[4096];
                long total = 0;
                int count;
                while ((count = input.read(data)) != -1) {
                    total += count;
                    if (fileLength > 0) {
                        int progress = (int) (total * 100 / fileLength);
                        runOnUiThread(() -> {
                            // Update progress in both lists
                            language.setDownloadProgress(progress);
                            for (Language lang : allLanguages) {
                                if (lang.getLanguageCode().equals(language.getLanguageCode())) {
                                    lang.setDownloadProgress(progress);
                                    break;
                                }
                            }
                            languageAdapter.notifyItemChanged(position);
                        });
                    }
                    output.write(data, 0, count);
                }

                output.flush();
                output.close();
                input.close();
                connection.disconnect();

                runOnUiThread(() -> {
                    // Update status in both lists
                    language.setDownloaded(true);
                    language.setDownloading(false);
                    for (Language lang : allLanguages) {
                        if (lang.getLanguageCode().equals(language.getLanguageCode())) {
                            lang.setDownloaded(true);
                            lang.setDownloading(false);
                            break;
                        }
                    }
                    languageAdapter.notifyItemChanged(position);
                    Toast.makeText(this, language.getLanguageName() + " downloaded successfully!", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                // Delete partial file if exists
                if (translationFile.exists()) {
                    translationFile.delete();
                }
                runOnUiThread(() -> {
                    // Reset status in both lists
                    language.setDownloaded(false);
                    language.setDownloading(false);
                    language.setDownloadProgress(0);
                    for (Language lang : allLanguages) {
                        if (lang.getLanguageCode().equals(language.getLanguageCode())) {
                            lang.setDownloaded(false);
                            lang.setDownloading(false);
                            lang.setDownloadProgress(0);
                            break;
                        }
                    }
                    languageAdapter.notifyItemChanged(position);
                    Toast.makeText(this, "Download failed for " + language.getLanguageName() + ": " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}