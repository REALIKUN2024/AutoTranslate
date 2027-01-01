package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Objects;

@Mixin(Font.class)
public abstract class FontDrawMixin {
    @Inject(method = "wordWrapHeight(Ljava/lang/String;I)I", at = @At("HEAD"), cancellable = true)
    private void autotranslate$wordWrapHeightString(String text, int maxWidth, CallbackInfoReturnable<Integer> cir) {
        String translated = TextTranslation.plain(text);
        if (!Objects.equals(translated, text)) {
            cir.setReturnValue(9 * ((Font) (Object) this).getSplitter().splitLines(translated, maxWidth, Style.EMPTY).size());
        }
    }

    @ModifyVariable(
            method = "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private String autotranslate$translateDrawString(String original) {
        return TextTranslation.plain(original);
    }

    @ModifyVariable(
            method = "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private FormattedCharSequence autotranslate$translateDrawSequence(FormattedCharSequence original) {
        return TextTranslation.sequence(original);
    }
}
