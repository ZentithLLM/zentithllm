## 2024-05-23 - Sensitive Data Leakage in LLM Token Generation
**Vulnerability:** The application was logging every generated token from the LLM to the Android system logs (`Log.d`). This exposes the user's private conversation content to anyone with physical access to the device or malicious apps with log reading permissions (on older Android versions or rooted devices).
**Learning:** Debug logs often get left in production code if not carefully stripped or wrapped. Real-time generation callbacks are high-frequency events where "debug" logging can dump massive amounts of sensitive data.
**Prevention:**
1. Never log sensitive user content (PII, AI conversations) even in debug mode if possible.
2. Wrap all debug logs in `if (BuildConfig.DEBUG) { ... }` blocks.
3. Use ProGuard/R8 to strip `Log.d` calls in release builds.
