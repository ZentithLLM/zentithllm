package in.nishantapps.zentithllmai.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.squareup.picasso.Picasso;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.activities.ChatActivity;
import in.nishantapps.zentithllmai.activities.DownloadActivity;
import in.nishantapps.zentithllmai.activities.NewUIActivity;
import in.nishantapps.zentithllmai.extras.FileUtils;
import in.nishantapps.zentithllmai.models.Model;

public class ModelAdapter extends RecyclerView.Adapter<ModelAdapter.ModelViewHolder> {
    private final Context context;
    private final List<Model> modelList;

    public ModelAdapter(Context context, List<Model> modelList) {
        this.context = context;
        this.modelList = modelList;
    }

    @NonNull
    @Override
    public ModelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.model_list, parent, false);
        return new ModelViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ModelViewHolder holder, int position) {
        Model model = modelList.get(position);

        // Safe value fallback
        String modelName = model.getModelName() != null ? model.getModelName() : "Unknown";
        String modelCompany = model.getModelCompany() != null ? model.getModelCompany() : "Unknown";
        String modelSize = model.getModelSize() != null ? model.getModelSize() : "Unknown";
        String modelDownloadUrl = model.getModelDownloadUrl() != null ? model.getModelDownloadUrl() : "";
        String modelImage = model.getModelImage() != null ? model.getModelImage() : "";

        holder.nameText.setText(modelName);
        holder.companyText.setText(modelCompany + " • " + modelSize);

        SharedPreferences prefs = context.getSharedPreferences("default_model", Context.MODE_PRIVATE);
        String defaultModelName = prefs.getString("modelName", null);
        holder.defaultIndicator.setVisibility(modelName.equals(defaultModelName) ? View.VISIBLE : View.GONE);

        if (!modelImage.trim().isEmpty()) {
            Picasso.get().load(modelImage)
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.baseline_report_problem_24)
                    .into(holder.imageView);
        } else {
            holder.imageView.setImageResource(R.drawable.ic_launcher_foreground);
        }

        String modelDirName = modelName.toLowerCase().replace(" ", "-").split("\\.")[0];
        File dir = new File(context.getFilesDir(), "llms/" + modelDirName);
        File jsonFile = new File(dir, "model_info.json");

        if (jsonFile.exists()) {
            holder.actionIcon.setImageDrawable(ContextCompat.getDrawable(context, R.drawable.outline_check_24));
            model.setIsDownloaded(true);
            holder.modelRatingStar.setVisibility(View.VISIBLE);
            holder.modelRatingText.setVisibility(View.VISIBLE);

            FirebaseFirestore.getInstance().collection("model_feedback")
                    .whereEqualTo("model", modelName)
                    .get()
                    .addOnSuccessListener(query -> {
                        float sum = 0;
                        int count = 0;
                        for (QueryDocumentSnapshot doc : query) {
                            Number rating = (Number) doc.get("rating");
                            if (rating != null) {
                                sum += rating.floatValue();
                                count++;
                            }
                        }
                        float avg = count > 0 ? sum / count : 0f;
                        holder.modelRatingText.setText(String.format("%.1f", avg));
                    });

            holder.modelRatingStar.setOnClickListener(v -> {
                View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_model_feedback, null);
                RatingBar ratingBar = dialogView.findViewById(R.id.modelRatingBar);
                android.widget.EditText feedbackInput = dialogView.findViewById(R.id.modelFeedbackInput);

                MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context).setView(dialogView);
                androidx.appcompat.app.AlertDialog dialog = builder.create();

                dialogView.findViewById(R.id.modelFeedbackCancel).setOnClickListener(view -> dialog.dismiss());

                dialogView.findViewById(R.id.modelFeedbackSubmit).setOnClickListener(view -> {
                    int rating = (int) ratingBar.getRating();
                    String feedback = feedbackInput.getText() != null ? feedbackInput.getText().toString().trim() : "";
                    String userId = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);

                    Map<String, Object> data = new HashMap<>();
                    data.put("model", modelName);
                    data.put("rating", rating);
                    data.put("feedback", feedback);
                    data.put("userId", userId);
                    data.put("timestamp", System.currentTimeMillis());

                    FirebaseFirestore.getInstance().collection("model_feedback")
                            .add(data)
                            .addOnSuccessListener(ref -> {
                                Toast.makeText(context, "Thank you for your rating!", Toast.LENGTH_SHORT).show();
                                FirebaseFirestore.getInstance().collection("model_feedback")
                                        .whereEqualTo("model", modelName)
                                        .get()
                                        .addOnSuccessListener(query -> {
                                            float sum = 0;
                                            int count = 0;
                                            for (QueryDocumentSnapshot doc : query) {
                                                Number r = (Number) doc.get("rating");
                                                if (r != null) {
                                                    sum += r.floatValue();
                                                    count++;
                                                }
                                            }
                                            float avg = count > 0 ? sum / count : 0f;
                                            holder.modelRatingText.setText(String.format("%.1f", avg));
                                        });
                            })
                            .addOnFailureListener(e -> Toast.makeText(context, "Failed to send rating", Toast.LENGTH_SHORT).show());

                    dialog.dismiss();
                });

                dialog.show();
            });

        } else {
            holder.actionIcon.setImageDrawable(ContextCompat.getDrawable(context, R.drawable.outline_download_24));
            model.setIsDownloaded(false); // This might be false depending on your logic
            holder.modelRatingStar.setVisibility(View.GONE);
            holder.modelRatingText.setVisibility(View.GONE);
        }

        holder.list.setOnClickListener(v -> {
            if (model.getIsDownloaded()) {
                boolean visible = holder.deleteButton.getVisibility() == View.VISIBLE;
                holder.deleteButton.setVisibility(visible ? View.GONE : View.VISIBLE);
//                holder.setDefaultButton.setVisibility(visible ? View.GONE : View.VISIBLE);
            }
        });

        holder.setDefaultButton.setOnClickListener(v -> {
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("modelName", modelName);
            String modelFileName = (!modelDownloadUrl.isEmpty() && modelDownloadUrl.contains("/"))
                    ? modelDownloadUrl.substring(modelDownloadUrl.lastIndexOf('/') + 1)
                    : "unknown_file";
            editor.putString("modelFileName", modelFileName);
            editor.apply();
            Toast.makeText(context, modelName + " set as default", Toast.LENGTH_SHORT).show();
            notifyDataSetChanged();
        });

        holder.deleteButton.setOnClickListener(v -> {
            MaterialAlertDialogBuilder materialAlertDialogBuilder = new MaterialAlertDialogBuilder(context);
            materialAlertDialogBuilder.setTitle("Delete Model");
            materialAlertDialogBuilder.setMessage("Are you sure you want to delete the model: " + modelName + "? This action cannot be undone.");
            materialAlertDialogBuilder.setPositiveButton("Yes", (dialog, id) -> {
                String modelDirName1 = modelName.toLowerCase().replace(" ", "-").split("\\.")[0];
                File modelDir = new File(context.getFilesDir(), "llms/" + modelDirName1);
                boolean deleted = FileUtils.deleteRecursive(modelDir);
                if (deleted) {
                    model.setIsDownloaded(false);
                    notifyDataSetChanged();
                    MaterialAlertDialogBuilder successDialog = new MaterialAlertDialogBuilder(context);
                    successDialog.setTitle("Success");
                    successDialog.setMessage("Model " + modelName + " deleted successfully.");
                    successDialog.setPositiveButton("OK", (dialog1, which) -> dialog1.dismiss());
                    successDialog.show();
                }
            });
            materialAlertDialogBuilder.setNegativeButton("No", (dialog, id) -> dialog.dismiss());
            materialAlertDialogBuilder.show();
        });

        holder.actionIcon.setOnClickListener(v -> {
            if (model.getIsDownloaded()) {
                Intent intent = new Intent(context, NewUIActivity.class);
                intent.putExtra("modelName", modelName.replace(" ", "-"));
                String modelFileName = (!modelDownloadUrl.isEmpty() && modelDownloadUrl.contains("/"))
                        ? modelDownloadUrl.substring(modelDownloadUrl.lastIndexOf('/') + 1)
                        : "unknown_file";
                intent.putExtra("modelFileName", modelFileName);
                context.startActivity(intent);
            } else {
                Intent intent = new Intent(context, NewUIActivity.class);
                intent.putExtra("model_url", modelDownloadUrl);
                intent.putExtra("model_fileName", modelName.toLowerCase().replace(" ", "-") + ".task");
                intent.putExtra("model_modelName", modelName);
                intent.putExtra("model_modelImage", modelImage);
                intent.putExtra("model_modelCompany", modelCompany);
                intent.putExtra("model_modelSize", modelSize);
                intent.putExtra("model_modelDownloadUrl", modelDownloadUrl);
                context.startActivity(intent);
            }
        });

        if (Boolean.TRUE.equals(model.getIsDownloading())) {
            holder.downloadProgress.setVisibility(View.VISIBLE);
            holder.stopDownloadButton.setVisibility(View.VISIBLE);
            holder.actionIcon.setVisibility(View.GONE);
            holder.downloadProgress.setProgress(model.getDownloadProgress());
        } else {
            holder.downloadProgress.setVisibility(View.GONE);
            holder.stopDownloadButton.setVisibility(View.GONE);
            holder.actionIcon.setVisibility(View.VISIBLE);
        }

        holder.stopDownloadButton.setOnClickListener(v -> {
            Intent cancelIntent = new Intent("CANCEL_DOWNLOAD");
            cancelIntent.putExtra("modelName", modelName);
            androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(context).sendBroadcast(cancelIntent);
        });
    }

    @Override
    public int getItemCount() {
        return modelList.size();
    }

    public static class ModelViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView, actionIcon;
        TextView nameText, companyText;
        Button deleteButton, setDefaultButton;
        LinearLayout list;
        ImageView modelRatingStar;
        TextView modelRatingText;
        View defaultIndicator;
        com.google.android.material.progressindicator.CircularProgressIndicator downloadProgress;
        ImageView stopDownloadButton;

        public ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.model_icon);
            nameText = itemView.findViewById(R.id.modelListName);
            companyText = itemView.findViewById(R.id.modelComapny_size); // single view
            actionIcon = itemView.findViewById(R.id.actionButton);
            deleteButton = itemView.findViewById(R.id.delete);
            setDefaultButton = itemView.findViewById(R.id.setDefault);
            list = itemView.findViewById(R.id.list);
            modelRatingStar = itemView.findViewById(R.id.modelRatingStar);
            modelRatingText = itemView.findViewById(R.id.modelRatingText);
            defaultIndicator = itemView.findViewById(R.id.defaultIndicator);
            downloadProgress = itemView.findViewById(R.id.downloadProgress);
            stopDownloadButton = itemView.findViewById(R.id.stopDownloadButton);
        }
    }
}
