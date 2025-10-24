package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.squareup.picasso.Picasso;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.YouTubeVideo;

/**
 * Adapter for displaying YouTube video results in a RecyclerView
 */
public class YouTubeVideoAdapter extends RecyclerView.Adapter<YouTubeVideoAdapter.VideoViewHolder> {

    private Context context;
    private List<YouTubeVideo> videos;

    public YouTubeVideoAdapter(Context context, List<YouTubeVideo> videos) {
        this.context = context;
        this.videos = videos;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.youtube_api_response, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        YouTubeVideo video = videos.get(position);

        holder.title.setText(video.getTitle());
        holder.author.setText(video.getAuthor());
        holder.duration.setText(video.getDuration());

        // Load thumbnail using Picasso
        Picasso.get()
                .load(video.getThumbnail())
                .placeholder(R.drawable.banner)
                .error(R.drawable.banner)
                .into(holder.thumbnail);

        // Set click listener to open YouTube video
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(video.getUrl()));
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return videos.size();
    }

    static class VideoViewHolder extends RecyclerView.ViewHolder {
        ImageView thumbnail;
        TextView title;
        TextView author;
        TextView duration;

        VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            thumbnail = itemView.findViewById(R.id.youtube_tumbnail);
            title = itemView.findViewById(R.id.youtube_title);
            author = itemView.findViewById(R.id.youtube_author);
            duration = itemView.findViewById(R.id.youtube_duration);
        }
    }
}
