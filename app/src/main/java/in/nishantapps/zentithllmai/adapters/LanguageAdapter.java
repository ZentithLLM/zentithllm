package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.squareup.picasso.Picasso;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.Language;

public class LanguageAdapter extends RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder> {
    
    private Context context;
    private List<Language> languageList;
    private OnLanguageClickListener onLanguageClickListener;

    public interface OnLanguageClickListener {
        void onLanguageClick(Language language, int position);
    }

    public LanguageAdapter(Context context, List<Language> languageList) {
        this.context = context;
        this.languageList = languageList;
    }

    public void setOnLanguageClickListener(OnLanguageClickListener listener) {
        this.onLanguageClickListener = listener;
    }

    @NonNull
    @Override
    public LanguageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.language_items, parent, false);
        return new LanguageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LanguageViewHolder holder, int position) {
        Language language = languageList.get(position);
        holder.bind(language, position);
    }

    @Override
    public int getItemCount() {
        return languageList.size();
    }

    public class LanguageViewHolder extends RecyclerView.ViewHolder {
        
        private MaterialCardView cardView;
        private ImageView flagIcon;
        private TextView languageText;
        private ConstraintLayout loadingLayout;
        private LinearProgressIndicator progressIndicator;
        private ImageView downloadIcon;

        public LanguageViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            flagIcon = itemView.findViewById(R.id.imageView6);
            languageText = itemView.findViewById(R.id.language_text);
            progressIndicator = itemView.findViewById(R.id.languageDownloadProgression);
            downloadIcon = itemView.findViewById(R.id.downloaLng);
        }

        public void bind(Language language, int position) {
            // Set language name
            languageText.setText(language.getLanguageName());
            
            // Set flag icon - check if URL is available, otherwise use drawable resource
            if (language.getFlagUrl() != null && !language.getFlagUrl().isEmpty()) {
                Picasso.get()
                        .load(language.getFlagUrl())
                        .placeholder(R.drawable.india_icon)
                        .error(R.drawable.india_icon)
                        .into(flagIcon);
            } else {
                flagIcon.setImageResource(language.getFlagIcon());
            }
            
            // Handle download status
            if (language.isDownloaded()) {
                // Language is downloaded - hide loading and download icons
                progressIndicator.setVisibility(View.GONE);
                downloadIcon.setVisibility(View.GONE);
            } else if (language.isDownloading()) {
                // Language is currently downloading - show progress indicator
                progressIndicator.setVisibility(View.VISIBLE);
                progressIndicator.setProgress(language.getDownloadProgress());
                downloadIcon.setVisibility(View.GONE);
            } else {
                // Language is not downloaded - show download icon
                progressIndicator.setVisibility(View.GONE);
                downloadIcon.setVisibility(View.VISIBLE);
            }

            // Set click listener
            itemView.setOnClickListener(v -> {
                if (onLanguageClickListener != null) {
                    onLanguageClickListener.onLanguageClick(language, position);
                }
            });
        }
    }

    // Method to update the download status of a language
    public void updateLanguageStatus(int position, boolean isDownloaded, boolean isDownloading) {
        if (position >= 0 && position < languageList.size()) {
            Language language = languageList.get(position);
            language.setDownloaded(isDownloaded);
            language.setDownloading(isDownloading);
            notifyItemChanged(position);
        }
    }

    // Method to update download progress
    public void updateDownloadProgress(int position, int progress) {
        if (position >= 0 && position < languageList.size()) {
            Language language = languageList.get(position);
            language.setDownloadProgress(progress);
            notifyItemChanged(position);
        }
    }

    // Method to update the entire list
    public void updateLanguageList(List<Language> newLanguageList) {
        this.languageList = newLanguageList;
        notifyDataSetChanged();
    }
}