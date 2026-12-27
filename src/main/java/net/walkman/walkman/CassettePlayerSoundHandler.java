package net.walkman.walkman;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.client.event.sound.SoundEvent.SoundSourceEvent;
import net.walkman.cassette.CassetteItem;
import net.walkman.cassette.CassetteRegistry;
import net.walkman.cassette.RecordableData;
import net.walkman.music.BoomboxBlockEntity;
import net.walkman.music.Music;
import net.walkman.music.TapeData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = Music.MODID, value = Dist.CLIENT)
public class CassettePlayerSoundHandler {
    private static final int RANGE = 16;
    private static final Map<String, Playback> PLAYING = new HashMap<>();
    private static final Set<Session> SILENCED = new HashSet<>();
    private static final Map<String, Float> PLAYER_VOLUMES = new HashMap<>();
    private static final Map<String, Boolean> REPEAT_MODES = new HashMap<>();
    private static ClientLevel currentLevel;

    // A play can move from a block to a hand or survive a chunk reload. Legacy
    // handheld items lack an ID, so use the holder and saved data for those.
    private record Session(UUID id, CustomData legacyData) {}

    private record Boombox(BoomboxBlockEntity block, Player holder, Session session, CustomData heldData) {
        ItemStack cassette() {
            if (block != null) return block.getCassette();
            var tag = heldData.copyTag();
            return TapeData.parse(tag.getCompound("Cassette"), holder);
        }
    }

    private static final class Playback {
        final String id;
        final Boombox boombox; // Null for a non-positional Walkman.
        final List<ResourceLocation> tracks;
        int index;
        float volume;
        boolean repeat;
        CassetteSoundInstance sound;

        Playback(String id, Boombox boombox, List<ResourceLocation> tracks, float volume, boolean repeat) {
            this.id = id;
            this.boombox = boombox;
            this.tracks = tracks;
            this.volume = volume;
            this.repeat = repeat;
        }

        void playTrack(int next) {
            if (sound != null) sound.cancel();
            index = Math.floorMod(next, tracks.size());
            BlockPos pos = boombox != null && boombox.block != null ? boombox.block.getBlockPos() : null;
            Player holder = boombox != null ? boombox.holder : null;
            sound = new CassetteSoundInstance(tracks.get(index), volume, id, pos, holder);
            Minecraft.getInstance().getSoundManager().play(sound);
        }

        void silence() {
            sound.cancel();
            if (boombox != null) SILENCED.add(boombox.session);
        }
    }

    public static class CassetteSoundInstance extends AbstractTickableSoundInstance {
        private final Player attachedPlayer;
        private volatile boolean cancelled;
        private volatile boolean started;

        public CassetteSoundInstance(ResourceLocation soundLocation, float volume, String sourceId) {
            this(soundLocation, volume, sourceId, null, null);
        }

        public CassetteSoundInstance(ResourceLocation soundLocation, float volume, String sourceId, BlockPos pos) {
            this(soundLocation, volume, sourceId, pos, null);
        }

        public CassetteSoundInstance(ResourceLocation soundLocation, float volume, String sourceId, BlockPos pos, Player attachedPlayer) {
            super(SoundEvent.createVariableRangeEvent(soundLocation), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.volume = volume;
            this.attachedPlayer = attachedPlayer;
            relative = pos == null && attachedPlayer == null;
            attenuation = relative ? Attenuation.NONE : Attenuation.LINEAR;
            if (pos != null) {
                x = pos.getX() + 0.5;
                y = pos.getY() + 0.5;
                z = pos.getZ() + 0.5;
            } else if (attachedPlayer != null) {
                followPlayer();
            }
        }

        public void setVolume(float volume) {
            this.volume = volume;
        }

        private void cancel() {
            cancelled = true;
            volume = 0;
            stop();
            Minecraft.getInstance().getSoundManager().stop(this);
        }

        @Override
        public boolean canPlaySound() {
            return !cancelled;
        }

        @Override
        public boolean canStartSilent() {
            return volume == 0;
        }

        private void followPlayer() {
            x = attachedPlayer.getX();
            y = attachedPlayer.getY();
            z = attachedPlayer.getZ();
        }

        @Override
        public void tick() {
            if (cancelled || attachedPlayer == null) return;
            followPlayer();
            var level = Minecraft.getInstance().level;
            if (level != null && level.getGameTime() % 20 == 0) {
                double angle = Math.toRadians(attachedPlayer.getYRot());
                level.addParticle(ParticleTypes.NOTE, x + Math.sin(angle) * 0.4, y + 1.2,
                        z - Math.cos(angle) * 0.4, level.random.nextInt(24) / 24.0, 0.0, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onStreamingSource(PlayStreamingSourceEvent event) {
        onSoundSource(event);
    }

    @SubscribeEvent
    public static void onBufferedSource(PlaySoundSourceEvent event) {
        onSoundSource(event);
    }

    // Fires on the audio thread. A delayed load can call Channel.play()
    // after SoundManager.stop() has already run on the original instance.
    private static void onSoundSource(SoundSourceEvent event) {
        if (event.getSound() instanceof CassetteSoundInstance sound) {
            sound.started = true;
            if (sound.cancelled) event.getChannel().stop();
        }
    }

    public static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (!checkLevel(mc) || mc.isPaused()) return;

        Map<String, Boombox> nearby = nearbyBoomboxes(mc);
        var iterator = PLAYING.values().iterator();
        while (iterator.hasNext()) {
            Playback playback = iterator.next();
            Boombox source = nearby.get(playback.id);
            if (!Objects.equals(playback.boombox, source)
                    || (source == null && getWalkmanWithCassette(mc.player).isEmpty())) {
                // Never advance a playlist after its source disappears or changes.
                playback.sound.cancel();
                iterator.remove();
            } else if (!mc.getSoundManager().isActive(playback.sound)) {
                // A missing sound or refused channel must never enter a repeat loop.
                if (playback.index + 1 < playback.tracks.size() || (playback.repeat && playback.sound.started)) {
                    playback.playTrack(playback.index + 1);
                } else {
                    playback.silence();
                    iterator.remove();
                }
            }
        }

        nearby.forEach((id, source) -> {
            if (!PLAYING.containsKey(id) && !SILENCED.contains(source.session)) {
                start(id, source, source.cassette(), 1.0f);
            }
        });
    }

    private static boolean checkLevel(Minecraft mc) {
        if (currentLevel != mc.level || mc.player == null || mc.player.isRemoved()) {
            PLAYING.values().forEach(playback -> playback.sound.cancel());
            PLAYING.clear();
            SILENCED.clear();
            PLAYER_VOLUMES.clear();
            REPEAT_MODES.clear();
            currentLevel = mc.level;
        }
        return mc.level != null && mc.player != null && !mc.player.isRemoved();
    }

    private static Map<String, Boombox> nearbyBoomboxes(Minecraft mc) {
        Map<String, Boombox> nearby = new HashMap<>();
        Set<UUID> heldIds = new HashSet<>();
        Set<BlockPos> legacyPositions = new HashSet<>();
        for (Player player : mc.level.players()) {
            if (player.isRemoved() || player.distanceToSqr(mc.player) > RANGE * RANGE) continue;
            CustomData data = playingBoombox(player.getMainHandItem());
            if (data == null) data = playingBoombox(player.getOffhandItem());
            if (data == null) continue;

            var tag = data.copyTag();
            UUID id = TapeData.playbackId(tag, null);
            if (id != null) {
                if (!heldIds.add(id)) continue;
            } else if (tag.contains("x") && tag.contains("y") && tag.contains("z")) {
                legacyPositions.add(new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
            }
            Session session = id != null ? new Session(id, null) : new Session(player.getUUID(), data);
            nearby.put(player.getUUID().toString(), new Boombox(null, player, session, data));
        }

        // Only inspect block entities in already-loaded chunks within hearing range.
        BlockPos center = mc.player.blockPosition();
        for (int x = (center.getX() - RANGE) >> 4; x <= (center.getX() + RANGE) >> 4; x++) {
            for (int z = (center.getZ() - RANGE) >> 4; z <= (center.getZ() + RANGE) >> 4; z++) {
                var chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (!(entity instanceof BoomboxBlockEntity box) || box.isRemoved()
                            || !box.isPlaying() || box.getCassette().isEmpty()) continue;
                    BlockPos pos = box.getBlockPos();
                    if (!pos.closerToCenterThan(mc.player.position(), RANGE)
                            || heldIds.contains(box.getPlaybackId()) || legacyPositions.contains(pos)) continue;
                    String id = "boombox-" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
                    nearby.put(id, new Boombox(box, null, new Session(box.getPlaybackId(), null), null));
                }
            }
        }
        return nearby;
    }

    private static CustomData playingBoombox(ItemStack stack) {
        if (!stack.is(Music.BOOMBOX_ITEM.get())) return null;
        CustomData data = TapeData.held(stack);
        return data != null && data.contains("Cassette") && data.copyTag().getBoolean("IsPlaying") ? data : null;
    }

    public static void stopAllMusic() {
        PLAYING.values().forEach(Playback::silence);
        PLAYING.clear();
    }

    public static void stopMusic(UUID playerUUID) {
        stopMusic(playerUUID.toString());
    }

    public static void stopMusic(String sourceId) {
        Playback playback = PLAYING.remove(sourceId);
        if (playback != null) playback.silence();
    }

    public static boolean isPlaying(UUID playerUUID) {
        return PLAYING.containsKey(playerUUID.toString());
    }

    public static void skipTrack(UUID playerUUID) {
        skipTrack(playerUUID.toString());
    }

    public static void skipTrack(String sourceId) {
        Playback playback = PLAYING.get(sourceId);
        if (playback != null) playback.playTrack(playback.index + 1);
    }

    public static void previousTrack(UUID playerUUID) {
        Playback playback = PLAYING.get(playerUUID.toString());
        if (playback != null) playback.playTrack(playback.index - 1);
    }

    public static void setRepeat(UUID playerUUID, boolean repeat) {
        String id = playerUUID.toString();
        REPEAT_MODES.put(id, repeat);
        Playback playback = PLAYING.get(id);
        if (playback != null) playback.repeat = repeat;
    }

    public static void setVolume(UUID playerUUID, float volume) {
        String id = playerUUID.toString();
        PLAYER_VOLUMES.put(id, volume);
        Playback playback = PLAYING.get(id);
        if (playback != null) {
            playback.volume = volume;
            playback.sound.setVolume(volume);
        }
    }

    public static boolean togglePlayback(UUID playerUUID) {
        String id = playerUUID.toString();
        if (PLAYING.containsKey(id)) {
            stopMusic(id);
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!checkLevel(mc)) return false;
        Boombox source = nearbyBoomboxes(mc).get(id);
        if (source != null) {
            start(id, source, source.cassette(), 1.0f);
        } else {
            ItemStack walkman = getWalkmanWithCassette(mc.player);
            if (walkman.isEmpty()) return false;
            var tag = walkman.get(DataComponents.CUSTOM_DATA).copyTag();
            float volume = tag.contains("Volume") ? tag.getFloat("Volume") : 1.0f;
            if (tag.contains("Repeat")) REPEAT_MODES.putIfAbsent(id, tag.getBoolean("Repeat"));
            start(id, null, walkmanCassette(walkman), PLAYER_VOLUMES.getOrDefault(id, volume));
        }
        return PLAYING.containsKey(id);
    }

    public static void toggleMusic(UUID playerUUID, ItemStack cassetteStack, float volume) {
        if (isPlaying(playerUUID)) stopMusic(playerUUID);
        else playMusic(playerUUID, cassetteStack, volume);
    }

    public static void playMusic(UUID playerUUID, ItemStack cassetteStack, float volume) {
        playMusic(playerUUID.toString(), cassetteStack, volume);
    }

    public static void playMusic(String sourceId, ItemStack cassetteStack, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (!checkLevel(mc)) return;
        Boombox source = nearbyBoomboxes(mc).get(sourceId);
        if (sourceId.startsWith("boombox-") && source == null) return;
        if (cassetteStack.getItem() instanceof CassettePlayerItem) {
            cassetteStack = walkmanCassette(cassetteStack);
        }
        start(sourceId, source, cassetteStack, volume);
    }

    private static void start(String id, Boombox source, ItemStack cassette, float volume) {
        Playback previous = PLAYING.remove(id);
        if (previous != null) previous.sound.cancel();
        List<ResourceLocation> tracks = tracksFor(cassette);
        if (tracks.isEmpty()) {
            if (source != null) SILENCED.add(source.session);
            return;
        }
        if (source == null) PLAYER_VOLUMES.put(id, volume);
        else SILENCED.remove(source.session);
        var tag = cassette.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        boolean repeat = tag.contains("Repeat") ? tag.getBoolean("Repeat")
                : source == null && REPEAT_MODES.getOrDefault(id, false);
        Playback playback = new Playback(id, source, tracks, volume, repeat);
        PLAYING.put(id, playback);
        playback.playTrack(0);
    }

    private static List<ResourceLocation> tracksFor(ItemStack cassette) {
        if (cassette.isEmpty()) return List.of();
        if (!CassetteRegistry.hasDiscoveryAttempted()) CassetteRegistry.discoverDiscs();
        var tag = cassette.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.getBoolean("IsMixTape")) {
            List<ResourceLocation> tracks = new ArrayList<>();
            var entries = TapeData.tracks(tag);
            for (Tag entry : entries) {
                ResourceLocation sound;
                if (entry instanceof CompoundTag track) {
                    sound = track.contains("sound") ? ResourceLocation.tryParse(track.getString("sound")) : null;
                    if (sound == null && track.contains("id")) sound = resolveSoundLocation(ResourceLocation.tryParse(track.getString("id")));
                    if (sound == null && track.contains("song")) sound = resolveSoundLocation(ResourceLocation.tryParse(track.getString("song")));
                } else {
                    sound = resolveSoundLocation(ResourceLocation.tryParse(entry.getAsString()));
                }
                if (sound != null) tracks.add(sound);
            }
            if (!tracks.isEmpty()) return tracks;
        }

        ResourceLocation sound = resolveSoundFromPlayable(cassette.get(DataComponents.JUKEBOX_PLAYABLE));
        if (sound == null) sound = resolveSoundLocation(CassetteItem.getRecordableId(cassette));
        return sound == null ? List.of() : List.of(sound);
    }

    private static ResourceLocation resolveSoundFromPlayable(JukeboxPlayable playable) {
        if (playable == null) return null;
        return playable.song().unwrap(Minecraft.getInstance().level.registryAccess())
                .map(song -> song.value().soundEvent().value().getLocation())
                .orElse(null);
    }

    private static ResourceLocation resolveSoundLocation(ResourceLocation id) {
        if (id == null || BuiltInRegistries.SOUND_EVENT.containsKey(id)) return id;
        RecordableData data = CassetteRegistry.get(id);
        if (data != null && data.soundEvent() != null) return data.soundEvent();

        var song = net.walkman.cassette.CassetteRegistryClient.getSoundLocation(id);
        if (song != null) return song;
        var item = BuiltInRegistries.ITEM.get(id);
        if (item != null) {
            var playable = item.components().get(DataComponents.JUKEBOX_PLAYABLE);
            if (playable != null) return resolveSoundFromPlayable(playable);
        }
        return discSound(id);
    }

    private static ResourceLocation discSound(ResourceLocation id) {
        String path = id.getPath();
        if (path.startsWith("music_disc_")) path = path.substring("music_disc_".length());
        else if (path.contains(".")) return id;
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "music_disc." + path);
    }

    public static ItemStack getWalkmanWithCassette(Player player) {
        if (player == null) return ItemStack.EMPTY;
        if (walkmanSlot(player.getMainHandItem()) != null) return player.getMainHandItem();
        if (walkmanSlot(player.getOffhandItem()) != null) return player.getOffhandItem();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (walkmanSlot(stack) != null) return stack;
        }
        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (walkmanSlot(carried) != null) return carried;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack walkmanCassette(ItemStack stack) {
        CompoundTag slot = walkmanSlot(stack);
        return slot == null ? ItemStack.EMPTY : TapeData.parse(slot, Minecraft.getInstance().player);
    }

    private static CompoundTag walkmanSlot(ItemStack stack) {
        if (!(stack.getItem() instanceof CassettePlayerItem)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        var items = TapeData.slots(data.copyTag());
        for (int i = 0; i < items.size(); i++) {
            var item = items.getCompound(i);
            if (item.getByte("Slot") == 0) return item;
        }
        return null;
    }
}
