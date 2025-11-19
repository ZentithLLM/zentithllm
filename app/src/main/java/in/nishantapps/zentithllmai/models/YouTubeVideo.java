package in.nishantapps.zentithllmai.models;

public class YouTubeVideo {
    private String title;
    private String url;
    private String duration;
    private long views;
    private String author;
    private String thumbnail;

    public YouTubeVideo() {}

    public YouTubeVideo(String title, String url, String duration, long views, String author, String thumbnail) {
        this.title = title;
        this.url = url;
        this.duration = duration;
        this.views = views;
        this.author = author;
        this.thumbnail = thumbnail;
    }

    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public String getDuration() { return duration; }
    public long getViews() { return views; }
    public String getAuthor() { return author; }
    public String getThumbnail() { return thumbnail; }

    public void setTitle(String title) { this.title = title; }
    public void setUrl(String url) { this.url = url; }
    public void setDuration(String duration) { this.duration = duration; }
    public void setViews(long views) { this.views = views; }
    public void setAuthor(String author) { this.author = author; }
    public void setThumbnail(String thumbnail) { this.thumbnail = thumbnail; }
}
