package in.nishantapps.zentithllmai.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.AppLogger;

public class LogsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_logs);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        TextView logTextView = findViewById(R.id.logsTextView);
        Button clearBtn = findViewById(R.id.clearLogsButton);

        StringBuilder sb = new StringBuilder();
        for (String log : AppLogger.getInstance().getLogs()) {
            sb.append(log).append("\n");
        }

        logTextView.setText(sb.toString());
        logTextView.setMovementMethod(new android.text.method.ScrollingMovementMethod());

        clearBtn.setOnClickListener(v -> {
            AppLogger.getInstance().clearLogs();
            logTextView.setText("");
        });
    }
}