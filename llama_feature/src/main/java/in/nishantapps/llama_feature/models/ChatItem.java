package in.nishantapps.llama_feature.models;

public class ChatItem {
    private final String chatId;
    private final String title;
    private final String preview;
    private final long timestamp;
    private final int messageCount;

    public ChatItem(String chatId, String title, String preview, long timestamp, int messageCount) {
        this.chatId = chatId;
        this.title = title;
        this.preview = preview;
        this.timestamp = timestamp;
        this.messageCount = messageCount;
    }

    public String getChatId() {
        return chatId;
    }

    public String getTitle() {
        return title;
    }

    public String getPreview() {
        return preview;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public int getMessageCount() {
        return messageCount;
    }
}
