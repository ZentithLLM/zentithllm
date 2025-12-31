## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-24 - Accessibility Fixes for New UI
**Learning:** Inconsistent content descriptions can mislead users (e.g., "Go to Settings" for a menu button).
**Action:** Ensure content descriptions accurately reflect the action performed. Extracted "Chat History" to strings.xml for consistency.
