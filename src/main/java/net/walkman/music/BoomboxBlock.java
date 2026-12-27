package net.walkman.music;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.EnumMap;
import java.util.Map;

public class BoomboxBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape SHAPE_NORTH = Shapes.or(
            Block.box(0.5, 0.5, 6, 15.5, 7.5, 10),    // Chassis
            Block.box(1, 1, 5.25, 15, 7.5, 6),        // Speakers and deck
            Block.box(1.25, 0, 6.375, 3.75, 0.5, 9.625),
            Block.box(12.25, 0, 6.375, 14.75, 0.5, 9.625),
            Block.box(3.375, 7.5, 6.625, 12.625, 8.25, 8.125), // Controls
            Block.box(2, 7.5, 7.375, 3, 10, 8.375),   // Handle supports
            Block.box(13, 7.5, 7.375, 14, 10, 8.375),
            Block.box(2, 10, 7.375, 14, 11, 8.375),
            Block.box(4.5, 9.875, 7.25, 11.5, 11.125, 8.5) // Grip
    );

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            SHAPES.put(direction, calculateShape(direction, SHAPE_NORTH));
        }
    }

    private static VoxelShape calculateShape(Direction direction, VoxelShape shape) {
        VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
        shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            switch (direction) {
                case NORTH -> buffer[0] = Shapes.or(buffer[0], Block.box(minX * 16, minY * 16, minZ * 16, maxX * 16, maxY * 16, maxZ * 16));
                case SOUTH -> buffer[0] = Shapes.or(buffer[0], Block.box((1 - maxX) * 16, minY * 16, (1 - maxZ) * 16, (1 - minX) * 16, maxY * 16, (1 - minZ) * 16));
                case WEST -> buffer[0] = Shapes.or(buffer[0], Block.box(minZ * 16, minY * 16, (1 - maxX) * 16, maxZ * 16, maxY * 16, (1 - minX) * 16));
                case EAST -> buffer[0] = Shapes.or(buffer[0], Block.box((1 - maxZ) * 16, minY * 16, minX * 16, (1 - minZ) * 16, maxY * 16, maxX * 16));
            }
        });
        return buffer[0];
    }

    public BoomboxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), SHAPE_NORTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoomboxBlockEntity(pos, state);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof BoomboxBlockEntity boombox) {
                if (boombox.isPlaying() && !boombox.getCassette().isEmpty()) {
                    String boomboxId = "boombox-" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
                    net.walkman.walkman.CassettePlayerSoundHandler.skipTrack(boomboxId);
                }
            }
        }
        super.attack(state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof BoomboxBlockEntity box)) return InteractionResult.PASS;
        ItemStack loaded = box.getCassette();
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                if (!loaded.isEmpty() && !box.isPlaying()) {
                    box.setPlaying(false);
                    box.setCassette(ItemStack.EMPTY);
                    player.getInventory().placeItemBackInInventory(loaded);
                    hint(player, "cassette_ejected");
                } else {
                    ItemStack carried = new ItemStack(this);
                    if (!loaded.isEmpty()) {
                        CompoundTag data = box.saveWithFullMetadata(level.registryAccess());
                        carried.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,
                                net.minecraft.world.item.component.CustomData.of(data));
                        // The carried block owns the tape. Do not also drop it in onRemove.
                        box.setCassette(ItemStack.EMPTY);
                        hint(player, "carry");
                    }
                    level.removeBlock(pos, false);
                    if (player.getMainHandItem().isEmpty()) {
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, carried);
                    } else {
                        player.getInventory().placeItemBackInInventory(carried);
                    }
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                            net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!loaded.isEmpty()) {
            if (!level.isClientSide) {
                box.setPlaying(!box.isPlaying());
                hint(player, box.isPlaying() ? "playing" : "paused");
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack tape = player.getMainHandItem();
        if (!tape.is(Music.CASSETTE.get())) tape = player.getOffhandItem();
        if (!tape.is(Music.CASSETTE.get())) return InteractionResult.PASS;
        if (!level.isClientSide) {
            box.setCassette(tape.split(1));
            box.setPlaying(false);
            box.startSoundTimer(160);
            level.playSound(null, pos, Music.CASSETTE_TAPE_SOUND_EFFECT.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            hint(player, "cassette_inserted", box.getCassette().getHoverName());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void hint(Player player, String key, Object... args) {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.walkman." + key, args), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        for (String key : new String[]{"controls_hint", "boombox_carry", "boombox_eject", "boombox_shoulder"}) {
            tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.walkman." + key).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof BoomboxBlockEntity boombox) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), boombox.getCassette());
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return createTickerHelper(type, Music.BOOMBOX_BE.get(), BoomboxBlockEntity::tick);
    }

    @SuppressWarnings("unchecked")
    protected static <E extends BlockEntity, A extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<A> createTickerHelper(net.minecraft.world.level.block.entity.BlockEntityType<A> p_152133_, net.minecraft.world.level.block.entity.BlockEntityType<E> p_152134_, net.minecraft.world.level.block.entity.BlockEntityTicker<? super E> p_152135_) {
        return p_152134_ == p_152133_ ? (net.minecraft.world.level.block.entity.BlockEntityTicker<A>)p_152135_ : null;
    }
}
