#!/bin/bash
FILE="NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt"

sed -i 's/object : HFModelScraper.ScrapeCallback/object : HFModelScraper.ScraperCallback/g' "$FILE"

# For scrapeAllModels:
sed -i 's/override fun onLog(msg: String) {/override fun onLog(message: String?) { appendLog(message ?: "") }\n                    override fun onProgress(current: Int, total: Int) {}\n                    override fun onComplete(totalModels: Int) {}\n                    override fun onError(errorMessage: String?) { appendLog("Error: " + errorMessage) }/g' "$FILE"

# Fix upload callback
sed -i 's/HFModelScraper.uploadToFirestore(this)(object : HFModelScraper.ScraperCallback {/HFModelScraper.uploadToFirestore(this, object : HFModelScraper.FirestoreCallback { override fun onLog(message: String?) { appendLog(message ?: "") }\n                    override fun onProgress(current: Int, total: Int) {}\n                    override fun onComplete() {}\n                    override fun onError(errorMessage: String?) { appendLog("Error: " + errorMessage) }/g' "$FILE"

sed -i 's/HFModelScraper.scrapeAllModels(this)(object/HFModelScraper(this).scrapeModels(object/g' "$FILE"
sed -i 's/HFModelScraper.uploadToFirestore(this)(object/HFModelScraper(this).uploadToFirestore(object/g' "$FILE"
