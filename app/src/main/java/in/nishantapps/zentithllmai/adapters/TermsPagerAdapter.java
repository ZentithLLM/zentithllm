package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import in.nishantapps.zentithllmai.R;

public class TermsPagerAdapter extends RecyclerView.Adapter<TermsPagerAdapter.PageViewHolder> {
    private final Context context;
    private final int[] resources = {R.raw.terms_and_conditions, R.raw.privacy_policy};

    public TermsPagerAdapter(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_terms_page, parent, false);
        return new PageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        try {
            java.io.InputStream inputStream = context.getResources().openRawResource(resources[position]);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder content = new StringBuilder();
            String line;
            
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            
            holder.contentText.setText(content.toString());
            reader.close();
        } catch (Exception e) {
            holder.contentText.setText("Error loading content");
        }
    }

    @Override
    public int getItemCount() {
        return resources.length;
    }

    static class PageViewHolder extends RecyclerView.ViewHolder {
        TextView contentText;

        PageViewHolder(View itemView) {
            super(itemView);
            contentText = itemView.findViewById(R.id.terms_text);
        }
    }
} 