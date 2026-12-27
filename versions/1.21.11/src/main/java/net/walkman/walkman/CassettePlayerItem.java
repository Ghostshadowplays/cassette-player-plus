package net.walkman.walkman;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CassettePlayerItem extends Item {

    public CassettePlayerItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.walkman.player").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, p) -> new CassettePlayerMenu(containerId, playerInventory, stack),
                stack.getHoverName()
            ), buf -> buf.writeBoolean(hand == InteractionHand.MAIN_HAND));
        }

        return InteractionResult.SUCCESS;
    }

}
