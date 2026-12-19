package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TextTranslation;
import com.ikun.autotranslate.client.TranslationGuard;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * In 26.x signs are rendered via a deferred submit pipeline. Guard the whole
 * sign-text submission, and remember the exact wrapped lines so glyph
 * preparation after this method returns also keeps player-authored sign text
 * verbatim.
 */
@Mixin(AbstractSignRenderer.class)
public abstract class SignRendererMixin {
    @Unique
    private static final java.lang.reflect.Field AUTOTRANSLATE$RENDER_MESSAGES = autotranslate$renderMessagesField();
    @Unique
    private static final Map<SignText, Long> AUTOTRANSLATE$SIGN_GENERATIONS = new WeakHashMap<>();

    @Shadow
    @Final
    private Font font;

    @Inject(
            method = "submitSignText(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/level/block/entity/SignText;)V",
            at = @At("HEAD"))
    private void autotranslate$beforeSubmitSignText(SignRenderState state, PoseStack poseStack,
                                                     SubmitNodeCollector collector, SignText signText, CallbackInfo ci) {
        autotranslate$invalidateCachedMessages(signText);
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreSigns());
        try {
            FormattedCharSequence[] lines = signText.getRenderMessages(state.isTextFilteringEnabled,
                    (Component input) -> {
                        List<FormattedCharSequence> split = this.font.split(input, state.maxTextLineWidth);
                        return split.isEmpty() ? FormattedCharSequence.EMPTY : split.get(0);
                    });
            for (FormattedCharSequence line : lines) {
                if (line != null) {
                    if (ClientTranslationRuntime.shouldIgnoreSigns()) {
                        TextTranslation.rememberIgnoredSignSequence(line);
                    }
                    ClientTranslationRuntime.rememberSignLine(TextTranslation.plainText(line));
                }
            }
        } catch (RuntimeException | Error exception) {
            TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreSigns());
            throw exception;
        }
    }

    @Inject(
            method = "submitSignText(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/level/block/entity/SignText;)V",
            at = @At("RETURN"))
    private void autotranslate$afterSubmitSignText(SignRenderState state, PoseStack poseStack,
                                                    SubmitNodeCollector collector, SignText signText, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }

    @Unique
    private static java.lang.reflect.Field autotranslate$renderMessagesField() {
        try {
            java.lang.reflect.Field field = SignText.class.getDeclaredField("renderMessages");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @Unique
    private static void autotranslate$invalidateCachedMessages(SignText signText) {
        long generation = ClientTranslationRuntime.stateGeneration();
        Long previous = AUTOTRANSLATE$SIGN_GENERATIONS.put(signText, generation);
        if (previous != null && previous == generation) {
            return;
        }
        try {
            AUTOTRANSLATE$RENDER_MESSAGES.set(signText, null);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
