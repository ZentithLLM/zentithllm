#!/bin/bash
sed -i 's/scraper.scrapeModels()/scraper.startScraping()/g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
sed -i 's/scraper.uploadModelsToFirestore/HFModelScraper.uploadCollectedModelsToFirestore(this, /g' NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/LoggingActivity.kt
