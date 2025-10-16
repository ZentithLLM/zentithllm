package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.util.Log;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class AppLogger {
    private static AppLogger instance;
    private final List<String> logEntries = new ArrayList<>();
    private static final String FILE_NAME = "app_log.txt";
    private Context context;

    private AppLogger() {}

    public static synchronized AppLogger getInstance() {
        if (instance == null) {
            instance = new AppLogger();
        }
        return instance;
    }

    public void init(Context ctx) {
        this.context = ctx.getApplicationContext();
        loadLogsFromFile();
    }

    public void log(String message) {
        String timestamp = "[" + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()) + "] ";
        String logEntry = timestamp + message;
        logEntries.add(logEntry);
        Log.i("AppLogger", logEntry);
        appendLogToFile(logEntry);
    }

    public List<String> getLogs() {
        return new ArrayList<>(logEntries); // Return a copy
    }
    
    public String getAllLogs() {
        StringBuilder sb = new StringBuilder();
        for (String log : logEntries) {
            sb.append(log).append("\n");
        }
        return sb.toString();
    }

    public void clearLogs() {
        logEntries.clear();
        deleteLogFile();
    }

    private void appendLogToFile(String logEntry) {
        if (context == null) return;
        try (FileWriter writer = new FileWriter(new File(context.getFilesDir(), FILE_NAME), true)) {
            writer.append(logEntry).append("\n");
        } catch (IOException e) {
            Log.e("AppLogger", "Error writing to log file", e);
        }
    }

    private void loadLogsFromFile() {
        if (context == null) return;
        File logFile = new File(context.getFilesDir(), FILE_NAME);
        if (!logFile.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(logFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                logEntries.add(line);
            }
        } catch (IOException e) {
            Log.e("AppLogger", "Error reading log file", e);
        }
    }

    private void deleteLogFile() {
        if (context == null) return;
        File logFile = new File(context.getFilesDir(), FILE_NAME);
        if (logFile.exists()) {
            if (!logFile.delete()) {
                Log.e("AppLogger", "Failed to delete log file");
            }
        }
    }
}
