package com.ikun.autotranslate.modern.client;

import com.ikun.autotranslate.client.AutoTranslateConfigScreen;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.ScreenCompat;
import com.ikun.autotranslate.translation.PlayerContentRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 26.x client wiring: translation runtime, chat authorship markers and a
 * rebindable key (default K) for the config screen.
 */
public final class FabricModernClientSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static KeyMapping configKey;

    private FabricModernClientSetup() {
    }

    public static synchronized void initialize() {
        ClientTranslationRuntime.setConfigDir(FabricLoader.getInstance().getConfigDir().resolve("autotranslate"));
        ClientTranslationRuntime.initialize();
        ClientTranslationRuntime.enableTooltipTextClassification();

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            ClientTranslationRuntime.rememberPlayerMessage(message.getString());
            if (sender != null) {
                ClientTranslationRuntime.rememberPlayerName(sender.name());
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                ClientTranslationRuntime.rememberOtherChatMessage(message.getString());
            }
        });
        ClientSendMessageEvents.CHAT.register(ClientTranslationRuntime::rememberOutgoingMessage);
        ClientSendMessageEvents.COMMAND.register(ClientTranslationRuntime::rememberOutgoingCommand);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            for (int i = 0; i < lines.size(); i++) {
                Component line = lines.get(i);
                ClientTranslationRuntime.rememberTooltipText(line.getString());
                if (ClientTranslationRuntime.shouldIgnoreCustomItemText()
                        && PlayerContentRegistry.isCustomItemText(line.getString())) {
                    try {
                        lines.set(i, Component.literal(PlayerContentRegistry.CUSTOM_ITEM_MARKER).append(line));
                    } catch (Throwable throwable) {
                        LOGGER.warn("Could not mark custom item tooltip line: {}", throwable.toString());
                    }
                }
            }
        });

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("autotranslate", "controls"));
        configKey = new KeyMapping(
                "key.autotranslate.config",
                InputConstants.KEY_K,
                category);
        KeyMappingHelper.registerKeyMapping(configKey);
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            while (configKey.consumeClick()) {
                if (ScreenCompat.currentScreen(client) == null) {
                    ScreenCompat.setScreen(client, new AutoTranslateConfigScreen(null));
                }
            }
            rememberOnlinePlayers(client);
        });
        LOGGER.info("Fabric 26.x client initialized; config key default=K");
    }

    private static void rememberOnlinePlayers(Minecraft client) {
        if (client.getConnection() != null) {
            for (var info : client.getConnection().getListedOnlinePlayers()) {
                ClientTranslationRuntime.rememberPlayerName(info.getProfile().name());
            }
        }
        if (client.level != null) {
            for (var player : client.level.players()) {
                ClientTranslationRuntime.rememberPlayerName(player.getGameProfile().name());
            }
        }
    }
}
