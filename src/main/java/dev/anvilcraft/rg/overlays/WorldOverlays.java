package dev.anvilcraft.rg.overlays;

import com.mojang.logging.LogUtils;
import dev.anvilcraft.rg.overlays.network.WorldOverlaysNetwork;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

@Mod(WorldOverlays.MODID)
public class WorldOverlays {
    public static final String MODID = "world_overlays";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WorldOverlays(@NotNull IEventBus modEventBus) {
        modEventBus.addListener(WorldOverlaysNetwork::registerPayloadHandlers);
        NeoForge.EVENT_BUS.addListener(WorldOverlaysNetwork::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(WorldOverlaysNetwork::onPlayerChangedDimension);
    }

    public static @NotNull Identifier id(@NotNull String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
