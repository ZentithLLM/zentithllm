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
            State state = threadLocalState.get();
            if (state instanceof IdleState) {
                long model = loadModel(pathToModel);
                if (model == 0L) {
                    throw new IllegalStateException("load_model() failed");
                }

                long context = newContext(model);
                if (context == 0L) {
                    throw new IllegalStateException("new_context() failed");
                }

                long batch = newBatch(512, 0, 1);
                if (batch == 0L) {
                    throw new IllegalStateException("new_batch() failed");
                }

                long sampler = newSampler();
                if (sampler == 0L) {
                    throw new IllegalStateException("new_sampler() failed");
                }

                Log.i(TAG, "Loaded model " + pathToModel);
                threadLocalState.set(new LoadedState(model, context, batch, sampler));
            } else {
                throw new IllegalStateException("Model already loaded");
            }
        }, runLoop);
    }

    public void send(String message, boolean formatChat, Consumer<String> onToken) {
        runLoop.submit(() -> {
            State state = threadLocalState.get();
            if (state instanceof LoadedState) {
                LoadedState loadedState = (LoadedState) state;
                IntVar ncur = new IntVar(completionInit(loadedState.context, loadedState.batch, message, formatChat, nlen));

                while (ncur.getValue() <= nlen) {
                    String str = completionLoop(loadedState.context, loadedState.batch, loadedState.sampler, nlen, ncur);
                    if (str == null) {
                        break;
                    }
                    onToken.accept(str);
                }
                kvCacheClear(loadedState.context);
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