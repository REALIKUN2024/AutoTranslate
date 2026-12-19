package com.ikun.autotranslate.mixin;

import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.TranslationGuard;
import com.ikun.autotranslate.translation.PlayerContentRegistry;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.Optional;

/** Scopes custom item-name exclusion to the actual tooltip draw call (26.4 signatures). */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsTooltipMixin {
    @Unique
    private boolean autotranslate$suppressCustomItemTooltip;
    @Unique
    private static final java.lang.reflect.Field AUTOTRANSLATE$MODERNUI_STACK = autotranslate$modernUiStackField();

    @Unique
    private static java.lang.reflect.Field autotranslate$modernUiStackField() {
        try {
            java.lang.reflect.Field field = GuiGraphicsExtractor.class.getDeclaredField("modernUI_MC$tooltipStack");
            field.setAccessible(true);
            return field;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Unique
    private ItemStack autotranslate$modernUiTooltipStack() {
        if (AUTOTRANSLATE$MODERNUI_STACK == null) {
            return null;
        }
        try {
            Object value = AUTOTRANSLATE$MODERNUI_STACK.get(this);
            return value instanceof ItemStack stack ? stack : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @WrapMethod(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V")
    private void autotranslate$rememberCustomItemTooltip(Font font, ItemStack stack, int x, int y,
                                                          Operation<Void> original) {
        this.autotranslate$suppressCustomItemTooltip = autotranslate$isPlayerCustomItem(stack);
        original.call(font, stack, x, y);
    }

    @WrapMethod(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V")
    private void autotranslate$rememberModernUiTooltip(Font font, List<Component> lines,
                                                       Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> image,
                                                       int x, int y, Identifier style, Operation<Void> original) {
        ItemStack stack = this.autotranslate$modernUiTooltipStack();
        if (stack != null && !stack.isEmpty()) {
            this.autotranslate$suppressCustomItemTooltip = autotranslate$isPlayerCustomItem(stack);
        }
        original.call(font, lines, image, x, y, style);
    }

    @WrapMethod(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V")
    private void autotranslate$rememberCustomItemTooltipPositioned(Font font, ItemStack stack,
                                                                     ClientTooltipPositioner positioner, int x, int y,
                                                                     Operation<Void> original) {
        this.autotranslate$suppressCustomItemTooltip = autotranslate$isPlayerCustomItem(stack);
        original.call(font, stack, positioner, x, y);
    }

    @WrapMethod(method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V")
    private void autotranslate$guardCustomItemTooltip(Font font, List<ClientTooltipComponent> components,
                                                       int x, int y, ClientTooltipPositioner positioner,
                                                       Identifier style, int extra, Operation<Void> original) {
        boolean suppress = this.autotranslate$suppressCustomItemTooltip;
        this.autotranslate$suppressCustomItemTooltip = false;
        TranslationGuard.enterIf(suppress);
        try {
            original.call(font, components, x, y, positioner, style, extra);
        } finally {
            TranslationGuard.exitIf(suppress);
        }
    }

    @Unique
    private static boolean autotranslate$isPlayerCustomItem(ItemStack stack) {
        if (stack == null || !ClientTranslationRuntime.shouldIgnoreCustomItemText()) {
            return false;
        }
        Component custom = stack.getCustomName();
        return custom != null && PlayerContentRegistry.isCustomItemText(custom.getString());
    }
}
