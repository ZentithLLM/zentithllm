package in.nishantapps.zentithllmai.engine;

import in.nishantapps.zentithllmai.models.ModelSpec;

public interface LLMEngine {
    void load(ModelSpec model);
    void generate(String prompt, LLMCallback callback);
    void stop();
    void release();
}
