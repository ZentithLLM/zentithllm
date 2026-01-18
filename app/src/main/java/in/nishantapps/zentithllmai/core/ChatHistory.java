package in.nishantapps.zentithllmai.core;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.models.ChatMessage;

public class ChatHistory {

    private final List<ChatMessage> messages = new ArrayList<>();

    public void add(ChatMessage.Role role, String content) {
        messages.add(new ChatMessage(role, content));
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void clear() {
        messages.clear();
    }
}
