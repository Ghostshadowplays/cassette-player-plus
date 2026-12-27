package net.walkman.music;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class TapeData {
    public static ListTag tracks(CompoundTag data) {
        ListTag list = data.getList("Tracks", Tag.TAG_COMPOUND);
        return list.isEmpty() ? data.getList("Tracks", Tag.TAG_STRING) : list;
    }

    public static CustomData held(ItemStack stack) {
        return stack.get(DataComponents.BLOCK_ENTITY_DATA);
    }

    public static UUID playbackId(CompoundTag data, UUID fallback) {
        return data.hasUUID("PlaybackId") ? data.getUUID("PlaybackId") : fallback;
    }

    public static ItemStack parse(CompoundTag tag, Player player) {
        return ItemStack.parse(player.registryAccess(), tag).orElse(ItemStack.EMPTY);
    }

    public static ListTag slots(CompoundTag data) {
        return data.getCompound("Cassette").getList("Items", Tag.TAG_COMPOUND);
    }

    public static void load(ItemStackHandler inventory, HolderLookup.Provider registries, CompoundTag tag) {
        inventory.deserializeNBT(registries, tag);
    }

    public static CompoundTag save(ItemStackHandler inventory, HolderLookup.Provider registries) {
        return inventory.serializeNBT(registries);
    }
}
