package net.walkman.cassette;

import com.google.gson.JsonElement;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;

public class RecordableDataLoader extends SimpleJsonResourceReloadListener<JsonElement> {

    public RecordableDataLoader() {
        super(com.mojang.serialization.Codec.PASSTHROUGH.xmap(d -> d.convert(com.mojang.serialization.JsonOps.INSTANCE).getValue(),
                json -> new com.mojang.serialization.Dynamic<>(com.mojang.serialization.JsonOps.INSTANCE, json)),
                net.minecraft.resources.FileToIdConverter.json("recordables"));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> jsonMap,
                         ResourceManager manager,
                         ProfilerFiller profiler) {

        System.out.println("[DEBUG_LOG] RecordableDataLoader fired!");
        System.out.println("[DEBUG_LOG] Found recordables: " + jsonMap.keySet());

        CassetteRegistry.clear();
        // discoverDiscs will be called either here or during first crafting attempt
        CassetteRegistry.discoverDiscs();

        // 2. Load JSON recordables
        jsonMap.forEach((id, json) -> {
            try {
                RecordableData data =
                        RecordableData.fromJson(json.getAsJsonObject());

                CassetteRegistry.registerRecordable(id, data);
                System.out.println("Loaded recordable: " + id);

            } catch (Exception e) {
                System.out.println("❌ Failed to load recordable: " + id);
                e.printStackTrace();
            }
        });

        System.out.println("Total recordables: " + CassetteRegistry.getAll().size());
    }
}
