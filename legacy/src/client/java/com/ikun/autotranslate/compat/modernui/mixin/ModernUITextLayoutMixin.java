package com.ikun.autotranslate.compat.modernui.mixin;

import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Optional ModernUI bridge. ModernUI's text engine replaces vanilla Font text
 * preparation, so translation is applied before its layout lookup instead.
 * The style argument is deliberately captured through a full descriptor so
 * only ModernUI's own lookup methods are targeted.
 */
@Mixin(targets = "icyllis.modernui.mc.text.TextLayoutEngine")
public abstract class ModernUITextLayoutMixin {
    @ModifyVariable(
            method = "lookupVanillaLayout(Ljava/lang/String;Lnet/minecraft/network/chat/Style;I)Licyllis/modernui/mc/text/TextLayout;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String autotranslate$translateModernUiString(String original) {
        return TextTranslation.plain(original);
    }

    @ModifyVariable(
            method = "lookupFormattedLayout(Lnet/minecraft/network/chat/FormattedText;Lnet/minecraft/network/chat/Style;I)Licyllis/modernui/mc/text/TextLayout;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private FormattedText autotranslate$translateModernUiFormattedText(FormattedText original) {
        return TextTranslation.formatted(original);
    }

    @ModifyVariable(
            method = "lookupFormattedLayout(Lnet/minecraft/util/FormattedCharSequence;I)Licyllis/modernui/mc/text/TextLayout;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private FormattedCharSequence autotranslate$translateModernUiSequence(FormattedCharSequence original) {
        return TextTranslation.sequence(original);
    }
}
