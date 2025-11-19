package in.nishantapps.zentithllmai.models;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Represents a single message in the chat history.
 * Can be either user-generated or AI-generated.
 * Stores metadata such as timing stats, thinking text, and animation state.
 */
public class Message {

    /** Used to generate unique IDs starting from current time in milliseconds. */
    private static final AtomicLong ID_GENERATOR = new AtomicLong(System.currentTimeMillis());

    /** Unique message ID */
    private final long id;

    /** Message text */
    private String text;

    /** True if message is from the user, false if from AI */
    private boolean isUser;

    /** Time taken to generate the full response in milliseconds */
    private long responseTime;

    /** Time taken until first token is received (in seconds) */
    private double firstTokenTime;

    /** Prefill token generation speed (tokens/sec) */
    private double prefillSpeed;

    /** Token decode speed (tokens/sec) */
    private double decodeSpeed;

    /** Network latency (in seconds) */
    private double latency;

    /** AI's "thinking" text, if any (for reasoning models) */
    private String thinkingText;

    /** Whether to show debug/stats info */
    private boolean showStats;

    /** Whether the response is fully generated */
    private boolean isDone;

    /** Whether animation (typing effect) is completed */
    private boolean animationComplete;

    /** The last animated text displayed (for incremental rendering) */
    private String lastAnimatedText;

    /** YouTube videos associated with this message (if any) */
    private List<YouTubeVideo> youtubeVideos;

    /** YouTube search keyword (if this is a YouTube search result) */
    private String youtubeSearchKeyword;

    /** Whether this message is currently loading YouTube results */
    private boolean loadingYouTubeResults;

    /** Optional image attachment URI (string form) for user messages */
    private String imageUri;

    /** Default constructor assigns unique ID */
    public Message() {
        this.id = ID_GENERATOR.getAndIncrement();
        this.youtubeVideos = new ArrayList<>();
        this.youtubeSearchKeyword = null;
        this.loadingYouTubeResults = false;
        this.imageUri = null;
    }

    /** Constructor with text and role */
    public Message(String text, boolean isUser) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.text = text;
        this.isUser = isUser;
        this.responseTime = 0;
        this.firstTokenTime = 0;
        this.prefillSpeed = 0;
        this.decodeSpeed = 0;
        this.latency = 0;
        this.thinkingText = "";
        this.showStats = false;
        this.isDone = false;
        this.animationComplete = false;
        this.lastAnimatedText = "";
        this.youtubeVideos = new ArrayList<>();
        this.youtubeSearchKeyword = null;
        this.loadingYouTubeResults = false;
        this.imageUri = null;
    }

    // ======= GETTERS =======
    public long getId() { return id; }
    public String getText() { return text; }
    public boolean isUser() { return isUser; }
    public long getResponseTime() { return responseTime; }
    public double getFirstTokenTime() { return firstTokenTime; }
    public double getPrefillSpeed() { return prefillSpeed; }
    public double getDecodeSpeed() { return decodeSpeed; }
    public double getLatency() { return latency; }
    public String getThinkingText() { return thinkingText; }
    public boolean isShowStats() { return showStats; }
    public boolean isDone() { return isDone; }
    public boolean isAnimationComplete() { return animationComplete; }
    public String getLastAnimatedText() { return lastAnimatedText; }
    public List<YouTubeVideo> getYoutubeVideos() { return youtubeVideos; }
    public String getYoutubeSearchKeyword() { return youtubeSearchKeyword; }
    public boolean isLoadingYouTubeResults() { return loadingYouTubeResults; }
    public String getImageUri() { return imageUri; }

    // ======= SETTERS =======
    public void setText(String text) { this.text = text; }
    public void setResponseTime(long responseTime) { this.responseTime = responseTime; }
    public void setFirstTokenTime(double firstTokenTime) { this.firstTokenTime = firstTokenTime; }
    public void setPrefillSpeed(double prefillSpeed) { this.prefillSpeed = prefillSpeed; }
    public void setDecodeSpeed(double decodeSpeed) { this.decodeSpeed = decodeSpeed; }
    public void setLatency(double latency) { this.latency = latency; }
    public void setThinkingText(String thinkingText) { this.thinkingText = thinkingText; }
    public void setShowStats(boolean showStats) { this.showStats = showStats; }
    public void setDone(boolean done) { this.isDone = done; }
    public void setAnimationComplete(boolean animationComplete) { this.animationComplete = animationComplete; }
    public void setLastAnimatedText(String lastAnimatedText) { this.lastAnimatedText = lastAnimatedText; }
    public void setYoutubeVideos(List<YouTubeVideo> youtubeVideos) { this.youtubeVideos = youtubeVideos; }
    public void setYoutubeSearchKeyword(String youtubeSearchKeyword) { this.youtubeSearchKeyword = youtubeSearchKeyword; }
    public void setLoadingYouTubeResults(boolean loadingYouTubeResults) { this.loadingYouTubeResults = loadingYouTubeResults; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }
}
