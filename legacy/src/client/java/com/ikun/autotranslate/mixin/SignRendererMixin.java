package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sign text is entered by players, including the live preview while editing.
 */
@Mixin(SignRenderer.class)
public abstract class SignRendererMixin {
    @Inject(
            method = "renderSignText(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/SignText;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIIZ)V",
            at = @At("HEAD"))
    private void autotranslate$suppressBeforeSignText(BlockPos pos, SignText text, PoseStack poseStack,
                                                       MultiBufferSource bufferSource, int packedLight, int lineHeight,
                                                       int maxWidth, boolean isFrontText, CallbackInfo ci) {
        TranslationGuard.enterIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }

    @Inject(
            method = "renderSignText(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/SignText;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIIZ)V",
            at = @At("RETURN"))
    private void autotranslate$suppressAfterSignText(BlockPos pos, SignText text, PoseStack poseStack,
                                                     MultiBufferSource bufferSource, int packedLight, int lineHeight,
                                                     int maxWidth, boolean isFrontText, CallbackInfo ci) {
        TranslationGuard.exitIf(ClientTranslationRuntime.shouldIgnoreSigns());
    }
}
