#!/bin/bash
git restore NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt

cat << 'INNER_EOF' > NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
package `in`.nishantapps.nexusllm.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.nishantapps.nexusllm.utils.HFModelScraper

class LoggingActivity : ComponentActivity() {
    private val TAG = "LoggingActivity"
    private var isScraping = false

    private val logsState = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LoggingScreen(
                logs = logsState.value,
                onStartScrape = { startScraping() },
                onClearLogs = { clearLogs() },
                onUploadFirestore = { uploadToFirestore() }
            )
        }

        appendLog("LoggingActivity initialized")
    }

    private fun appendLog(message: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val newLog = "[$time] $message\n"
        runOnUiThread {
            logsState.value = logsState.value + newLog
        }
        Log.d(TAG, message)
    }

    private fun startScraping() {
        if (isScraping) {
            Toast.makeText(this, "Scraping already in progress", Toast.LENGTH_SHORT).show()
            return
        }

        isScraping = true
        appendLog("Starting HuggingFace model scrape...")

        Thread {
            try {
                HFModelScraper(this).scrapeAllModels(object : HFModelScraper.LogCallback {
                    override fun onLog(msg: String) {
                        appendLog(msg)
                    }
                })
                appendLog("Scraping completed successfully")
            } catch (e: Exception) {
                appendLog("Error during scraping: " + e.message)
                Log.e(TAG, "Scrape failed", e)
            } finally {
                isScraping = false
                runOnUiThread {
                    Toast.makeText(this@LoggingActivity, "Scraping Finished", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun uploadToFirestore() {
        appendLog("Preparing to upload models to Firestore...")
        Thread {
            try {
                HFModelScraper(this).uploadToFirestore(object : HFModelScraper.LogCallback {
                    override fun onLog(msg: String) {
                        appendLog(msg)
                    }
                })
                appendLog("Firestore upload completed")
            } catch (e: Exception) {
                appendLog("Error during upload: " + e.message)
                Log.e(TAG, "Upload failed", e)
            }
        }.start()
    }

    private fun clearLogs() {
        logsState.value = ""
        appendLog("Logs cleared")
    }
}

@Composable
fun LoggingScreen(
    logs: String,
    onStartScrape: () -> Unit,
    onClearLogs: () -> Unit,
    onUploadFirestore: () -> Unit
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(logs) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E))
            .systemBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Activity Logs & Operations",
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            color = Color.Black,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = logs,
                color = Color(0xFF00FF00),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(8.dp)
                    .verticalScroll(scrollState)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = onStartScrape,
                modifier = Modifier.weight(1f).padding(end = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EE))
            ) {
                Text("Start Scrape", fontSize = 12.sp)
            }

            Button(
                onClick = onClearLogs,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03DAC5))
            ) {
                Text("Clear Logs", fontSize = 12.sp)
            }

            Button(
                onClick = onUploadFirestore,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB00020))
            ) {
                Text("Upload DB", fontSize = 12.sp, color = Color.White)
            }
        }
    }
}
INNER_EOF
