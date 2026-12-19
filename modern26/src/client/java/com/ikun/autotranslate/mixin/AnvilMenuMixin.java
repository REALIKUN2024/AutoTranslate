package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records names the player types into an anvil as player-authored item text. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Shadow
    private String itemName;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void autotranslate$rememberPlayerItemName(CallbackInfo ci) {
        String name = this.itemName;
        if (name != null && !name.isBlank()) {
            ClientTranslationRuntime.rememberCustomItemText(name);
        }
    }
}
