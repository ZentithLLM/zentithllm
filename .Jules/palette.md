## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-24 - Hidden Interactive Elements
**Learning:** Elements that are initially `gone` or `invisible` (like context-dependent buttons) are often overlooked for accessibility. Developers might assume they don't need descriptions because they aren't visible, but when they *do* appear, they become accessibility black holes if not properly attributed.
**Action:** Always verify accessibility attributes (contentDescription, focusable, clickable) on ALL interactive elements, regardless of their initial visibility state.
