package in.nishantapps.zentithllmai.extras;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.LanguageAdapter;
import in.nishantapps.zentithllmai.models.Language;
import in.nishantapps.zentithllmai.utils.LanguageUtils;

public class LanguageSelectorBottomSheet extends BottomSheetDialogFragment {

    private static final String PREFS_NAME = "LanguagePrefs";
    private static final String SELECTED_LANGUAGE_KEY = "selected_language";

    private RecyclerView languagesRecyclerView;
    private ImageView flagImageView;
    private TextInputEditText searchEditText;
    private LanguageAdapter languageAdapter;
    private List<Language> languageList;
    private List<Language> allLanguages;
    private SharedPreferences sharedPreferences;
    private OnLanguageSelectedListener onLanguageSelectedListener;

    public interface OnLanguageSelectedListener {
        void onLanguageSelected(Language language);
    }

    public static LanguageSelectorBottomSheet newInstance() {
        return new LanguageSelectorBottomSheet();
    }

    public void setOnLanguageSelectedListener(OnLanguageSelectedListener listener) {
        this.onLanguageSelectedListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NORMAL, R.style.CustomBottomSheetDialogTheme);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.language_selector_bottom_sheet, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Setup full screen expandable behavior
        BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
        if (dialog != null) {
            BottomSheetBehavior<FrameLayout> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
            behavior.setSkipCollapsed(false);
            behavior.setFitToContents(false);
            behavior.setExpandedOffset(100); // Leave some space at top for status bar
            behavior.setHalfExpandedRatio(0.6f);
            behavior.setPeekHeight(400); // Minimum height when collapsed
            behavior.setHideable(true);
            
            // Make it start in half-expanded state
            view.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    view.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    behavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
                }
            });
        }

        initViews(view);
        setupRecyclerView();
        setupSearch();
        loadFlagImage();
        loadSampleLanguages();
        
        // Initialize SharedPreferences
        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, requireContext().MODE_PRIVATE);
    }

    private void initViews(View view) {
        languagesRecyclerView = view.findViewById(R.id.languagesRecyclerView);
        flagImageView = view.findViewById(R.id.flagImageView);
        searchEditText = view.findViewById(R.id.searchLang);
    }

    private void loadFlagImage() {
        // You can set a default flag image here if needed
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
        languageAdapter = new LanguageAdapter(requireContext(), languageList);
        
        languagesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        languagesRecyclerView.setAdapter(languageAdapter);

        // Set click listener for language selection
        languageAdapter.setOnLanguageClickListener((language, position) -> {
            handleLanguageSelection(language, position);
        });
    }

    private void loadSampleLanguages() {
        allLanguages.clear();
        
        // Get currently selected language
        String currentLanguageCode = LanguageUtils.getSelectedLanguage(requireContext());
        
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
            
            Language language = new Language(
                googleTranslateLanguages[i],
                googleTranslateLocales[i],
                "https://flagcdn.com/w1280/" + googleTranslateLocales[i].split("_")[1].toLowerCase() + ".png",
                isDownloaded,
                false  // isDownloading
            );
            
            allLanguages.add(language);
        }

        // Initialize the displayed list with all languages
        languageList.addAll(allLanguages);

        // Update the adapter
        languageAdapter.notifyDataSetChanged();
    }

    private boolean isTranslationFileExists(String locale) {
        File translationFile = new File(requireContext().getFilesDir(), "translations/" + locale + "/translation.json");
        return translationFile.exists();
    }

    private void handleLanguageSelection(Language language, int position) {
        if (language.isDownloaded()) {
            // Save selected language using utility class
            LanguageUtils.setSelectedLanguage(requireContext(), language.getLanguageCode());
            Toast.makeText(requireContext(), "Selected: " + language.getLanguageName() + " (" + language.getLanguageCode() + ")", Toast.LENGTH_SHORT).show();
            
            // Notify the activity about language selection
            if (onLanguageSelectedListener != null) {
                onLanguageSelectedListener.onLanguageSelected(language);
            }
            
            // Dismiss the bottom sheet
            dismiss();

        } else if (language.isDownloading()) {
            Toast.makeText(requireContext(), language.getLanguageName() + " is currently downloading...", Toast.LENGTH_SHORT).show();
        } else {
            // Language is not downloaded, start download
            startLanguageDownload(language, position);
        }
    }

    private void startLanguageDownload(Language language, int position) {
        Toast.makeText(requireContext(), "Starting download for " + language.getLanguageName(), Toast.LENGTH_SHORT).show();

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
        File translationsDir = new File(requireContext().getFilesDir(), "translations/" + locale);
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
                        requireActivity().runOnUiThread(() -> {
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

                requireActivity().runOnUiThread(() -> {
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
                    Toast.makeText(requireContext(), language.getLanguageName() + " downloaded successfully!", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                // Delete partial file if exists
                if (translationFile.exists()) {
                    translationFile.delete();
                }
                requireActivity().runOnUiThread(() -> {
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
                    Toast.makeText(requireContext(), "Download failed for " + language.getLanguageName() + ": " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}