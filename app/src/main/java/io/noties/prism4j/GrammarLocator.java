package io.noties.prism4j;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Set;

public interface GrammarLocator {
    @Nullable
    Prism4j.Grammar grammar(@NonNull Prism4j prism4j, @NonNull String language);
    @NonNull
    Set<String> languages();
}
