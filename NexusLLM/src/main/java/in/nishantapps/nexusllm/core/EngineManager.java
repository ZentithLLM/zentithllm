package in.nishantapps.nexusllm.core;

import in.nishantapps.nexusllm.engine.FakeEngine;
import in.nishantapps.nexusllm.engine.LLMCallback;
import in.nishantapps.nexusllm.engine.LLMEngine;
import in.nishantapps.nexusllm.models.ModelSpec;
import in.nishantapps.nexusllm.models.ChatMessage;

public class EngineManager {

    private LLMEngine engine;
    private final ChatHistory history = new ChatHistory();


    public void start(ModelSpec model) {
        release();
        engine = new FakeEngine();
        engine.load(model);
    }

    public void generate(String userInput, LLMCallback callback) {
        if (engine == null) return;

        history.add(ChatMessage.Role.USER, userInput);

        String prompt = PromptNormalizer.buildPrompt(history.getMessages());

        engine.generate(prompt, new LLMCallback() {
            StringBuilder assistantReply = new StringBuilder();

            @Override
            public void onToken(String token) {
                assistantReply.append(token);
                callback.onToken(token);
            }

            @Override
            public void onComplete() {
                history.add(ChatMessage.Role.ASSISTANT, assistantReply.toString());
                callback.onComplete();
            }

            @Override
            public void onError(Throwable t) {
                callback.onError(t);
            }
        });
    }


    public void stop() {
        if (engine != null) engine.stop();
    }

    public void release() {
        if (engine != null) {
            engine.release();
            engine = null;
        }
    }
}
