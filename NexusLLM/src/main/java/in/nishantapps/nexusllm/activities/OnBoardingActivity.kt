package `in`.nishantapps.nexusllm.activities

import android.content.Intent
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.nishantapps.zentithllmai.BuildConfig
import `in`.nishantapps.nexusllm.R
import kotlinx.coroutines.launch


class OnBoardingActivity : ComponentActivity() {
    private var isScrolledToLast = false
    private var tapCount = 0
    private var lastTapTime: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val items = listOf(
            OnboardingItem(
                "Welcome to Zentith",
                "Your personal, secure, and offline AI companion. Ready whenever you are.",
                android.R.drawable.ic_menu_info_details
            ),
            OnboardingItem(
                "100% Offline",
                "No internet? No problem. All processing happens right on your device for ultimate privacy.",
                android.R.drawable.ic_menu_compass
            ),
            OnboardingItem(
                "Download Models",
                "Choose from thousands of open-source models on HuggingFace and download them directly.",
                android.R.drawable.ic_menu_save
            )
        )

        setContent {
            OnboardingScreen(
                items = items,
                onFinish = { completeOnboarding() },
                onSecretGesture = { handleSecretTap() }
            )
        }
    }

    private fun handleSecretTap() {
        if (!BuildConfig.DEBUG) return
        val currentTapTime = System.currentTimeMillis()
        if (currentTapTime - lastTapTime < 500) {
            tapCount++
            if (tapCount == 5) {
                tapCount = 0
                startActivity(Intent(this, LoggingActivity::class.java))
            }
        } else {
            tapCount = 1
        }
        lastTapTime = currentTapTime
    }

    private fun completeOnboarding() {
        val prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        prefs.edit().putBoolean("isFirstLaunch", false).apply()

        // Return result if this was launched for result, otherwise just finish
        setResult(RESULT_OK)
        finish()
    }
}

@Composable
fun OnboardingScreen(
    items: List<OnboardingItem>,
    onFinish: () -> Unit,
    onSecretGesture: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val coroutineScope = rememberCoroutineScope()

    // Theme colors
    val bgColor = Color(0xFF121212)
    val accentColor = colorResource(id = android.R.color.holo_purple)

    Box(modifier = Modifier
        .fillMaxSize()
        .background(bgColor)
        .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Invisible touch area for secret debug gesture
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onSecretGesture() })
                    }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                val item = items[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = item.imageResId),
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(240.dp)
                            .padding(bottom = 32.dp)
                    )

                    Text(
                        text = item.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 16.dp),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = item.description,
                        fontSize = 16.sp,
                        color = Color.LightGray,
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp
                    )
                }
            }

            // Bottom Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(items.size) { iteration ->
                        val isSelected = pagerState.currentPage == iteration
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isSelected) accentColor else Color.DarkGray)
                                .size(if (isSelected) 10.dp else 8.dp)
                        )
                    }
                }

                // Next/Get Started Button
                Button(
                    onClick = {
                        if (pagerState.currentPage < items.size - 1) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onFinish()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(
                        text = if (pagerState.currentPage == items.size - 1) "Get Started" else "Next",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

data class OnboardingItem(
    val title: String,
    val description: String,
    val imageResId: Int
)
