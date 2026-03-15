#!/bin/bash
sed -i 's/HFModelScraper(this).scrapeAllModels/HFModelScraper.scrapeAllModels(this)/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i 's/HFModelScraper(this).uploadToFirestore/HFModelScraper.uploadToFirestore(this)/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i 's/object : HFModelScraper.LogCallback/object : HFModelScraper.ScrapeCallback/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
