package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.activities.ChatActivity;

public class RecommendedModelBottomSheetDialog extends BottomSheetDialogFragment {
    public static RecommendedModelBottomSheetDialog newInstance() {
        return new RecommendedModelBottomSheetDialog();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        Context ctx = requireContext();
        Intent intent = new Intent(ctx, ChatActivity.class);
        startActivity(intent);
        dismiss();
        return inflater.inflate(R.layout.bottom_sheet_recommended_model, container, false);
    }
} 