package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TextTranslation;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Objects;

/**
 * Minecraft 26.1.2 still has the drawInBatch family, while some extracted text
 * paths already go through prepareText. Hook both so GUI and world text are
 * translated in this transitional release; 26.2+ uses FontMixin from
 * client-font-new instead.
 */
@Mixin(Font.class)
public abstract class FontMixin {
    @Shadow
    public abstract StringSplitter getSplitter();

    @Inject(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), cancellable = true)
    private void autotranslate$widthString(String text, CallbackInfoReturnable<Integer> cir) {
        String translated = TextTranslation.plain(text);
        if (!Objects.equals(translated, text)) {
            cir.setReturnValue(Mth.ceil(this.getSplitter().stringWidth(translated)));
        }
    }

    @Inject(method = "width(Lnet/minecraft/network/chat/FormattedText;)I", at = @At("HEAD"), cancellable = true)
    private void autotranslate$widthFormattedText(FormattedText text, CallbackInfoReturnable<Integer> cir) {
        FormattedText translated = TextTranslation.formatted(text);
        if (translated != text) {
            cir.setReturnValue(Mth.ceil(this.getSplitter().stringWidth(translated)));
        }
    }

    @Inject(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I", at = @At("HEAD"), cancellable = true)
    private void autotranslate$widthSequence(FormattedCharSequence text, CallbackInfoReturnable<Integer> cir) {
        FormattedCharSequence translated = TextTranslation.sequence(text);
        if (translated != text) {
            cir.setReturnValue(Mth.ceil(this.getSplitter().stringWidth(translated)));
        }
    }

    @Inject(method = "split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void autotranslate$split(FormattedText text, int maxWidth, CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
        FormattedText translated = TextTranslation.formatted(text);
        if (translated != text) {
            cir.setReturnValue(Language.getInstance().getVisualOrder(
                    this.getSplitter().splitLines(translated, maxWidth, Style.EMPTY)));
        }
    }

    @Inject(method = "wordWrapHeight(Lnet/minecraft/network/chat/FormattedText;I)I", at = @At("HEAD"), cancellable = true)
    private void autotranslate$wordWrapHeightFormatted(FormattedText text, int maxWidth, CallbackInfoReturnable<Integer> cir) {
        FormattedText translated = TextTranslation.formatted(text);
        if (translated != text) {
            cir.setReturnValue(9 * this.getSplitter().splitLines(translated, maxWidth, Style.EMPTY).size());
        }
    }

    @Inject(method = "substrByWidth(Lnet/minecraft/network/chat/FormattedText;I)Lnet/minecraft/network/chat/FormattedText;", at = @At("HEAD"), cancellable = true)
    private void autotranslate$substrByWidth(FormattedText text, int maxWidth, CallbackInfoReturnable<FormattedText> cir) {
        FormattedText translated = TextTranslation.formatted(text);
        if (translated != text) {
            cir.setReturnValue(this.getSplitter().headByWidth(translated, maxWidth, Style.EMPTY));
        }
    }

    @Inject(method = "plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void autotranslate$plainSubstrByWidth(String text, int maxWidth, CallbackInfoReturnable<String> cir) {
        String translated = TextTranslation.plain(text);
        if (!Objects.equals(translated, text)) {
            cir.setReturnValue(this.getSplitter().plainHeadByWidth(translated, maxWidth, Style.EMPTY));
        }
    }

    @Inject(method = "plainSubstrByWidth(Ljava/lang/String;IZ)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void autotranslate$plainSubstrByWidthFromEnd(String text, int maxWidth, boolean fromEnd, CallbackInfoReturnable<String> cir) {
        String translated = TextTranslation.plain(text);
        if (!Objects.equals(translated, text)) {
            cir.setReturnValue(fromEnd
                    ? this.getSplitter().plainTailByWidth(translated, maxWidth, Style.EMPTY)
                    : this.getSplitter().plainHeadByWidth(translated, maxWidth, Style.EMPTY));
        }
    }

    @ModifyVariable(
            method = "drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String autotranslate$translateDrawString(String original) {
        return TextTranslation.plain(original);
    }

    @ModifyVariable(
            method = "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private FormattedCharSequence autotranslate$translateDrawSequence(FormattedCharSequence original) {
        return TextTranslation.sequence(original);
    }

    @ModifyVariable(
            method = "drawInBatch8xOutline(Lnet/minecraft/util/FormattedCharSequence;FFIILorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private FormattedCharSequence autotranslate$translateOutline(FormattedCharSequence original) {
        return TextTranslation.sequence(original);
    }

    @ModifyVariable(
            method = "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String autotranslate$translatePreparedString(String original) {
        return TextTranslation.plain(original);
    }

    @ModifyVariable(
            method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private FormattedCharSequence autotranslate$translatePreparedSequence(FormattedCharSequence original) {
        return TextTranslation.sequence(original);
    }
}
