## 2024-05-23 - [Accessibility Labels for Icon Buttons]
**Learning:** Found several interactive `ImageView` elements (model selector, audio controls, image preview) missing `contentDescription`, making them inaccessible to screen readers.
**Action:** Always check `ImageView`s used as buttons for `contentDescription`. Reused existing strings where possible (e.g., `remove_audio`, `model_selector`) and added `preview_image` for clarity.
