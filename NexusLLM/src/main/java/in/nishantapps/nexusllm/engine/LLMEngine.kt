package in.nishantapps.nexusllm.engine;

import in.nishantapps.nexusllm.models.ModelSpec;

public interface LLMEngine {
    void load(ModelSpec model);
    void generate(String prompt, LLMCallback callback);
    void stop();
    void release();
}
