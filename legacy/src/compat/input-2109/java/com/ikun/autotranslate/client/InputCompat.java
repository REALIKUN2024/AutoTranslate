package com.ikun.autotranslate.client;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.FormattedCharSequence;

import java.util.function.BiFunction;

final class InputCompat {
    static void format(EditBox box, BiFunction<String, Integer, FormattedCharSequence> formatter) {
        box.addFormatter(formatter::apply);
    }

    static String profileName(PlayerInfo info) {
        return info.getProfile().name();
    }
}
