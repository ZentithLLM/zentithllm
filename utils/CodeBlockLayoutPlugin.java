private final Context context;
    private final List<CodeBlockInfo> codeBlocks = new ArrayList<>();
    private boolean isProcessingComplete = false; // Flag to prevent re-processing during updates

    public static CodeBlockLayoutPlugin create(Context context) {
        return new CodeBlockLayoutPlugin(context);
    }

    private CodeBlockLayoutPlugin(Context context) {
        this.context = context;
    }

    @Override
    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
        builder.on(FencedCodeBlock.class, (visitor, fencedCodeBlock) -> {
            final String code = fencedCodeBlock.getLiteral();
            final String language = fencedCodeBlock.getInfo();

            if (code != null && !code.trim().isEmpty()) {
                SpannableBuilder spannableBuilder = visitor.builder();

                // Check if this code block already exists to prevent duplicates during streaming updates
                int existingIndex = findExistingCodeBlock(code, language);
                int codeBlockId;

                if (existingIndex != -1) {
                    codeBlockId = existingIndex;
                } else {
                    // Store code block info for later use
                    codeBlockId = codeBlocks.size();
                    codeBlocks.add(new CodeBlockInfo(code, language));
                }

                // Use consistent placeholder format to prevent layout shifts
                spannableBuilder.append("\n");
                spannableBuilder.append("🔸 CODE_BLOCK_" + codeBlockId + " 🔸");
                spannableBuilder.append("\n");
            }
        });
    }

    // Helper method to find existing code blocks to prevent duplicates during streaming
    private int findExistingCodeBlock(String code, String language) {
        for (int i = 0; i < codeBlocks.size(); i++) {
            CodeBlockInfo existing = codeBlocks.get(i);
            if (existing.code.equals(code) &&
                ((existing.language == null && language == null) ||
                 (existing.language != null && existing.language.equals(language)))) {
                return i;
            }
        }
        return -1;
    }

    // Method to get all code block placeholders from text and replace them with views
    public void replaceCodeBlockPlaceholders(TextView textView, LinearLayout container) {
        String text = textView.getText().toString();
        Pattern pattern = Pattern.compile("🔸 CODE_BLOCK_(\\d+) 🔸");
        Matcher matcher = pattern.matcher(text);

        // Only process if we have actual code block placeholders and content has changed
        boolean hasCodeBlocks = matcher.find();
        matcher.reset(); // Reset matcher for actual processing

        if (!hasCodeBlocks) {
            // No code blocks, just ensure container only has the text view
            if (container.getChildCount() != 1 || container.getChildAt(0) != textView) {
                container.removeAllViews();
                container.addView(textView);
            }
            return;
        }

        // Check if we need to rebuild the container (avoid unnecessary changes)
        int expectedChildCount = 1; // textView + code blocks
        while (matcher.find()) {
            expectedChildCount++;
        }
        matcher.reset();

        // Only rebuild if the structure has actually changed
        boolean needsRebuild = container.getChildCount() != expectedChildCount;
        if (!needsRebuild) {
            // Verify the structure is correct
            int childIndex = 0;
            if (container.getChildAt(childIndex++) != textView) {
                needsRebuild = true;
            }
        }

        if (needsRebuild) {
            // Clear and rebuild only when necessary
            container.removeAllViews();
            container.addView(textView);

            // Add code block views
            while (matcher.find()) {
                int codeBlockId = Integer.parseInt(matcher.group(1));
                View codeBlockView = createCodeBlockView(codeBlockId);
                if (codeBlockView != null) {
                    container.addView(codeBlockView);
                }
            }
        }

        // Clean up the text by removing placeholders (always do this to keep text clean)
        String cleanedText = text.replaceAll("🔸 CODE_BLOCK_\\d+ 🔸", "");
        if (!cleanedText.equals(textView.getText().toString())) {
            textView.setText(cleanedText);
        }
    }
