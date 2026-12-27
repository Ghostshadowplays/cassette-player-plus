package net.walkman.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.walkman.music.BoomboxShoulder;
import net.walkman.music.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerItemInHandLayer.class)
abstract class PlayerItemInHandLayerMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cassettePlayerPlus$carry(LivingEntity player, ItemStack stack, ItemDisplayContext context,
                                           HumanoidArm arm, PoseStack pose, MultiBufferSource buffers,
                                           int light, CallbackInfo callback) {
        if (arm == player.getMainArm() || !stack.is(Music.BOOMBOX_ITEM.get())) return;

        pose.pushPose();
        BoomboxShoulder.position(pose, arm, player.isCrouching(),
                !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty());
        Minecraft.getInstance().getItemRenderer().renderStatic(player, stack, ItemDisplayContext.NONE, false,
                pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        pose.popPose();
        callback.cancel();
    }
}
