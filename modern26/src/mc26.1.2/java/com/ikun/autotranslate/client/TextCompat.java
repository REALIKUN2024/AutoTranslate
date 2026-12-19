package com.ikun.autotranslate.client;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.function.BiConsumer;

/** FormattedText visitor API before the 26.4 iteration-limit change. */
final class TextCompat {
    private TextCompat() {
    }

    static void visit(FormattedText source, BiConsumer<Style, String> consumer) {
        source.visit((style, text) -> {
            consumer.accept(style, text);
            return Optional.empty();
        }, Style.EMPTY);
    }
}
