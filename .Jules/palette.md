## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-24 - Accessibility Labels for New Chat UI
**Learning:** Found copy-paste errors in `contentDescription` (e.g., menu icon labeled as "Go to Settings") and missing labels for secondary actions (image upload).
**Action:** Verify `contentDescription` matches the visual icon and intended action, not just copy from similar elements.
