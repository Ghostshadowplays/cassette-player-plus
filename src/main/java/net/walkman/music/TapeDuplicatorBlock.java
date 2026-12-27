package net.walkman.music;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.walkman.cassette.CassetteItem;

import java.util.List;

public class TapeDuplicatorBlock extends Block {
    private static final VoxelShape NORTH_SOUTH = Block.box(0.5, 0, 3, 15.5, 6, 13);
    private static final VoxelShape EAST_WEST = Block.box(3, 0, 0.5, 13, 6, 15.5);

    public TapeDuplicatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HorizontalDirectionalBlock.FACING, rotation.rotate(state.getValue(HorizontalDirectionalBlock.FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HorizontalDirectionalBlock.FACING).getAxis() == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
    }

    private static boolean recorded(ItemStack stack) {
        if (!stack.is(Music.CASSETTE.get())) return false;
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (data.getBoolean("IsMixTape")) {
            return !TapeData.tracks(data).isEmpty();
        }
        return CassetteItem.getRecordableId(stack) != null || stack.has(DataComponents.JUKEBOX_PLAYABLE);
    }

    // The master never enters the block. Each server interaction spends exactly one blank.
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack master = player.getMainHandItem();
        if (!recorded(master)) master = player.getOffhandItem();
        if (!recorded(master)) {
            player.displayClientMessage(Component.translatable("message.walkman.needs_tape"), true);
            return InteractionResult.CONSUME;
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack blank = inventory.getItem(i);
            if (!blank.is(Music.BLANK_CASSETTE.get())) continue;
            ItemStack copy = master.copyWithCount(1);
            blank.shrink(1);
            inventory.placeItemBackInInventory(copy);
            inventory.setChanged();
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.7f, 1.2f);
            player.displayClientMessage(Component.translatable("message.walkman.duplicated", master.getHoverName())
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(Component.translatable("message.walkman.needs_blank").withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.walkman.duplicate").withStyle(ChatFormatting.GRAY));
    }
}
