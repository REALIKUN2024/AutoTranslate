package com.ikun.autotranslate.client;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.function.BiConsumer;

/** 26.4 added bounded iteration and visitWithoutResult to FormattedText. */
final class TextCompat {
    private TextCompat() {
    }

    static void visit(FormattedText source, BiConsumer<Style, String> consumer) {
        source.visitWithoutResult((style, text) -> {
            consumer.accept(style, text);
            return Optional.empty();
        }, Style.EMPTY);
    }
}
