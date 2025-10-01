package in.nishantapps.zentithllmai.extras;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.activities.NewUIActivity;

public class ResponseOptionsBottomSheet extends BottomSheetDialogFragment {
    private String responseText;
    private OnRegenerateListener regenerateListener;
    private OnReadAloudListener readAloudListener;

    public interface OnRegenerateListener {
        void onRegenerate();
    }

    public interface OnReadAloudListener {
        void onReadAloud();
    }

    public static ResponseOptionsBottomSheet newInstance(String responseText) {
        ResponseOptionsBottomSheet fragment = new ResponseOptionsBottomSheet();
        Bundle args = new Bundle();
        args.putString("response_text", responseText);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnRegenerateListener(OnRegenerateListener listener) {
        this.regenerateListener = listener;
    }

    public void setOnReadAloudListener(OnReadAloudListener listener) {
        this.readAloudListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            responseText = getArguments().getString("response_text", "");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_options, container, false);

        TextView readAloudOption = view.findViewById(R.id.readAloudOption);
        TextView copyOption = view.findViewById(R.id.copyOption);
        TextView regenerateOption = view.findViewById(R.id.regenerateOption);
        TextView reportOption = view.findViewById(R.id.reportOption);
        TextView selectTextOption = view.findViewById(R.id.selectTextOption);

        readAloudOption.setOnClickListener(v -> {
            if (readAloudListener != null) {
                readAloudListener.onReadAloud();
            }
            dismiss();
        });

        copyOption.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("AI Response", responseText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(requireContext(), "Response copied to clipboard", Toast.LENGTH_SHORT).show();
            dismiss();
        });

        regenerateOption.setOnClickListener(v -> {
            if (regenerateListener != null) {
                regenerateListener.onRegenerate();
            }
            dismiss();
        });

        return view;
    }

    private void showReportDialog() {
        // Use MaterialAlertDialogBuilder and Material UI components
        Context context = requireContext();
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(context);
        builder.setTitle("Report Response");
        builder.setMessage("Please describe the issue with this response:");

        // Create a TextInputLayout and TextInputEditText for Material UI
        com.google.android.material.textfield.TextInputLayout inputLayout = new com.google.android.material.textfield.TextInputLayout(context);
        inputLayout.setBoxBackgroundMode(com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_OUTLINE);
        inputLayout.setHint("Your feedback");
        com.google.android.material.textfield.TextInputEditText input = new com.google.android.material.textfield.TextInputEditText(context);
        input.setHint("Your feedback");
        inputLayout.addView(input);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        inputLayout.setPadding(padding, padding, padding, 0);
        builder.setView(inputLayout);

        builder.setPositiveButton("Submit", (dialog, which) -> {
            String feedback = input.getText() != null ? input.getText().toString().trim() : "";
            if (!feedback.isEmpty()) {
                sendReportToFirestore(feedback, context);
            } else {
                Toast.makeText(context, "Feedback cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void sendReportToFirestore(String feedback, Context safeContext) {
        // Get user prompt from parent activity if possible
        String userPrompt = null;
        if (getActivity() instanceof NewUIActivity) {
            userPrompt = ((NewUIActivity) getActivity()).getLastUserPromptForResponse(responseText);
        }
        com.google.firebase.firestore.FirebaseFirestore db = com.google.firebase.firestore.FirebaseFirestore.getInstance();
        java.util.Map<String, Object> report = new java.util.HashMap<>();
        report.put("userPrompt", userPrompt);
        report.put("aiResponse", responseText);
        report.put("feedback", feedback);
        report.put("timestamp", System.currentTimeMillis());
        db.collection("reports").add(report)
                .addOnSuccessListener(documentReference -> {
                    if (safeContext != null) {
                        Toast.makeText(safeContext, "Report submitted", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (safeContext != null) {
                        Toast.makeText(safeContext, "Failed to submit report", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void enableTextSelection() {
        // Try to find the TextView in the parent dialog
        if (getActivity() == null) return;
        android.app.Dialog dialog = getDialog();
        if (dialog == null) return;
        View parent = dialog.getWindow().getDecorView();
        TextView textView = parent.findViewById(R.id.airesponse);
        if (textView != null) {
            textView.setTextIsSelectable(true);
            android.widget.Toast.makeText(requireContext(), "Text selection enabled", android.widget.Toast.LENGTH_SHORT).show();
        } else {
            android.widget.Toast.makeText(requireContext(), "Could not enable text selection", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.reportOption).setOnClickListener(v -> {
            showReportDialog();
            dismiss();
        });
        view.findViewById(R.id.selectTextOption).setOnClickListener(v -> {
            enableTextSelection();
            dismiss();
        });
    }
}