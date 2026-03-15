#!/bin/bash
sed -i 's/import `in`.nishantapps.nexusllm.adapters.OnboardingItem//g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt
sed -i 's/import `in`.nishantapps.nexusllm.BuildConfig/import `in`.nishantapps.zentithllmai.BuildConfig/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt

cat << 'INNER_EOF' >> NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt

data class OnboardingItem(
    val title: String,
    val description: String,
    val imageResId: Int
)
INNER_EOF

sed -i 's/R.drawable.welcome/android.R.drawable.ic_menu_info_details/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt
sed -i 's/R.drawable.offline/android.R.drawable.ic_menu_offline/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt
sed -i 's/R.drawable.download_model/android.R.drawable.ic_menu_save/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt
sed -i 's/R.color.accent/android.R.color.holo_purple/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt

sed -i 's/HFModelScraper.scrapeAllModels(this)/HFModelScraper(this).scrapeAllModels/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i 's/HFModelScraper.uploadToFirestore(this)/HFModelScraper(this).uploadToFirestore/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
