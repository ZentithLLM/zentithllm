package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import androidx.startup.Initializer;
import androidx.tracing.Trace;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class AppStartupInitializer implements Initializer<AppStartupInitializer> {

    private static final ExecutorService backgroundExecutor = createOptimizedExecutor();
    private static final ExecutorService ioExecutor = createIOExecutor();
    private static volatile boolean isInitialized = false;
    private static final Object initLock = new Object();
    
    // Create optimized thread pools for different types of work
    private static ExecutorService createOptimizedExecutor() {
        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger threadCount = new AtomicInteger(1);
            
            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r, "AppStartup-" + threadCount.getAndIncrement());
                thread.setPriority(Thread.NORM_PRIORITY - 1); // Lower priority for startup tasks
                thread.setDaemon(true);
                return thread;
            }
        };
        
        // Use fixed thread pool to prevent excessive thread creation
        return Executors.newFixedThreadPool(
            Math.min(4, Runtime.getRuntime().availableProcessors()), 
            threadFactory
        );
    }
    
    private static ExecutorService createIOExecutor() {
        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger threadCount = new AtomicInteger(1);
            
            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r, "AppStartup-IO-" + threadCount.getAndIncrement());
                thread.setPriority(Thread.NORM_PRIORITY - 2);
                thread.setDaemon(true);
                return thread;
            }
        };
        
        return Executors.newFixedThreadPool(2, threadFactory);
    }

    @Override
    public AppStartupInitializer create(Context context) {
        Trace.beginSection("AppStartupInitializer.create");
        
        try {
            synchronized (initLock) {
                if (isInitialized) {
                    return this;
                }
                
                // Perform critical startup tasks immediately
                initializeCriticalComponents(context);
                
                // Defer non-critical initialization to background
                deferNonCriticalInitialization(context);
                
                isInitialized = true;
            }
        } finally {
            Trace.endSection();
        }
        
        return this;
    }
    
    private void initializeCriticalComponents(Context context) {
        Trace.beginSection("initializeCriticalComponents");
        
        try {
            // Only initialize absolutely critical components synchronously
            AppLogger.getInstance().init(context);
            AppLogger.getInstance().log("AppStartupInitializer: Critical components initialized");
            
            // Pre-create directories if they don't exist (fast operation)
            try {
                java.io.File llmsDir = new java.io.File(context.getFilesDir(), "llms");
                if (!llmsDir.exists()) {
                    llmsDir.mkdirs();
                }
            } catch (Exception e) {
                AppLogger.getInstance().log("Models directory creation warning: " + e.getMessage());
            }
        } finally {
            Trace.endSection();
        }
    }
    
    private void deferNonCriticalInitialization(Context context) {
        // Move non-critical initialization to background threads
        backgroundExecutor.submit(() -> {
            Trace.beginSection("backgroundInitialization");
            
            try {
                // Pre-warm Firebase (non-blocking)
                try {
                    com.google.firebase.FirebaseApp.initializeApp(context);
                    AppLogger.getInstance().log("Firebase pre-warmed successfully");
                } catch (Exception e) {
                    AppLogger.getInstance().log("Firebase pre-warm warning: " + e.getMessage());
                }
                
                // Pre-warm other services that don't block startup
                preWarmServices(context);
                
            } finally {
                Trace.endSection();
            }
        });
        
        // Defer heavy I/O operations to dedicated I/O executor
        ioExecutor.submit(() -> {
            Trace.beginSection("ioInitialization");
            
            try {
                // Pre-scan for available models (I/O intensive)
                preloadModelCache(context);
            } finally {
                Trace.endSection();
            }
        });
    }
    
    private void preWarmServices(Context context) {
        try {
            // Pre-initialize shared preferences (commonly used)
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            context.getSharedPreferences("default_model", Context.MODE_PRIVATE);
            
            AppLogger.getInstance().log("Services pre-warmed successfully");
        } catch (Exception e) {
            AppLogger.getInstance().log("Service pre-warm warning: " + e.getMessage());
        }
    }
    
    private void preloadModelCache(Context context) {
        try {
            java.io.File llmsDir = new java.io.File(context.getFilesDir(), "llms");
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                // Cache available models for faster access later
                java.io.File[] modelDirs = llmsDir.listFiles(java.io.File::isDirectory);
                if (modelDirs != null && modelDirs.length > 0) {
                    AppLogger.getInstance().log("Found " + modelDirs.length + " model directories");
                }
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Model cache preload warning: " + e.getMessage());
        }
    }

    @Override
    public List<Class<? extends Initializer<?>>> dependencies() {
        return Collections.emptyList();
    }

    public static ExecutorService getBackgroundExecutor() {
        return backgroundExecutor;
    }
    
    public static ExecutorService getIOExecutor() {
        return ioExecutor;
    }
    
    public static boolean isInitialized() {
        return isInitialized;
    }
    
    // Shutdown method for proper cleanup
    public static void shutdown() {
        if (backgroundExecutor != null && !backgroundExecutor.isShutdown()) {
            backgroundExecutor.shutdown();
        }
        if (ioExecutor != null && !ioExecutor.isShutdown()) {
            ioExecutor.shutdown();
        }
    }
}