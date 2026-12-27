package net.walkman.cassette;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

public class CassetteRegistryClient {
    public static ResourceLocation getSoundLocation(ResourceLocation songId) {
        var level = Minecraft.getInstance().level;
        if (level == null || songId == null) return null;
        return level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG)
                .get(net.minecraft.resources.ResourceKey.create(Registries.JUKEBOX_SONG, songId))
                .map(song -> song.value().soundEvent().value().getLocation()).orElse(null);
    }
}
