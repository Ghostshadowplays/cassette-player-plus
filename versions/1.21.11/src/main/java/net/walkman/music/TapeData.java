package net.walkman.music;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class TapeData {
    public static ListTag tracks(CompoundTag data) {
        return data.getListOrEmpty("Tracks");
    }

    public static CustomData held(ItemStack stack) {
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? null : CustomData.of(data.copyTagWithoutId());
    }

    public static UUID playbackId(CompoundTag data, UUID fallback) {
        return data.read("PlaybackId", UUIDUtil.CODEC).orElse(fallback);
    }

    public static ItemStack parse(CompoundTag tag, Player player) {
        return ItemStack.CODEC.parse(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag)
                .result().orElse(ItemStack.EMPTY);
    }

    public static ListTag slots(CompoundTag data) {
        return data.getCompoundOrEmpty("Cassette").getListOrEmpty("Items");
    }

    public static void load(ItemStackHandler inventory, HolderLookup.Provider registries, CompoundTag tag) {
        inventory.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    public static CompoundTag save(ItemStackHandler inventory, HolderLookup.Provider registries) {
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        inventory.serialize(out);
        return out.buildResult();
    }
}
