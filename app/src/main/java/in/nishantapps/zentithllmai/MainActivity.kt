package `in`.nishantapps.zentithllmai

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallRequest
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus

class MainActivity : ComponentActivity() {

    private lateinit var splitInstallManager: SplitInstallManager
    private val NEXUS_LLM_MODULE = "NexusLLM"
    private var mySessionId = 0

    // Mutable states for Compose
    private val progressState = mutableStateOf(0f)
    private val progressTextState = mutableStateOf("0 MB / 0 MB")

    private val listener = SplitInstallStateUpdatedListener { state ->
        if (mySessionId == 0 || state.sessionId() == mySessionId) {
            when (state.status()) {
                SplitInstallSessionStatus.DOWNLOADING -> {
                    val totalBytes = state.totalBytesToDownload()
                    val progress = state.bytesDownloaded()

                    Log.i("MainActivity", "Downloading: \${progress}/\${totalBytes}")
                    if (totalBytes > 0) {
                        val p = progress.toFloat() / totalBytes.toFloat()
                        progressState.value = p

                        val progressMb = String.format(java.util.Locale.US, "%.2f MB", progress / (1024.0 * 1024.0))
                        val totalMb = String.format(java.util.Locale.US, "%.2f MB", totalBytes / (1024.0 * 1024.0))
                        progressTextState.value = "\${progressMb} / \${totalMb}"
                    }
                }
                SplitInstallSessionStatus.INSTALLED -> launchChatActivity()
                SplitInstallSessionStatus.FAILED -> {
                    Toast.makeText(this, "Installation Failed: \${state.errorCode()}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        splitInstallManager = SplitInstallManagerFactory.create(this)
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colorResource(id = `in`.nishantapps.zentithllmai.R.color.bg_new)
                ) {
                    MainScreen(
                        progress = progressState.value,
                        progressText = progressTextState.value
                    )
                }
            }
        }

        loadNexusLLMModule()
    }

    override fun onResume() {
        super.onResume()
        splitInstallManager.registerListener(listener)
    }

    override fun onPause() {
        splitInstallManager.unregisterListener(listener)
        super.onPause()
    }

    private fun loadNexusLLMModule() {
        if (splitInstallManager.installedModules.contains(NEXUS_LLM_MODULE)) {
            launchChatActivity()
            return
        }

        val request = SplitInstallRequest.newBuilder()
            .addModule(NEXUS_LLM_MODULE)
            .build()

        splitInstallManager.startInstall(request)
            .addOnSuccessListener { sessionId -> mySessionId = sessionId }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error: \${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun launchChatActivity() {
        val intent = Intent()
        intent.setClassName(packageName, "`in`.nishantapps.nexusllm.activities.ChatActivity")
        startActivity(intent)
        finishAffinity()
    }
}

@Composable
fun MainScreen(progress: Float, progressText: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = `in`.nishantapps.zentithllmai.R.drawable.app_icon),
                contentDescription = "App Icon",
                modifier = Modifier
                    .size(100.dp)
                    .padding(bottom = 16.dp)
            )

            Text(
                text = "ZentithLLM",
                color = colorResource(id = `in`.nishantapps.zentithllmai.R.color.text_color),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "Installing ZentithLLM App",
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )

                Text(
                    text = progressText,
                    fontSize = 14.sp
                )
            }
        }
    }
}
