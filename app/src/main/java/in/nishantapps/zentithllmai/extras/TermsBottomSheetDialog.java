package in.nishantapps.zentithllmai.extras;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.TermsPagerAdapter;

public class TermsBottomSheetDialog extends BottomSheetDialogFragment {

    private MaterialButton acceptButton;

    // Callback interface for terms acceptance
    public interface OnTermsAcceptedListener {
        void onTermsAccepted();
    }

    private OnTermsAcceptedListener listener;

    public void setOnTermsAcceptedListener(OnTermsAcceptedListener listener) {
        this.listener = listener;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_terms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Set up bottom sheet behavior
        View parent = (View) view.getParent();
        BottomSheetBehavior<View> bottomSheetBehavior = BottomSheetBehavior.from(parent);

        // Make it expandable and draggable
        bottomSheetBehavior.setHideable(false);
        bottomSheetBehavior.setPeekHeight(600); // Set initial height
        bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED); // Start expanded
        bottomSheetBehavior.setDraggable(true);

        // Add callback to handle state changes
        bottomSheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                // Handle state changes if needed
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                // Handle slide events if needed
            }
        });

        // Set up ViewPager and TabLayout
        ViewPager2 viewPager = view.findViewById(R.id.viewPager);
        TabLayout tabLayout = view.findViewById(R.id.tabLayout);

        TermsPagerAdapter pagerAdapter = new TermsPagerAdapter(requireContext());
        viewPager.setAdapter(pagerAdapter);

        // Connect TabLayout with ViewPager
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(position == 0 ? "Terms" : "Privacy")
        ).attach();

        CheckBox acceptCheckbox = view.findViewById(R.id.acceptCheckbox);
        acceptButton = view.findViewById(R.id.acceptButton);

        // Set up checkbox listener
        acceptCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> acceptButton.setEnabled(isChecked));

        // Set up accept button listener
        acceptButton.setOnClickListener(v -> {
            // Save that user has accepted terms
            requireContext().getSharedPreferences("app_prefs", 0)
                    .edit()
                    .putBoolean("terms_accepted", true)
                    .apply();

            dismiss();

            // Notify listener that terms were accepted
            if (listener != null) {
                listener.onTermsAccepted();
            }

            // Show recommended model download prompt
            // Proceed to ChatActivity (will be done after download or skip)
        });
    }

    public static TermsBottomSheetDialog newInstance() {
        return new TermsBottomSheetDialog();
    }
}
