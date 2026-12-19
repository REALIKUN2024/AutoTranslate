package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records only the final name when the player actually takes the anvil result. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Shadow
    private String itemName;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void autotranslate$rememberTakenItemName(net.minecraft.world.entity.player.Player player,
                                                      net.minecraft.world.item.ItemStack stack,
                                                      CallbackInfo ci) {
        String name = this.itemName;
        if (name != null && !name.isBlank()) {
            ClientTranslationRuntime.rememberCustomItemText(name);
        }
    }
}
