package dev.anvilcraft.rg.overlays;

import com.mojang.blaze3d.platform.InputConstants;
import dev.anvilcraft.rg.api.RGRule;
import dev.anvilcraft.rg.api.client.gui.RGConfigScreen;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import dev.anvilcraft.rg.api.client.keybind.ChordKeybind;
import dev.anvilcraft.rg.api.client.keybind.KeyContext;
import dev.anvilcraft.rg.api.client.keybind.RGKeybindManager;
import dev.anvilcraft.rg.api.client.keybind.TriggerMode;
import dev.anvilcraft.rg.api.client.render.RGWorldRenderHelper;
import dev.anvilcraft.rg.client.RollingGateClient;
import dev.anvilcraft.rg.overlays.data.OverlayDataCache;
import dev.anvilcraft.rg.overlays.network.WorldInfoRequestPayload;
import dev.anvilcraft.rg.overlays.render.ChunkAndRegionOverlays;
import dev.anvilcraft.rg.overlays.render.LightLevelOverlay;
import dev.anvilcraft.rg.overlays.render.OverlayBillboardCache;
import dev.anvilcraft.rg.overlays.render.RangeAndEntityOverlays;
import dev.anvilcraft.rg.overlays.render.VanillaDebugToggleManager;
import dev.anvilcraft.rg.overlays.shape.ShapeConfigScreen;
import dev.anvilcraft.rg.overlays.shape.ShapeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

@Mod(value = WorldOverlays.MODID, dist = Dist.CLIENT)
public class WorldOverlaysClient {
    private static int networkSyncCooldown = 0;

    public WorldOverlaysClient(@NotNull IEventBus modEventBus, @NotNull ModContainer modContainer) {
        RGConfigScreen.registerForMod(modContainer, WorldOverlays.MODID);
        ShapeManager.getInstance().load();

        modEventBus.addListener(WorldOverlaysClient::onClientSetup);
        modEventBus.addListener(VanillaDebugToggleManager::onRegisterDebugRenderers);

        NeoForge.EVENT_BUS.addListener(VanillaDebugToggleManager::onClientRuleChange);
        NeoForge.EVENT_BUS.addListener(WorldOverlaysClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(WorldOverlaysClient::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(WorldOverlaysClient::onLoggingOut);

        registerWorldRenderers();
    }

    private static void onClientSetup(@NotNull FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            registerHotkeys();
            VanillaDebugToggleManager.syncAllDebugEntries();
        });
    }

    private static void registerWorldRenderers() {
        RGWorldRenderHelper.register(WorldOverlays.id("world_overlays_main"), ctx -> {
            OverlayBillboardCache.clear();
            RangeAndEntityOverlays.collect(ctx);
            ChunkAndRegionOverlays.collect(ctx);
            LightLevelOverlay.collect(ctx);
            ShapeManager.getInstance().renderAll(ctx);
        });
    }

    private static void registerHotkeys() {
        RGKeybindManager km = RGKeybindManager.getInstance();

        // Open WorldOverlays Config (J + K)
        km.register(
            ChordKeybind.builder(WorldOverlays.MODID + ":open_config")
                .namespace(WorldOverlays.MODID)
                .category("gui")
                .displayName(Component.translatableWithFallback("world_overlays.keybind.open_config", "Open WorldOverlays Config"))
                .defaultKeys(InputConstants.KEY_J, InputConstants.KEY_K)
                .context(KeyContext.INGAME)
                .triggerMode(TriggerMode.PRESS)
                .ordered(true)
                .onTrigger(() -> Minecraft.getInstance().gui.setScreen(RGConfigScreen.openNamespace(null, WorldOverlays.MODID)))
                .build()
        );

        // Open 3D Shape Config GUI (J + G)
        km.register(
            ChordKeybind.builder(WorldOverlays.MODID + ":open_shapes")
                .namespace(WorldOverlays.MODID)
                .category("gui")
                .displayName(Component.translatableWithFallback("world_overlays.keybind.open_shapes", "Open 3D Shape Manager"))
                .defaultKeys(InputConstants.KEY_J, InputConstants.KEY_G)
                .context(KeyContext.INGAME)
                .triggerMode(TriggerMode.PRESS)
                .ordered(true)
                .onTrigger(() -> Minecraft.getInstance().gui.setScreen(new ShapeConfigScreen(null)))
                .build()
        );

        // Set fixed random-tick anchor to player position (J + R)
        km.register(
            ChordKeybind.builder(WorldOverlays.MODID + ":set_random_tick_anchor")
                .namespace(WorldOverlays.MODID)
                .category("overlays")
                .displayName(Component.translatableWithFallback("world_overlays.keybind.set_random_tick_anchor", "Set Random Tick Anchor"))
                .defaultKeys(InputConstants.KEY_J, InputConstants.KEY_R)
                .context(KeyContext.INGAME)
                .triggerMode(TriggerMode.PRESS)
                .ordered(true)
                .onTrigger(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null && mc.level != null) {
                        OverlayDataCache.setFixedRandomTickAnchor(mc.player.position(), mc.level.dimension());
                        RGClientNotifier.toast(Component.translatableWithFallback(
                            "world_overlays.notify.random_tick_anchor_set",
                            "Fixed Random Tick Anchor updated to player position"
                        ));
                    }
                })
                .build()
        );

        // Rule toggle hotkeys (F7 for Light Level; J + <key> ordered chords avoiding W/A/S/D/E/T/F/M/C/V)
        bindRuleToggle(km, "overlays_enabled", InputConstants.KEY_J, InputConstants.KEY_O);
        bindRuleToggle(km, "overlay_light_level", InputConstants.KEY_F7);
        bindRuleToggle(km, "overlay_slime_chunks", InputConstants.KEY_J, InputConstants.KEY_L);
        bindRuleToggle(km, "overlay_spawn_chunks_real", InputConstants.KEY_J, InputConstants.KEY_P);
        bindRuleToggle(km, "overlay_chunk_grid", InputConstants.KEY_J, InputConstants.KEY_U);
        bindRuleToggle(km, "overlay_biome_border", InputConstants.KEY_J, InputConstants.KEY_B);
        bindRuleToggle(km, "overlay_structures", InputConstants.KEY_J, InputConstants.KEY_H);
        bindRuleToggle(km, "overlay_beacon_range", InputConstants.KEY_J, InputConstants.KEY_N);
        bindRuleToggle(km, "overlay_villager_info", InputConstants.KEY_J, InputConstants.KEY_I);
        bindRuleToggle(km, "shapes_enabled", InputConstants.KEY_J, InputConstants.KEY_Y);
    }

    @SuppressWarnings("unchecked")
    private static void bindRuleToggle(RGKeybindManager km, String ruleSerialize, int... defaultKeys) {
        RGRule<?> raw = RollingGateClient.CLIENT_RULE_MANAGER.getRule(ruleSerialize);
        if (raw != null && raw.type() == Boolean.class) {
            RGRule<Boolean> boolRule = (RGRule<Boolean>) raw;
            Component name = Component.translatableWithFallback(boolRule.getNameTranslationKey(), boolRule.name());
            km.register(
                ChordKeybind.builder(WorldOverlays.MODID + ":toggle_" + ruleSerialize)
                    .namespace(boolRule.namespace())
                    .category(boolRule.categories().length > 0 ? boolRule.categories()[0] : "hotkeys")
                    .displayName(name)
                    .defaultKeys(defaultKeys)
                    .ordered(defaultKeys.length > 1)
                    .context(KeyContext.INGAME)
                    .triggerMode(TriggerMode.PRESS)
                    .onTrigger(() -> {
                        boolean next = !Boolean.TRUE.equals(boolRule.getValue());
                        RollingGateClient.CLIENT_RULE_MANAGER.setRuleValue(boolRule, next);
                        RGClientNotifier.notifyRule(boolRule, next);
                    })
                    .build()
            );
        }
    }

    private static void onClientTick(@NotNull ClientTickEvent.Post event) {
        OverlayDataCache.onClientTick();
        RangeAndEntityOverlays.onClientTick();

        // Periodically request structure sync from remote servers that have WorldOverlays installed
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.getConnection() != null && mc.getSingleplayerServer() == null) {
            if (++networkSyncCooldown >= 100) {
                networkSyncCooldown = 0;
                if (WorldOverlaysRules.overlaysEnabled && WorldOverlaysRules.overlayStructures
                    && mc.getConnection().hasChannel(WorldInfoRequestPayload.TYPE)) {
                    ClientPacketDistributor.sendToServer(
                        new WorldInfoRequestPayload(true, WorldOverlaysRules.structureRenderRange)
                    );
                }
            }
        }
    }

    private static void onLoggingIn(@NotNull ClientPlayerNetworkEvent.LoggingIn event) {
        OverlayDataCache.clear();
        RangeAndEntityOverlays.clearCaches();
        VanillaDebugToggleManager.syncAllDebugEntries();

        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null && mc.getConnection().hasChannel(WorldInfoRequestPayload.TYPE)) {
            ClientPacketDistributor.sendToServer(
                new WorldInfoRequestPayload(WorldOverlaysRules.overlayStructures, WorldOverlaysRules.structureRenderRange)
            );
        }
    }

    private static void onLoggingOut(@NotNull ClientPlayerNetworkEvent.LoggingOut event) {
        OverlayDataCache.clear();
        RangeAndEntityOverlays.clearCaches();
        OverlayBillboardCache.clear();
        ShapeManager.getInstance().clearCache();
    }
}
