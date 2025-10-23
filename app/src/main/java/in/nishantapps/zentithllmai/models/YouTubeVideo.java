package in.nishantapps.zentithllmai.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class YouTubeResponse {
    @SerializedName("results")
    private List<YouTubeVideo> results;

    public List<YouTubeVideo> getResults() {
        return results;
    }
}

public class YouTubeVideo {
    private String title;
    private String url;
    private String duration;
    private long views;
    private String author;
    private String thumbnail;

    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public String getDuration() { return duration; }
    public long getViews() { return views; }
    public String getAuthor() { return author; }
    public String getThumbnail() { return thumbnail; }
}
