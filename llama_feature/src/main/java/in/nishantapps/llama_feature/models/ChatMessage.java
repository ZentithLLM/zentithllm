package in.nishantapps.llama_feature.models;

public class ChatMessage {

    public enum Role {
        SYSTEM,
        USER,
        ASSISTANT
    }

    public final Role role;
    private String content;
    public final long timestamp;
    private boolean isLoading = false;

    // Primary constructor
    public ChatMessage(Role role, String content, long timestamp) {
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
    }

    // Convenience constructor: uses current time
    public ChatMessage(Role role, String content) {
        this(role, content, System.currentTimeMillis());
    }

    // Accessors for adapter and other code
    public String getText() {
        return content;
    }

    public void setText(String text) {
        this.content = text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public Role getRole() {
        return role;
    }

    public boolean isLoading() {
        return isLoading;
    }

    public void setLoading(boolean loading) {
        isLoading = loading;
    }
}
