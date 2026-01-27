## 2025-05-15 - Insecure Redirect Handling in HttpURLConnection
**Vulnerability:** Found manual redirect handling in `HuggingFaceDownloader` that blindly followed `Location` headers without validation. This could allow SSRF or access to local files if the server redirects to `file://` or internal IPs.
**Learning:** `HttpURLConnection` auto-follows redirects for same-protocol, but manual handling is often added for cross-protocol (http->https). This manual handling is a common place for security gaps.
**Prevention:** Always validate `url.getProtocol()` (and ideally host) when handling redirects manually. Use a centralized validator like `SecurityUtils.validateRedirectUrl`.
