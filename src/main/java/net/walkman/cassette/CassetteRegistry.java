package net.walkman.cassette;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class CassetteRegistry {


    private static final Map<ResourceLocation, RecordableData> RECORDABLES = new HashMap<>();
    private static boolean discoveryAttempted = false;


    public static void registerRecordable(ResourceLocation id, RecordableData data) {
        RECORDABLES.put(id, data);
    }
    
    public static boolean hasDiscoveryAttempted() {
        return discoveryAttempted;
    }


    public static void discoverDiscs() {
        discoveryAttempted = true;

        var musicDiscsTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                ResourceLocation.withDefaultNamespace("music_discs"));
        for (var item : BuiltInRegistries.ITEM) {
            var stack = item.getDefaultInstance();
            var playable = stack.get(DataComponents.JUKEBOX_PLAYABLE);
            if (playable == null && !stack.is(musicDiscsTag)) continue;
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (RECORDABLES.containsKey(id)) continue;
            String name = stack.getHoverName().getString();
            if (name.equalsIgnoreCase("Music Disc") || name.isBlank()) {
                name = id.getPath().replaceFirst("^music_disc_", "").replace('_', ' ');
                if (!name.isEmpty()) name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            }
            // Resolve jukebox holders against the listener's current registry when playing.
            RECORDABLES.put(id, new RecordableData(null, name, id));
        }
    }

    public static void clear() {
        RECORDABLES.clear();
        discoveryAttempted = false;
    }

    public static Map<ResourceLocation, RecordableData> getAll() {
        return Collections.unmodifiableMap(RECORDABLES);
    }

    // Get recordable data
    public static RecordableData get(ResourceLocation id) {
        return RECORDABLES.get(id);
    }
}
