package in.nishantapps.zentithllmai.extras;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import in.nishantapps.zentithllmai.R;

public class TTSBottomSheet extends BottomSheetDialogFragment {
    private String ttsText;
    private int progress = 0;
    private OnSpeedChangeListener speedChangeListener;
    private OnDismissListener dismissListener;

    public interface OnSpeedChangeListener {
        void onSpeedChange(float speed);
    }
    public interface OnDismissListener {
        void onDismiss();
    }

    public static TTSBottomSheet newInstance(String text) {
        TTSBottomSheet fragment = new TTSBottomSheet();
        Bundle args = new Bundle();
        args.putString("tts_text", text);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnSpeedChangeListener(OnSpeedChangeListener listener) {
        this.speedChangeListener = listener;
    }
    public void setOnDismissListener(OnDismissListener listener) {
        this.dismissListener = listener;
    }
    public void setProgress(int seconds) {
        this.progress = seconds;
        if (progressBar != null) progressBar.setProgress(seconds);
        if (linearProgressIndicator != null) linearProgressIndicator.setProgressCompat(seconds, true);
    }

    public void setMaxProgress(int maxSeconds) {
        if (progressBar != null) progressBar.setMax(maxSeconds);
        if (linearProgressIndicator != null) linearProgressIndicator.setMax(maxSeconds);
    }

    private ProgressBar progressBar;
    private TextView ttsTextView;
    private LinearProgressIndicator linearProgressIndicator;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_tts, container, false);
        ttsTextView = view.findViewById(R.id.ttsTextView);
        progressBar = view.findViewById(R.id.ttsProgressBar);
        Button slowBtn = view.findViewById(R.id.ttsSlowButton);
        Button fastBtn = view.findViewById(R.id.ttsFastButton);
        linearProgressIndicator = view.findViewById(R.id.ttsProgressBar2);

        if (getArguments() != null) {
            ttsText = getArguments().getString("tts_text", "");
        }
        ttsTextView.setText(ttsText);
        setMaxProgress(30);
        setProgress(progress);

        slowBtn.setOnClickListener(v -> {
            if (speedChangeListener != null) speedChangeListener.onSpeedChange(0.7f);
        });
        fastBtn.setOnClickListener(v -> {
            if (speedChangeListener != null) speedChangeListener.onSpeedChange(1.3f);
        });
        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (dismissListener != null) dismissListener.onDismiss();
    }
}