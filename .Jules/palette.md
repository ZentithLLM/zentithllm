## 2024-05-23 - Accessibility Fixes for Chat Interface
**Learning:** Found critical action buttons (Send, New Chat, Settings) explicitly hidden from accessibility services (`importantForAccessibility="no"`). This completely blocks screen reader users from using core features.
**Action:** Always check `importantForAccessibility` on interactive elements, especially custom button implementations using `ImageView`. Ensure all interactive elements have valid `contentDescription`.

## 2024-05-23 - Interactive Element Accessibility
**Learning:** Interactive `ImageView`s often miss standard touch feedback and focus states, making them difficult to use for keyboard/switch users and providing poor tactile feedback.
**Action:** Standardize all icon-only buttons to use `android:background="?android:attr/selectableItemBackgroundBorderless"`, `android:focusable="true"`, and `android:clickable="true"` alongside `android:contentDescription`.

## 2024-05-23 - CardView Button Wrappers
**Learning:** Using `CardView` to wrap `ImageView`s for styling (like rounded corners) often traps accessibility focus on the non-interactive child image if the listener is on the parent CardView.
**Action:** Move accessibility attributes (`contentDescription`, `clickable`, `focusable`) to the parent `CardView` that handles the click, and set `importantForAccessibility="no"` on the child `ImageView` to prevent redundancy and confusion.
