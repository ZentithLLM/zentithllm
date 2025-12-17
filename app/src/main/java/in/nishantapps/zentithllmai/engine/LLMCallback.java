package in.nishantapps.zentithllmai.engine;

public interface LLMCallback {
    void onToken(String token);
    void onComplete();
    void onError(Throwable t);
}
