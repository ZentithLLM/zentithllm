## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-24 - Hidden Interactive Elements
**Learning:** Interactive elements that are initially hidden (like `choose_image` with `visibility="invisible"`) are often overlooked for accessibility attributes. When they become visible, they lack focus states and content descriptions, creating a trap for screen reader users.
**Action:** Ensure all interactive elements, even those initially hidden, have `contentDescription`, `focusable`, `clickable`, and touch feedback attributes defined in the layout.
