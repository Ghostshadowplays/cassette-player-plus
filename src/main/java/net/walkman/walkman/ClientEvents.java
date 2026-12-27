package net.walkman.walkman;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.walkman.music.Music;

@EventBusSubscriber(modid = Music.MODID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        CassettePlayerSoundHandler.clientTick();
        
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        while (KeyBindings.OPEN_CONFIG.consumeClick()) {
            mc.setScreen(new WalkmanConfigScreen());
        }

        while (KeyBindings.PLAY_PAUSE.consumeClick()) {
            boolean isPlaying = CassettePlayerSoundHandler.isPlaying(mc.player.getUUID());
            boolean nowPlaying = CassettePlayerSoundHandler.togglePlayback(mc.player.getUUID());
            if (nowPlaying) {
                mc.player.displayClientMessage(Component.translatable("message.walkman.player_start").withStyle(ChatFormatting.GREEN), true);
            } else if (!isPlaying) {
                mc.player.displayClientMessage(Component.translatable("message.walkman.no_tape"), true);
            } else {
                mc.player.displayClientMessage(Component.translatable("message.walkman.player_stop").withStyle(ChatFormatting.YELLOW), true);
            }
        }

        while (KeyBindings.STOP.consumeClick()) {
            CassettePlayerSoundHandler.stopAllMusic();
            mc.player.displayClientMessage(Component.translatable("message.walkman.stopped").withStyle(ChatFormatting.RED), true);
        }

        while (KeyBindings.NEXT_TRACK.consumeClick()) {
            if (!CassettePlayerSoundHandler.isPlaying(mc.player.getUUID())) {
                mc.player.displayClientMessage(Component.translatable("message.walkman.no_track"), true);
                continue;
            }
            CassettePlayerSoundHandler.skipTrack(mc.player.getUUID());
            mc.player.displayClientMessage(Component.translatable("message.walkman.next_track").withStyle(ChatFormatting.AQUA), true);
        }

        while (KeyBindings.PREV_TRACK.consumeClick()) {
            if (!CassettePlayerSoundHandler.isPlaying(mc.player.getUUID())) {
                mc.player.displayClientMessage(Component.translatable("message.walkman.no_track"), true);
                continue;
            }
            CassettePlayerSoundHandler.previousTrack(mc.player.getUUID());
            mc.player.displayClientMessage(Component.translatable("message.walkman.prev_track").withStyle(ChatFormatting.AQUA), true);
        }
    }
}
