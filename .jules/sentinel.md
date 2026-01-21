# Sentinel Journal

## 2024-05-23 - Secure Redirect Handling in HttpURLConnection
**Vulnerability:** Potential Open Redirect and Downgrade Attack in `HuggingFaceDownloader.java`.
**Learning:** Manual redirect handling in `HttpURLConnection` can bypass protocol security checks (HTTPS -> HTTP) and allow redirection to malicious sites if not validated. The original code blindly followed `Location` headers.
**Prevention:** Always validate the `Location` header in manual redirect loops. Enforce HTTPS. Limit redirect count.
