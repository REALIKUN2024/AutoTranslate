package com.ikun.autotranslate.modern.client;

import com.ikun.autotranslate.client.AutoTranslateConfigScreen;
import com.ikun.autotranslate.client.ClientTranslationRuntime;
import com.ikun.autotranslate.client.ScreenCompat;
import com.ikun.autotranslate.translation.ModSourceRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NeoForge 26.x client wiring: translation runtime, chat authorship markers and
 * a rebindable key (default K) for the config screen.
 */
public final class NeoForgeModernClientSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("autotranslate");
    private static KeyMapping configKey;

    private NeoForgeModernClientSetup() {
    }

    public static synchronized void initialize(IEventBus modBus) {
        ClientTranslationRuntime.setConfigDir(FMLPaths.CONFIGDIR.get().resolve("autotranslate"));
        ClientTranslationRuntime.initialize();
        ClientTranslationRuntime.enableTooltipTextClassification();
        ClientTranslationRuntime.enableContextScopedSigns();
        ClientTranslationRuntime.setAvailableMods(ModList.get().getMods().stream()
                .map(info -> new ModSourceRegistry.ModEntry(
                        info.getModId(), info.getDisplayName(), info.getVersion().toString()))
                .toList());

        NeoForge.EVENT_BUS.addListener(NeoForgeModernClientSetup::onChatReceived);
        NeoForge.EVENT_BUS.addListener(NeoForgeModernClientSetup::onOutgoingChat);
        modBus.addListener(NeoForgeModernClientSetup::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (configKey == null) {
                return;
            }
            Minecraft client = Minecraft.getInstance();
            while (configKey.consumeClick()) {
                if (ScreenCompat.currentScreen(client) == null) {
                    ScreenCompat.setScreen(client, new AutoTranslateConfigScreen(null));
                }
            }
            rememberOnlinePlayers(client);
        });
        LOGGER.info("NeoForge 26.x client initialized; config key default=K");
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

    private static void onChatReceived(ClientChatReceivedEvent event) {
        if (event instanceof ClientChatReceivedEvent.Player || !event.isSystem()) {
            ClientTranslationRuntime.rememberPlayerMessage(event.getMessage().getString());
        } else {
            ClientTranslationRuntime.rememberOtherChatMessage(event.getMessage().getString());
        }
    }

    private static void onOutgoingChat(ClientChatEvent event) {
        if (event.getMessage().strip().startsWith("/")) {
            ClientTranslationRuntime.rememberOutgoingCommand(event.getMessage());
        } else {
            ClientTranslationRuntime.rememberOutgoingMessage(event.getMessage());
        }
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("autotranslate", "controls"));
        configKey = new KeyMapping(
                "key.autotranslate.config",
                InputConstants.KEY_K,
                category);
        event.register(configKey);
    }
}
