package in.nishantapps.llama;

import android.util.Log;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

public class LLamaAndroid {
    private static final String TAG = "LLamaAndroid";
    private static LLamaAndroid instance;

    private final ThreadLocal<State> threadLocalState = ThreadLocal.withInitial(() -> new IdleState());
    private final ExecutorService runLoop;
    private final int nlen = 64;

    static {
        System.loadLibrary("llama-android");
    }

    private LLamaAndroid() {
        runLoop = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "Llm-RunLoop");
            thread.setUncaughtExceptionHandler((t, e) -> {
                Log.e(TAG, "Unhandled exception", e);
            });
            return thread;
        });

        // Initialize native components
        runLoop.submit(() -> {
            Log.d(TAG, "Dedicated thread for native code: " + Thread.currentThread().getName());
            logToAndroid();
            backendInit(false);
            Log.d(TAG, systemInfo());
        });
    }

    public static synchronized LLamaAndroid getInstance() {
        if (instance == null) {
            instance = new LLamaAndroid();
        }
        return instance;
    }

    // Native method declarations
    private native void logToAndroid();
    private native long loadModel(String filename);
    private native void freeModel(long model);
    private native long newContext(long model);
    private native void freeContext(long context);
    private native void backendInit(boolean numa);
    private native void backendFree();
    private native long newBatch(int nTokens, int embd, int nSeqMax);
    private native void freeBatch(long batch);
    private native long newSampler();
    private native void freeSampler(long sampler);
    private native String benchModel(long context, long model, long batch, int pp, int tg, int pl, int nr);
    private native String systemInfo();
    private native int completionInit(long context, long batch, String text, boolean formatChat, int nLen);
    private native String completionLoop(long context, long batch, long sampler, int nLen, IntVar ncur);
    private native void kvCacheClear(long context);

    public boolean isModelLoaded() {
        // Check if we're already on the runLoop thread
        if (Thread.currentThread().getName().equals("Llm-RunLoop")) {
            State state = threadLocalState.get();
            boolean loaded = state instanceof LoadedState;
            Log.d(TAG, "isModelLoaded() check on runLoop thread: state=" + state + ", loaded=" + loaded);
            return loaded;
        } else {
            // We're on a different thread, need to submit to runLoop
            try {
                CompletableFuture<Boolean> future = CompletableFuture.supplyAsync(() -> {
                    State state = threadLocalState.get();
                    boolean loaded = state instanceof LoadedState;
                    Log.d(TAG, "isModelLoaded() check on thread " + Thread.currentThread().getName() + ": state=" + state + ", loaded=" + loaded);
                    return loaded;
                }, runLoop);
                
                // Wait for the result with a longer timeout
                return future.get(5, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception e) {
                Log.e(TAG, "Error checking model loaded state: " + e.getMessage(), e);
                return false;
            }
        }
    }

    public String getStateInfo() {
        State state = threadLocalState.get();
        return "Thread: " + Thread.currentThread().getName() + ", State: " + state;
    }

    public CompletableFuture<String> bench(int pp, int tg, int pl, int nr) {
        return CompletableFuture.supplyAsync(() -> {
            State state = threadLocalState.get();
            if (state instanceof LoadedState) {
                LoadedState loadedState = (LoadedState) state;
                Log.d(TAG, "bench(): " + state);
                return benchModel(loadedState.context, loadedState.model, loadedState.batch, pp, tg, pl, nr);
            } else {
                throw new IllegalStateException("No model loaded");
            }
        }, runLoop);
    }

    public CompletableFuture<Void> load(String pathToModel) {
        return CompletableFuture.runAsync(() -> {
            Log.d(TAG, "=== Starting model load on thread: " + Thread.currentThread().getName() + " ===");
            State state = threadLocalState.get();
            Log.d(TAG, "Initial state: " + state);
            
            if (state instanceof IdleState) {
                Log.d(TAG, "Loading model from: " + pathToModel);
                long model = loadModel(pathToModel);
                if (model == 0L) {
                    Log.e(TAG, "load_model() failed");
                    throw new IllegalStateException("load_model() failed");
                }
                Log.d(TAG, "Model loaded, handle: " + model);

                long context = newContext(model);
                if (context == 0L) {
                    Log.e(TAG, "new_context() failed");
                    throw new IllegalStateException("new_context() failed");
                }
                Log.d(TAG, "Context created, handle: " + context);

                long batch = newBatch(512, 0, 1);
                if (batch == 0L) {
                    Log.e(TAG, "new_batch() failed");
                    throw new IllegalStateException("new_batch() failed");
                }
                Log.d(TAG, "Batch created, handle: " + batch);

                long sampler = newSampler();
                if (sampler == 0L) {
                    Log.e(TAG, "new_sampler() failed");
                    throw new IllegalStateException("new_sampler() failed");
                }
                Log.d(TAG, "Sampler created, handle: " + sampler);

                LoadedState loadedState = new LoadedState(model, context, batch, sampler);
                threadLocalState.set(loadedState);
                Log.i(TAG, "=== Model loaded successfully: " + pathToModel + " ===");
                Log.d(TAG, "Final state set to: " + loadedState);
                Log.d(TAG, "State verification: " + threadLocalState.get());
            } else {
                throw new IllegalStateException("Model already loaded");
            }
        }, runLoop);
    }

    public void send(String message, boolean formatChat, Consumer<String> onToken) {
        Log.d(TAG, "=== LLamaAndroid.send() called ===");
        Log.d(TAG, "Message length: " + message.length());
        Log.d(TAG, "Format as chat: " + formatChat);
        Log.d(TAG, "Max length (nlen): " + nlen);
        Log.d(TAG, "Current thread: " + Thread.currentThread().getName());
        
        runLoop.submit(() -> {
            long startTime = System.currentTimeMillis();
            Log.d(TAG, "=== Running in llama runLoop thread ===");
            Log.d(TAG, "RunLoop thread: " + Thread.currentThread().getName());
            Log.d(TAG, "Start time: " + startTime);
            
            State state = threadLocalState.get();
            Log.d(TAG, "Current state: " + state);
            
            if (state instanceof LoadedState) {
                LoadedState loadedState = (LoadedState) state;
                Log.d(TAG, "Model loaded, starting completion...");
                
                try {
                    long initStartTime = System.currentTimeMillis();
                    Log.d(TAG, "Calling completionInit...");
                    IntVar ncur = new IntVar(completionInit(loadedState.context, loadedState.batch, message, formatChat, nlen));
                    long initDuration = System.currentTimeMillis() - initStartTime;
                    Log.d(TAG, "completionInit completed in " + initDuration + "ms, ncur: " + ncur.getValue());

                    int tokenCount = 0;
                    long lastTokenTime = System.currentTimeMillis();
                    
                    while (ncur.getValue() <= nlen) {
                        long loopStartTime = System.currentTimeMillis();
                        Log.d(TAG, "Completion loop iteration " + tokenCount + ", ncur: " + ncur.getValue() + "/" + nlen);
                        
                        String str = completionLoop(loadedState.context, loadedState.batch, loadedState.sampler, nlen, ncur);
                        long loopDuration = System.currentTimeMillis() - loopStartTime;
                        
                        if (str == null) {
                            Log.d(TAG, "completionLoop returned null, ending generation after " + loopDuration + "ms");
                            break;
                        }
                        
                        tokenCount++;
                        long currentTime = System.currentTimeMillis();
                        long timeSinceLastToken = currentTime - lastTokenTime;
                        lastTokenTime = currentTime;
                        
                        Log.d(TAG, "Token " + tokenCount + " generated in " + loopDuration + "ms (+" + timeSinceLastToken + "ms since last): '" + str + "'");
                        
                        if (onToken != null) {
                            onToken.accept(str);
                        }
                        
                        // Add a small yield to prevent blocking
                        if (tokenCount % 10 == 0) {
                            Thread.yield();
                        }
                    }
                    
                    long kvClearStart = System.currentTimeMillis();
                    Log.d(TAG, "Clearing KV cache...");
                    kvCacheClear(loadedState.context);
                    long kvClearDuration = System.currentTimeMillis() - kvClearStart;
                    
                    long totalDuration = System.currentTimeMillis() - startTime;
                    Log.d(TAG, "=== Inference Complete ===");
                    Log.d(TAG, "Total tokens generated: " + tokenCount);
                    Log.d(TAG, "Total time: " + totalDuration + "ms");
                    Log.d(TAG, "KV cache clear time: " + kvClearDuration + "ms");
                    Log.d(TAG, "Average time per token: " + (tokenCount > 0 ? totalDuration / tokenCount : 0) + "ms");
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error during inference: " + e.getMessage(), e);
                    throw e;
                }
            } else {
                Log.e(TAG, "Cannot send - model not loaded. Current state: " + state);
                throw new IllegalStateException("Model not loaded");
            }
        });
    }

    public CompletableFuture<Void> unload() {
        return CompletableFuture.runAsync(() -> {
            State state = threadLocalState.get();
            if (state instanceof LoadedState) {
                LoadedState loadedState = (LoadedState) state;
                freeContext(loadedState.context);
                freeModel(loadedState.model);
                freeBatch(loadedState.batch);
                freeSampler(loadedState.sampler);
                threadLocalState.set(new IdleState());
            }
        }, runLoop);
    }

    // Inner classes
    public static class IntVar {
        private volatile int value;

        public IntVar(int value) {
            this.value = value;
        }

        public synchronized int getValue() {
            return value;
        }

        public synchronized void inc() {
            value += 1;
        }
    }

    private interface State {}

    private static class IdleState implements State {
        @Override
        public String toString() {
            return "IdleState";
        }
    }

    private static class LoadedState implements State {
        public final long model;
        public final long context;
        public final long batch;
        public final long sampler;

        public LoadedState(long model, long context, long batch, long sampler) {
            this.model = model;
            this.context = context;
            this.batch = batch;
            this.sampler = sampler;
        }

        @Override
        public String toString() {
            return "LoadedState{model=" + model + ", context=" + context + ", batch=" + batch + ", sampler=" + sampler + "}";
        }
    }
}