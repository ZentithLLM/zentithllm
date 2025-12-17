package in.nishantapps.zentithllmai.models;

public class ChatMessage {

    public enum Role {
        SYSTEM,
        USER,
        ASSISTANT
    }

    // Keep fields public for existing direct access while making them final for immutability
    public final Role role;
    public final String content;
    public final long timestamp;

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

    public long getTimestamp() {
        return timestamp;
    }

    public Role getRole() {
        return role;
    }
}
