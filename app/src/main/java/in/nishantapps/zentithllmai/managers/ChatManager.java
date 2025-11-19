package in.nishantapps.zentithllmai.managers;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.models.ChatItem;
import in.nishantapps.zentithllmai.models.Message;

/**
 * Manages chat persistence, history, and title animations
 */
public class ChatManager {
    private static final String CHAT_STORAGE_DIR = "saved_chats";
    
    private final Context context;
    private String currentChatId = null;
    private boolean chatModified = false;
    
    // Chat title typing animation
    private Handler typingHandler = new Handler(Looper.getMainLooper());
    private Runnable typingRunnable;
    private String fullChatTitle = "";
    private int typingIndex = 0;
    private boolean showCursor = false;
    private TextView chatTitle;
    
    private ChatChangeCallback callback;
    
    public interface ChatChangeCallback {
        void onChatSaved(String chatId);
        void onChatLoaded(String chatId, List<Message> messages, String title);
        void onChatCleared();
        void onChatTitleUpdated(String title);
    }
    
    public ChatManager(Context context) {
        this.context = context;
    }
    
    public void setCallback(ChatChangeCallback callback) {
        this.callback = callback;
    }
    
    public void setChatTitleView(TextView chatTitle) {
        this.chatTitle = chatTitle;
    }
    
    /**
     * Creates a new chat session with unique ID
     */
    public void createNewChat() {
        // Save current chat if it exists
        if (currentChatId != null && chatModified) {
            saveCurrentChat(null);
        }
        
        // Generate new chat ID
        currentChatId = "chat_" + System.currentTimeMillis();
        chatModified = false;
        
        AppLogger.getInstance().log("Created new chat: " + currentChatId);
    }
    
    /**
     * Saves current chat to a JSON file
     */
    public void saveCurrentChat(List<Message> messages) {
        if (currentChatId == null || messages == null || messages.isEmpty()) {
            return;
        }
        
        try {
            // Create chat storage directory
            File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
            if (!chatDir.exists()) {
                chatDir.mkdirs();
            }
            
            // Create JSON object for chat
            JSONObject chatData = new JSONObject();
            chatData.put("chatId", currentChatId);
            chatData.put("timestamp", System.currentTimeMillis());
            chatData.put("title", fullChatTitle.isEmpty() ? "New Chat" : fullChatTitle);
            
            // Convert messages to JSON array
            JSONArray messagesArray = new JSONArray();
            for (Message message : messages) {
                JSONObject messageObj = new JSONObject();
                messageObj.put("text", message.getText());
                messageObj.put("isUser", message.isUser());
                messageObj.put("timestamp", System.currentTimeMillis());
                
                // Add AI response metadata if available
                if (!message.isUser()) {
                    messageObj.put("responseTime", message.getResponseTime());
                    messageObj.put("firstTokenTime", message.getFirstTokenTime());
                    messageObj.put("prefillSpeed", message.getPrefillSpeed());
                    messageObj.put("decodeSpeed", message.getDecodeSpeed());
                    messageObj.put("latency", message.getLatency());
                }
                
                messagesArray.put(messageObj);
            }
            chatData.put("messages", messagesArray);
            
            // Save to file
            File chatFile = new File(chatDir, currentChatId + ".json");
            FileWriter writer = new FileWriter(chatFile);
            writer.write(chatData.toString(2)); // Pretty print with 2-space indent
            writer.close();
            
            chatModified = false;
            AppLogger.getInstance().log("Chat saved: " + chatFile.getAbsolutePath());
            
            if (callback != null) {
                callback.onChatSaved(currentChatId);
            }
            
        } catch (JSONException | IOException e) {
            AppLogger.getInstance().log("Error saving chat: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Loads a chat from file by chat ID
     */
    public void loadChatFromFile(String chatId) {
        try {
            File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
            File chatFile = new File(chatDir, chatId + ".json");
            
            if (!chatFile.exists()) {
                AppLogger.getInstance().log("Chat file not found: " + chatId);
                return;
            }
            
            // Read file content
            StringBuilder content = new StringBuilder();
            BufferedReader reader = new BufferedReader(new FileReader(chatFile));
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            reader.close();
            
            // Parse JSON
            JSONObject chatData = new JSONObject(content.toString());
            String title = chatData.optString("title", "");
            JSONArray messagesArray = chatData.getJSONArray("messages");
            
            // Load messages
            List<Message> messages = new ArrayList<>();
            for (int i = 0; i < messagesArray.length(); i++) {
                JSONObject messageObj = messagesArray.getJSONObject(i);
                String text = messageObj.getString("text");
                boolean isUser = messageObj.getBoolean("isUser");
                
                Message message = new Message(text, isUser);
                
                // Load AI response metadata if available
                if (!isUser) {
                    message.setResponseTime(messageObj.optLong("responseTime", 0));
                    message.setFirstTokenTime(messageObj.optDouble("firstTokenTime", 0));
                    message.setPrefillSpeed(messageObj.optDouble("prefillSpeed", 0));
                    message.setDecodeSpeed(messageObj.optDouble("decodeSpeed", 0));
                    message.setLatency(messageObj.optDouble("latency", 0));
                    message.setDone(true); // Loaded messages are complete
                }
                
                messages.add(message);
            }
            
            currentChatId = chatId;
            chatModified = false;
            fullChatTitle = title;
            
            if (callback != null) {
                callback.onChatLoaded(chatId, messages, title);
            }
            
            // Update chat title if available
            if (!title.isEmpty() && chatTitle != null) {
                chatTitle.post(() -> {
                    chatTitle.setText(title);
                    chatTitle.setVisibility(TextView.VISIBLE);
                });
            }
            
            AppLogger.getInstance().log("Chat loaded: " + chatId + " with " + messages.size() + " messages");
            
        } catch (JSONException | IOException e) {
            AppLogger.getInstance().log("Error loading chat: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Gets list of all saved chats
     */
    public List<String> getSavedChats() {
        List<String> chatIds = new ArrayList<>();
        
        File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
        if (chatDir.exists() && chatDir.isDirectory()) {
            File[] chatFiles = chatDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (chatFiles != null) {
                for (File file : chatFiles) {
                    String chatId = file.getName().replace(".json", "");
                    chatIds.add(chatId);
                }
            }
        }
        
        // Sort by creation time (newest first)
        chatIds.sort((a, b) -> {
            long timeA = Long.parseLong(a.substring(5)); // Remove "chat_" prefix
            long timeB = Long.parseLong(b.substring(5));
            return Long.compare(timeB, timeA);
        });
        
        return chatIds;
    }
    
    /**
     * Loads chat history and returns chat items
     */
    public List<ChatItem> loadChatHistory() {
        List<ChatItem> chatItems = new ArrayList<>();
        
        try {
            List<String> savedChats = getSavedChats();
            
            for (String chatId : savedChats) {
                File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
                File chatFile = new File(chatDir, chatId + ".json");
                
                if (chatFile.exists()) {
                    // Read basic chat info
                    StringBuilder content = new StringBuilder();
                    BufferedReader reader = new BufferedReader(new FileReader(chatFile));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line);
                    }
                    reader.close();
                    
                    JSONObject chatData = new JSONObject(content.toString());
                    String title = chatData.optString("title", "New Chat");
                    long timestamp = chatData.optLong("timestamp", 0);
                    JSONArray messagesArray = chatData.optJSONArray("messages");
                    
                    String preview = "";
                    int messageCount = 0;
                    
                    if (messagesArray != null && messagesArray.length() > 0) {
                        messageCount = messagesArray.length();
                        // Get first user message as preview
                        for (int i = 0; i < messagesArray.length(); i++) {
                            JSONObject msgObj = messagesArray.getJSONObject(i);
                            if (msgObj.optBoolean("isUser", false)) {
                                preview = msgObj.optString("text", "");
                                break;
                            }
                        }
                    }
                    
                    ChatItem chatItem = new ChatItem(chatId, title, preview, timestamp, messageCount);
                    chatItems.add(chatItem);
                }
            }
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading chat history: " + e.getMessage());
        }
        
        return chatItems;
    }
    
    /**
     * Deletes a saved chat file
     */
    public void deleteChatFile(String chatId) {
        try {
            File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
            File chatFile = new File(chatDir, chatId + ".json");
            
            if (chatFile.exists()) {
                boolean deleted = chatFile.delete();
                if (deleted) {
                    AppLogger.getInstance().log("Chat deleted: " + chatId);
                } else {
                    AppLogger.getInstance().log("Failed to delete chat: " + chatId);
                }
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Error deleting chat: " + e.getMessage());
        }
    }
    
    /**
     * Clears all saved chats
     */
    public void clearAllChats() {
        try {
            File chatDir = new File(context.getFilesDir(), CHAT_STORAGE_DIR);
            if (chatDir.exists() && chatDir.isDirectory()) {
                File[] chatFiles = chatDir.listFiles((dir, name) -> name.endsWith(".json"));
                if (chatFiles != null) {
                    for (File file : chatFiles) {
                        file.delete();
                    }
                }
            }
            
            AppLogger.getInstance().log("All chats cleared");
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error clearing all chats: " + e.getMessage());
        }
    }
    
    /**
     * Updates chat title with first message (truncated to 17 characters) with typing animation
     */
    public void updateChatTitle(String firstMessage) {
        if (chatTitle != null && firstMessage != null && !firstMessage.trim().isEmpty()) {
            // Cancel any existing typing animation
            stopTypingAnimation();
            
            // Prepare the title text
            String title = firstMessage.trim();
            if (title.length() > 17) {
                title = title.substring(0, 17) + "...";
            }
            
            fullChatTitle = title;
            typingIndex = 0;
            
            // Show the chat title container
            chatTitle.post(() -> {
                chatTitle.setVisibility(TextView.VISIBLE);
                chatTitle.setText(""); // Start with empty text
            });
            
            // Start typing animation
            startTypingAnimation();
            
            if (callback != null) {
                callback.onChatTitleUpdated(fullChatTitle);
            }
        }
    }
    
    /**
     * Starts the typing animation for chat title
     */
    private void startTypingAnimation() {
        typingRunnable = new Runnable() {
            @Override
            public void run() {
                if (typingIndex <= fullChatTitle.length() && chatTitle != null) {
                    // Update text with current characters
                    String currentText = fullChatTitle.substring(0, typingIndex);
                    
                    // Add blinking cursor during typing
                    if (typingIndex < fullChatTitle.length()) {
                        showCursor = !showCursor;
                        currentText += (showCursor ? "|" : "");
                    }
                    
                    final String finalText = currentText;
                    chatTitle.post(() -> chatTitle.setText(finalText));
                    
                    if (typingIndex < fullChatTitle.length()) {
                        // Still typing - continue animation
                        if (showCursor) {
                            // Just blinked cursor, advance to next character
                            typingIndex++;
                            showCursor = false;
                            // Vary typing speed slightly for more natural feel
                            int delay = 100 + (int)(Math.random() * 50); // 100-150ms per character
                            typingHandler.postDelayed(this, delay);
                        } else {
                            // Show cursor for a bit
                            int blinkDelay = 150;
                            typingHandler.postDelayed(this, blinkDelay);
                        }
                    } else {
                        // Typing finished, show final text without cursor
                        chatTitle.post(() -> chatTitle.setText(fullChatTitle));
                    }
                }
            }
        };
        
        // Start with a small initial delay
        typingHandler.postDelayed(typingRunnable, 300);
    }
    
    /**
     * Stops the typing animation and shows full title
     */
    public void stopTypingAnimation() {
        if (typingRunnable != null) {
            typingHandler.removeCallbacks(typingRunnable);
            typingRunnable = null;
        }
        
        if (chatTitle != null && !fullChatTitle.isEmpty()) {
            chatTitle.post(() -> chatTitle.setText(fullChatTitle));
        }
    }
    
    /**
     * Clears current chat state
     */
    public void clearCurrentChat() {
        stopTypingAnimation();
        if (chatTitle != null) {
            chatTitle.post(() -> chatTitle.setVisibility(TextView.GONE));
        }
        fullChatTitle = "";
        typingIndex = 0;
        showCursor = false;
        currentChatId = null;
        chatModified = false;
        
        if (callback != null) {
            callback.onChatCleared();
        }
    }
    
    // Getters and setters
    public String getCurrentChatId() {
        return currentChatId;
    }
    
    public boolean isChatModified() {
        return chatModified;
    }
    
    public void setChatModified(boolean modified) {
        this.chatModified = modified;
    }
    
    public String getFullChatTitle() {
        return fullChatTitle;
    }
    
    public void cleanup() {
        stopTypingAnimation();
        if (typingHandler != null) {
            typingHandler.removeCallbacksAndMessages(null);
        }
    }
}
