package in.nishantapps.zentithllmai.engine;

import android.os.Handler;
import android.os.Looper;

import in.nishantapps.zentithllmai.models.ModelSpec;

public class FakeEngine implements LLMEngine {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean stopped = false;

    @Override
    public void load(ModelSpec model) {
        // Nothing to load
    }

    @Override
    public void generate(String prompt, LLMCallback callback) {
        stopped = false;

        String fakeResponse =
                "This is a fake response. " +
                        "It simulates token streaming. " +
                        "Your architecture is working.";

        String[] tokens = fakeResponse.split(" ");

        streamTokens(tokens, 0, callback);
    }

    private void streamTokens(String[] tokens, int index, LLMCallback cb) {
        if (stopped || index >= tokens.length) {
            cb.onComplete();
            return;
        }

        cb.onToken(tokens[index] + " ");

        handler.postDelayed(() ->
                streamTokens(tokens, index + 1, cb), 120);
    }

    @Override
    public void stop() {
        stopped = true;
    }

    @Override
    public void release() {
        stopped = true;
    }
}
