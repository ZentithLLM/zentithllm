# Font Selection Feature

## Overview
This feature allows users to browse and select fonts from Google Fonts API directly within the app.

## Implementation Details

### Components Created

1. **Models**
   - `GoogleFont.java` - Model class representing a Google Font with all its properties
   - `FontVariant.java` - Model class representing a font variant (Regular, Bold, Italic, etc.)

2. **Adapters**
   - `FontAdapter.java` - RecyclerView adapter for displaying font families
   - `FontVariantAdapter.java` - RecyclerView adapter for displaying font variants

3. **Activity**
   - `FontSelectionActivity.java` - Main activity that fetches and displays fonts

### Features

- **Google Fonts Integration**: Fetches all available fonts from Google Fonts API
- **Search Functionality**: Real-time search to filter fonts by name
- **Font Preview**: Uses WebView to display a live preview of each font
- **Variant Selection**: Shows all available variants (Regular, Bold, Italic, etc.) for each font
- **Asynchronous Loading**: Uses ExecutorService for network requests to prevent UI blocking
- **Error Handling**: Comprehensive error handling and user feedback via Toast messages
- **Empty State**: Shows helpful message when no fonts match search query
- **Clear Button**: Quick clear button in search bar to reset search

### API Details

**Endpoint**: `https://www.googleapis.com/webfonts/v1/webfonts?key=AIzaSyDELcqGfKH8WAXNN7KbLO1A1uGOhaMVk7M`

**Response Structure**:
```json
{
  "kind": "webfonts#webfontList",
  "items": [
    {
      "family": "Font Family Name",
      "variants": ["regular", "italic", "700", "700italic"],
      "subsets": ["latin", "latin-ext"],
      "version": "v21",
      "lastModified": "2022-09-22",
      "files": {
        "regular": "http://fonts.gstatic.com/s/.../font.ttf",
        "700": "http://fonts.gstatic.com/s/.../font-bold.ttf"
      },
      "category": "sans-serif",
      "kind": "webfonts#webfont",
      "menu": "http://fonts.gstatic.com/s/.../font-menu.ttf"
    }
  ]
}
```

### Layout Structure

```
activity_font_selection.xml
├── MaterialCardView (search_card)
│   ├── ImageView (search_icon)
│   ├── EditText (search_edit_text)
│   └── ImageView (clear_search_button)
├── ProgressBar (progress_bar)
├── TextView (empty_state_text)
└── RecyclerView (fonts_all)
    └── font_item.xml (each font family)
        ├── WebView (preview)
        ├── TextView (font_family_name)
        └── RecyclerView (font_styles)
            └── item_styles.xml (each variant)
                ├── TextView (font_style)
                └── Button (purchase_apply_button)
```

### Usage

1. **Launch Activity**:
   ```java
   Intent intent = new Intent(context, FontSelectionActivity.class);
   startActivity(intent);
   ```

2. **Font Selection Callback**:
   - When a user selects a font variant, `onFontVariantSelected()` is called
   - Font URL is available via `variant.getFontUrl()`
   - You can download and apply the font to your app's UI

### TODO / Future Enhancements

1. **Font Download**: Implement actual font file download from the provided URLs
2. **Local Storage**: Save downloaded fonts to app's local storage
3. **Font Application**: Apply selected fonts to chat interface or other UI elements
4. **Advanced Filters**: Filter fonts by category (serif, sans-serif, display, etc.)
5. **Favorites**: Allow users to mark favorite fonts
6. **Caching**: Cache font list to reduce API calls
7. **Loading States**: Add shimmer effect or skeleton screens while loading
8. **Preview Customization**: Allow users to type custom preview text
9. **Font Size Controls**: Add controls to adjust preview font size
10. **Sort Options**: Add sorting by name, popularity, date added

### Permissions Required

- `INTERNET` - Already declared in AndroidManifest.xml
- `ACCESS_NETWORK_STATE` - Already declared in AndroidManifest.xml

### Dependencies

No additional dependencies required. Uses standard Android components:
- RecyclerView
- WebView
- HttpURLConnection
- ExecutorService
- JSON parsing

### Error Handling

- Network connection failures
- JSON parsing errors
- HTTP response code validation
- ExecutorService lifecycle management
- Thread-safe UI updates via Handler

### Testing

To test the feature:
1. Ensure device/emulator has internet connection
2. Launch FontSelectionActivity
3. Wait for fonts to load
4. Scroll through the list to see font previews
5. Tap "Apply" on any variant to trigger selection callback

### Notes

- The Google Fonts API key is embedded in the code. Consider moving it to a secure configuration.
- WebView preview loads fonts dynamically, which may cause slight delays.
- Font files are hosted on fonts.gstatic.com with HTTP URLs (converted to HTTPS recommended).
- The app uses `usesCleartextTraffic="true"` which allows HTTP connections.
