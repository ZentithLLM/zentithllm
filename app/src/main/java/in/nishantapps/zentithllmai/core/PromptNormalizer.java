package in.nishantapps.zentithllmai.core;

import java.util.List;

import in.nishantapps.zentithllmai.models.ChatMessage;

public class PromptNormalizer {

    public static final String SYSTEM_PROMPT =
            "You are ZentithLLM, an offline and private AI assistant. " +
                    "Be helpful, concise, and accurate.";

    public static String buildPrompt(List<ChatMessage> history) {
        StringBuilder sb = new StringBuilder();

        sb.append("System:\n");
        sb.append(SYSTEM_PROMPT).append("\n\n");

        for (ChatMessage msg : history) {
            switch (msg.role) {
                case USER:
                    sb.append("User:\n");
                    break;
                case ASSISTANT:
                    sb.append("Assistant:\n");
                    break;
                default:
                    continue;
            }
            sb.append(msg.getText()).append("\n\n");
        }

        sb.append("Assistant:\n");
        return sb.toString();
    }
}
