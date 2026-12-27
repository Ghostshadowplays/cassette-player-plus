package net.walkman.music;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.walkman.cassette.CassetteCaseScreen;
import net.walkman.cassette.CassetteItem;
import net.walkman.registry.ModMenus;
import net.walkman.walkman.CassettePlayerScreen;
import net.walkman.walkman.WalkmanConfig;

public final class ClientModEvents {
    public static void init(IEventBus bus) {
        WalkmanConfig.load();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ClientModEvents::tooltips);
        bus.addListener(ClientModEvents::registerModels);
        bus.addListener(ClientModEvents::registerScreens);
    }

    private static void tooltips(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!stack.is(Music.BOOMBOX_ITEM.get()) && !stack.is(Music.TAPE_DUPLICATOR_ITEM.get())) return;
        String[] hints = stack.is(Music.TAPE_DUPLICATOR_ITEM.get()) ? new String[]{"duplicate"}
                : new String[]{"controls_hint", "boombox_carry", "boombox_eject", "boombox_shoulder"};
        for (String key : hints) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.walkman." + key)
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    private static void registerModels(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(Music.MODID, "appearance"), Appearance.CODEC);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CASSETTE_PLAYER_MENU.get(), CassettePlayerScreen::new);
        event.register(ModMenus.CASSETTE_CASE_MENU.get(), CassetteCaseScreen::new);
    }

    // 0..3 select the stored modern tape texture. 4 overrides it for the local retro setting.
    private record Appearance() implements RangeSelectItemModelProperty {
        private static final MapCodec<Appearance> CODEC = MapCodec.unit(new Appearance());

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            if (WalkmanConfig.getVisualSet() == WalkmanConfig.VisualSet.RETRO) return 4;
            return stack.is(Music.CASSETTE.get()) ? Math.clamp(CassetteItem.getTextureIndex(stack), 0, 3) : 0;
        }

        @Override
        public MapCodec<Appearance> type() {
            return CODEC;
        }
    }
}
