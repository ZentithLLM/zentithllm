#!/bin/bash
sed -i 's/android.R.drawable.ic_menu_offline/android.R.drawable.ic_menu_compass/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/OnBoardingActivity.kt
sed -i 's/HFModelScraper(this).scrapeAllModels { logMsg ->/HFModelScraper(this).scrapeAllModels(object : HFModelScraper.LogCallback { override fun onLog(msg: String) { appendLog(msg) } })/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i 's/HFModelScraper(this).uploadToFirestore { logMsg ->/HFModelScraper(this).uploadToFirestore(object : HFModelScraper.LogCallback { override fun onLog(msg: String) { appendLog(msg) } })/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i '/appendLog(logMsg)/d' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
