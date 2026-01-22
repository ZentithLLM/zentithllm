package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.OnboardingItem;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder> {

    private final List<OnboardingItem> onboardingItems;
    private final OnboardingListener listener;

    public interface OnboardingListener {
        void onNext(int position);
        void onSkip();
        void onFinish();
    }

    public OnboardingAdapter(List<OnboardingItem> onboardingItems, OnboardingListener listener) {
        this.onboardingItems = onboardingItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OnboardingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.onboarding_item, parent, false);
        return new OnboardingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OnboardingViewHolder holder, int position) {
        OnboardingItem item = onboardingItems.get(position);
        holder.bind(item, position);
    }

    @Override
    public int getItemCount() {
        return onboardingItems.size();
    }

    public class OnboardingViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imageView;
        private final TextView titleText;
        private final TextView descriptionText;
        private final MaterialButton btnNext;
        private final MaterialButton btnSkip;
        private final LinearLayout indicatorLayout;

        public OnboardingViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.onboardingImage);
            titleText = itemView.findViewById(R.id.titleText);
            descriptionText = itemView.findViewById(R.id.descriptionText);
            btnNext = itemView.findViewById(R.id.btnNext);
            btnSkip = itemView.findViewById(R.id.btnSkip);
            indicatorLayout = itemView.findViewById(R.id.indicatorLayout);
        }

        public void bind(OnboardingItem item, int position) {
            imageView.setImageResource(item.getImageResource());
            titleText.setText(item.getTitle());
            descriptionText.setText(item.getDescription());

            // Update button text for last item
            boolean isLastItem = position == onboardingItems.size() - 1;
            btnNext.setText(isLastItem ? R.string.onboarding_get_started : R.string.onboarding_next);

            // Show/hide skip button
            btnSkip.setVisibility(isLastItem ? View.GONE : View.VISIBLE);

            // Set up click listeners
            btnNext.setOnClickListener(v -> {
                if (isLastItem) {
                    listener.onFinish();
                } else {
                    listener.onNext(position);
                }
            });

            btnSkip.setOnClickListener(v -> listener.onSkip());

            // Create indicators
            updateIndicators(position);
        }

        private void updateIndicators(int currentPosition) {
            indicatorLayout.removeAllViews();

            for (int i = 0; i < onboardingItems.size(); i++) {
                View indicator = new View(itemView.getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        i == currentPosition ? 32 : 24,
                        i == currentPosition ? 32 : 24
                );
                params.setMargins(8, 0, 8, 0);
                indicator.setLayoutParams(params);

                // Set background drawable
                if (i == currentPosition) {
                    indicator.setBackgroundResource(R.drawable.indicator_active);
                } else {
                    indicator.setBackgroundResource(R.drawable.indicator_inactive);
                }

                indicatorLayout.addView(indicator);
            }
        }
    }
}
