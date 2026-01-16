## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-23 - Interactive Element Accessibility
**Learning:** Interactive `ImageView`s often miss standard touch feedback and focus states, making them difficult to use for keyboard/switch users and providing poor tactile feedback.
**Action:** Standardize all icon-only buttons to use `android:background="?android:attr/selectableItemBackgroundBorderless"`, `android:focusable="true"`, and `android:clickable="true"` alongside `android:contentDescription`.

## 2024-05-23 - CardView Accessibility and Polish
**Learning:** `CardView` elements used as buttons often lack ripple effects and focus states because standard `android:background` doesn't work over the card background.
**Action:** Use `android:foreground="?android:attr/selectableItemBackground"` on `CardView` (API 23+) to render ripple effects over the card content, and ensure `focusable="true"` and `clickable="true"` are set.
