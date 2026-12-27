package net.walkman.cassette;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;


public class CassetteItem extends Item {

    public CassetteItem(Properties props) {
        super(props);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) {
            var tag = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
            if (tag.contains("DisplayName")) {
                String name = tag.getStringOr("DisplayName", "");
                String cleaned = cleanName(name);
                if (!cleaned.equals("Unknown Track")) {
                    return Component.translatable(this.getDescriptionId())
                            .append(" (")
                            .append(Component.literal(cleaned))
                            .append(")");
                }
            }
        }

        Identifier id = getRecordableId(stack);
        if (id != null) {
            RecordableData data = CassetteRegistry.get(id);
            if (data != null) {
                String cleaned = cleanName(data.displayName());
                if (!cleaned.equals("Unknown Track")) {
                    return Component.translatable(this.getDescriptionId())
                            .append(" (")
                            .append(Component.literal(cleaned))
                            .append(")");
                }
            }
        }
        return super.getName(stack);
    }

    private static String cleanName(String name) {
        if (name == null || name.isEmpty()) return "Unknown Track";

        String cleaned = name;
        if (cleaned.startsWith("Music Disc - ")) {
            cleaned = cleaned.substring("Music Disc - ".length());
        } else if (cleaned.startsWith("Music Disc ")) {
            cleaned = cleaned.substring("Music Disc ".length());
        }

        if (cleaned.equalsIgnoreCase("Music Disc") || cleaned.equalsIgnoreCase("- Music Disc") || cleaned.isEmpty()) {
            return "Unknown Track";
        }
        return cleaned;
    }

    public static void setDisplayName(ItemStack stack, String name) {
        stack.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY,
            customData -> customData.update(tag -> tag.putString("DisplayName", cleanName(name))));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        boolean hasTrack = false;
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) {
            var tag = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
            if (tag.getBooleanOr("IsMixTape", false)) {
                hasTrack = true;
                tooltip.accept(Component.translatable("tooltip.walkman.mixtape").withStyle(ChatFormatting.GOLD));
                if (tag.contains("Tracks")) {
                    var tracks = net.walkman.music.TapeData.tracks(tag);
                    boolean isCompound = !tracks.isEmpty() && tracks.get(0) instanceof net.minecraft.nbt.CompoundTag;
                    for (int i = 0; i < tracks.size(); i++) {
                        Identifier trackId = null;
                        if (isCompound) {
                            trackId = Identifier.tryParse(tracks.getCompoundOrEmpty(i).getStringOr("id", ""));
                        } else {
                            trackId = Identifier.tryParse(tracks.getStringOr(i, ""));
                        }

                        if (trackId != null) {
                            RecordableData data = CassetteRegistry.get(trackId);
                            String name;
                            if (data != null) {
                                name = data.displayName();
                            } else {
                                // Fallback to item name if possible
                                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(trackId);
                                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                                    name = item.getName(new ItemStack(item)).getString();
                                } else {
                                    name = trackId.getPath();
                                }
                            }

                            name = cleanName(name);
                            if (name.equals("Unknown Track")) {
                                name = trackId.getPath();
                            }

                            tooltip.accept(Component.literal("• " + name).withStyle(ChatFormatting.GRAY));
                        }
                    }
                }
            } else if (tag.contains("DisplayName")) {
                String name = tag.getStringOr("DisplayName", "");
                String cleaned = cleanName(name);
                if (!cleaned.equals("Unknown Track")) {
                    hasTrack = true;
                    tooltip.accept(Component.translatable("tooltip.walkman.track", cleaned).withStyle(ChatFormatting.AQUA));
                }
            }
        }

        Identifier id = getRecordableId(stack);
        if (id != null) {
            RecordableData data = CassetteRegistry.get(id);
            if (data != null) {
                String cleaned = cleanName(data.displayName());
                if (!hasTrack && !cleaned.equals("Unknown Track")) {
                    hasTrack = true;
                    tooltip.accept(Component.translatable("tooltip.walkman.track", cleaned).withStyle(ChatFormatting.AQUA));
                }
            } else if (!hasTrack) {
                tooltip.accept(Component.literal(id.toString()).withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        tooltip.accept(Component.translatable("tooltip.walkman.tape").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static Identifier getRecordableId(ItemStack stack) {
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) {
            var tag = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
            if (tag.contains("RecordableId")) {
                return Identifier.tryParse(tag.getStringOr("RecordableId", ""));
            }
        }
        return null;
    }

    public static void setRecordableId(ItemStack stack, Identifier id) {
        stack.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY,
            customData -> customData.update(tag -> tag.putString("RecordableId", id.toString())));
        assignRandomTexture(stack);
    }

    public static void assignRandomTexture(ItemStack stack) {
        if (!stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA) ||
            !stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().contains("TextureIndex")) {

            int index = new java.util.Random().nextInt(4); // 0 to 3

            final int finalIndex = index;
            stack.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY,
                customData -> customData.update(tag -> tag.putInt("TextureIndex", finalIndex)));
        }
    }

    public static int getTextureIndex(ItemStack stack) {
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA)) {
            var tag = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
            if (tag.contains("TextureIndex")) {
                return tag.getIntOr("TextureIndex", 0);
            }
        }
        return 0;
    }
}
