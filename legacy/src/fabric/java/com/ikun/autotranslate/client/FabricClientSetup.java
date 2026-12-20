package com.ikun.autotranslate.client;

import com.ikun.autotranslate.translation.ModSourceRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 1.20.1 client wiring: starts the translation runtime, bridges Fabric
 * chat events into the player-content registry, and registers a rebindable
 * key (default K) for the config screen.
 */
public final class FabricClientSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static KeyMapping configKey;

    private FabricClientSetup() {
    }

    public static synchronized void initialize() {
        ClientTranslationRuntime.setConfigDir(FabricLoader.getInstance().getConfigDir().resolve("autotranslate"));
        ClientTranslationRuntime.initialize();
        ClientTranslationRuntime.setAvailableMods(FabricLoader.getInstance().getAllMods().stream()
                .map(container -> new ModSourceRegistry.ModEntry(
                        container.getMetadata().getId(),
                        container.getMetadata().getName(),
                        container.getMetadata().getVersion().getFriendlyString()))
                .toList());

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) ->
                ClientTranslationRuntime.rememberPlayerMessage(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                ClientTranslationRuntime.rememberOtherChatMessage(message.getString());
            }
        });
        ClientSendMessageEvents.CHAT.register(ClientTranslationRuntime::rememberOutgoingMessage);
        ClientSendMessageEvents.COMMAND.register(ClientTranslationRuntime::rememberOutgoingCommand);

        configKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.autotranslate.config",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.categories.autotranslate"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (configKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new AutoTranslateConfigScreen(null));
                }
            }
            ClientTranslationRuntime.rememberOnlinePlayers(client);
        });
        LOGGER.info("Fabric legacy client initialized; config key default=K");
    }
}
