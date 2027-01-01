package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.ScreenCompat;
import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.translation.PlayerContentRegistry;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Keeps the selected-item HUD name verbatim when it is a player-anvil custom name. */
@Mixin(targets = ScreenCompat.HUD_CLASS)
public abstract class HudMixin {
    @Shadow
    private ItemStack lastToolHighlight;

    @WrapMethod(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V")
    private void autotranslate$suppressCustomItemName(GuiGraphicsExtractor graphics, int offset, Operation<Void> original) {
        ItemStack stack = this.lastToolHighlight;
        boolean suppress = false;
        if (stack != null && ClientTranslationRuntime.shouldIgnoreCustomItemText()) {
            net.minecraft.network.chat.Component custom = stack.getCustomName();
            suppress = custom != null && PlayerContentRegistry.isCustomItemText(custom.getString());
        }
        TranslationGuard.enterIf(suppress);
        try {
            original.call(graphics, offset);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }
}
