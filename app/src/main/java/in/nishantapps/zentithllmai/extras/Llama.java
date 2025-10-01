package in.nishantapps.zentithllmai.extras;

import android.util.Log;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.llama.LLamaAndroid;


public class Llama extends ViewModel {
    private static final String TAG = "MainViewModel";
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final LLamaAndroid llamaAndroid;
    private final MutableLiveData<List<String>> messages = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();

    public Llama() {
        llamaAndroid = LLamaAndroid.getInstance();

        List<String> initialMessages = new ArrayList<>();
        initialMessages.add("Initializing...");
        messages.setValue(initialMessages);
        message.setValue("");
    }

    @Override
    protected void onCleared() {
        super.onCleared();

        llamaAndroid.unload().exceptionally(throwable -> {
            if (throwable instanceof IllegalStateException) {
                addMessage(throwable.getMessage());
            }
            return null;
        });
    }

    public void send(String text) {
        message.setValue("");

        // Add to messages console
        addMessage(text);
        addMessage("");

        llamaAndroid.send(text, false, token -> {
            // Update the last message with the new token
            List<String> currentMessages = messages.getValue();
            if (currentMessages != null && !currentMessages.isEmpty()) {
                List<String> updatedMessages = new ArrayList<>(currentMessages);
                String lastMessage = updatedMessages.get(updatedMessages.size() - 1);
                updatedMessages.set(updatedMessages.size() - 1, lastMessage + token);
                messages.postValue(updatedMessages);
            }
        });
    }

    public void send(String text, boolean stream, java.util.function.Consumer<String> tokenCallback) {
        // Add to messages console
        addMessage(text);
        addMessage("");

        llamaAndroid.send(text, stream, tokenCallback);
    }

    public void bench(int pp, int tg, int pl, int nr) {
        long start = System.nanoTime();

        llamaAndroid.bench(pp, tg, pl, nr)
                .thenAccept(warmupResult -> {
                    long end = System.nanoTime();
                    addMessage(warmupResult);

                    double warmup = (end - start) / NANOS_PER_SECOND;
                    addMessage("Warm up time: " + warmup + " seconds, please wait...");

                    if (warmup > 5.0) {
                        addMessage("Warm up took too long, aborting benchmark");
                        return;
                    }

                    llamaAndroid.bench(512, 128, 1, 3)
                            .thenAccept(this::addMessage)
                            .exceptionally(throwable -> {
                                Log.e(TAG, "bench() failed", throwable);
                                addMessage(throwable.getMessage());
                                return null;
                            });
                })
                .exceptionally(throwable -> {
                    Log.e(TAG, "bench() failed", throwable);
                    if (throwable instanceof IllegalStateException) {
                        addMessage(throwable.getMessage());
                    }
                    return null;
                });
    }

    public java.util.concurrent.CompletableFuture<Void> load(String pathToModel) {
        return llamaAndroid.load(pathToModel)
                .thenRun(() -> addMessage("Loaded " + pathToModel))
                .exceptionally(throwable -> {
                    Log.e(TAG, "load() failed", throwable);
                    if (throwable instanceof IllegalStateException) {
                        addMessage(throwable.getMessage());
                    }
                    return null;
                });
    }

    public void updateMessage(String newMessage) {
        message.setValue(newMessage);
    }

    public void clear() {
        messages.setValue(new ArrayList<>());
    }

    public void log(String messageText) {
        addMessage(messageText);
    }

    private void addMessage(String messageText) {
        List<String> currentMessages = messages.getValue();
        if (currentMessages == null) {
            currentMessages = new ArrayList<>();
        }

        List<String> updatedMessages = new ArrayList<>(currentMessages);
        updatedMessages.add(messageText);
        messages.setValue(updatedMessages);
    }

    public String getMessagesAsString() {
        List<String> currentMessages = messages.getValue();
        if (currentMessages == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (String msg : currentMessages) {
            sb.append(msg).append("\n");
        }
        return sb.toString();
    }

    // Getters for LiveData
    public MutableLiveData<List<String>> getMessages() {
        return messages;
    }

    public MutableLiveData<String> getMessage() {
        return message;
    }
}