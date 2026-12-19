package com.ikun.autotranslate.client;

import com.ikun.autotranslate.AutoTranslateMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus adapters that tell the translation layer which chat text was
 * authored by players.
 */
@Mod.EventBusSubscriber(
        modid = AutoTranslateMod.MOD_ID,
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private ClientEvents() {
    }

    /**
     * LOWEST runs after other mods have modified the message, so the recorded
     * text matches what ChatComponent will actually wrap and display.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChatReceived(ClientChatReceivedEvent event) {
        if (event instanceof ClientChatReceivedEvent.Player || !event.isSystem()) {
            ClientTranslationRuntime.rememberPlayerMessage(event.getMessage().getString());
        } else {
            ClientTranslationRuntime.rememberOtherChatMessage(event.getMessage().getString());
        }
    }

    /**
     * Captures the text typed by the local player before it is sent. This also
     * covers servers/plugins that echo player chat back in a decorated system
     * message instead of using a standard player-chat packet.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOutgoingChat(ClientChatEvent event) {
        if (event.getMessage().strip().startsWith("/")) {
            ClientTranslationRuntime.rememberOutgoingCommand(event.getMessage());
        } else {
            ClientTranslationRuntime.rememberOutgoingMessage(event.getMessage());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ClientTranslationRuntime.rememberOnlinePlayers(Minecraft.getInstance());
        }
    }
}
