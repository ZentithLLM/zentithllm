package in.nishantapps.zentithllmai.models;

public class ChatItem {
    private String chatId;
    private String title;
    private String preview;
    private long timestamp;
    private int messageCount;

    public ChatItem(String chatId, String title, String preview, long timestamp, int messageCount) {
        this.chatId = chatId;
        this.title = title;
        this.preview = preview;
        this.timestamp = timestamp;
        this.messageCount = messageCount;
    }

    // Getters
    public String getChatId() { return chatId; }
    public String getTitle() { return title; }
    public String getPreview() { return preview; }
    public long getTimestamp() { return timestamp; }
    public int getMessageCount() { return messageCount; }

    // Setters
    public void setChatId(String chatId) { this.chatId = chatId; }
    public void setTitle(String title) { this.title = title; }
    public void setPreview(String preview) { this.preview = preview; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public void setMessageCount(int messageCount) { this.messageCount = messageCount; }
}