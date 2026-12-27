package net.walkman.music;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class BoomboxBlockEntity extends BlockEntity {
    private ItemStack cassette = ItemStack.EMPTY;
    private boolean isPlaying = false;
    private int soundTimer = 0;
    // Survives chunk reloads so a client can silence this play without muting the next one.
    private UUID playbackId = UUID.randomUUID();

    public BoomboxBlockEntity(BlockPos pos, BlockState state) {
        super(Music.BOOMBOX_BE.get(), pos, state);
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, BoomboxBlockEntity be) {
        if (!level.isClientSide && be.soundTimer > 0 && --be.soundTimer == 0) {
            be.setPlaying(true);
        }

        if (be.isPlaying) {
            if (level.isClientSide) {
                if (level.getGameTime() % 20 == 0) {
                    level.addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, 
                        (double)pos.getX() + 0.5, (double)pos.getY() + 0.7, (double)pos.getZ() + 0.5, 
                        (double)level.random.nextInt(24) / 24.0, 0.0, 0.0);
                }
            } else {
                // Server-side: Make mobs "dance" nearby at night if enabled in config
                if (Config.enableBoomboxDancing && level.getGameTime() % 20 == 0 && level.isNight()) {
                    double radius = 10.0;
                    net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(pos).inflate(radius);
                    java.util.List<net.minecraft.world.entity.LivingEntity> entities = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, area, 
                        e -> e instanceof net.minecraft.world.entity.monster.Zombie || e instanceof net.minecraft.world.entity.monster.AbstractSkeleton);
                    
                    for (net.minecraft.world.entity.LivingEntity entity : entities) {
                        // Move them towards the boombox
                        if (entity instanceof net.minecraft.world.entity.Mob mob) {
                            mob.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
                            
                            // If very close, stop and clear target to dance
                            if (entity.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < 4.0) {
                                mob.setTarget(null);
                                mob.getNavigation().stop();
                            }
                        }
                        
                        // Apply a jittery movement/rotation to simulate dancing - increased for "more spin"
                        float jitter = (level.random.nextFloat() - 0.5f) * 120.0f;
                        entity.setYBodyRot(entity.yBodyRot + jitter);
                        entity.setYHeadRot(entity.getYHeadRot() + jitter);
                        
                        if (level.random.nextFloat() < 0.2f) {
                            entity.setDeltaMovement(entity.getDeltaMovement().add(0, 0.25, 0));
                        }
                    }
                }
            }
        }
    }

    public void startSoundTimer(int ticks) {
        soundTimer = cassette.isEmpty() ? 0 : Math.max(0, ticks);
        if (soundTimer > 0) isPlaying = false;
        sync();
    }

    public ItemStack getCassette() {
        return cassette;
    }

    public void setCassette(ItemStack cassette) {
        if (!ItemStack.isSameItemSameComponents(this.cassette, cassette) || cassette.isEmpty()) {
            soundTimer = 0;
            isPlaying = false;
        }
        this.cassette = cassette;
        sync();
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    public UUID getPlaybackId() {
        return playbackId;
    }

    public void setPlaying(boolean playing) {
        soundTimer = 0;
        playing = playing && !cassette.isEmpty();
        if (playing && !isPlaying) playbackId = UUID.randomUUID();
        isPlaying = playing;
        sync();
    }

    private void sync() {
        this.setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (cassette != null && !cassette.isEmpty()) {
            tag.put("Cassette", cassette.save(registries));
        }
        tag.putBoolean("IsPlaying", isPlaying);
        tag.putUUID("PlaybackId", playbackId);
        tag.putInt("SoundTimer", soundTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Cassette")) {
            this.cassette = ItemStack.parse(registries, tag.getCompound("Cassette")).orElse(ItemStack.EMPTY);
        } else {
            this.cassette = ItemStack.EMPTY;
        }
        this.isPlaying = !cassette.isEmpty() && tag.getBoolean("IsPlaying");
        this.soundTimer = cassette.isEmpty() || isPlaying ? 0 : Math.max(0, tag.getInt("SoundTimer"));
        if (tag.hasUUID("PlaybackId")) playbackId = tag.getUUID("PlaybackId");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        // Include position for easier identification on client (e.g. for held items)
        tag.putInt("x", worldPosition.getX());
        tag.putInt("y", worldPosition.getY());
        tag.putInt("z", worldPosition.getZ());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
