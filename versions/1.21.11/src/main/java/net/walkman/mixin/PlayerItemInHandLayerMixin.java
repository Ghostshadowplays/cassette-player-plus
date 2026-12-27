package net.walkman.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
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
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void cassettePlayerPlus$carry(AvatarRenderState player, ItemStackRenderState handState,
                                           ItemStack stack, HumanoidArm arm, PoseStack pose,
                                           SubmitNodeCollector buffers, int light, CallbackInfo callback) {
        if (arm == player.mainArm || !stack.is(Music.BOOMBOX_ITEM.get())) return;

        // The cached hand state already has the handle-grip transform baked into it.
        var mc = Minecraft.getInstance();
        var carried = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(carried, stack, ItemDisplayContext.NONE, mc.level, null, 0);
        pose.pushPose();
        BoomboxShoulder.position(pose, arm, player.isCrouching,
                !player.headEquipment.isEmpty(), !player.chestEquipment.isEmpty());
        carried.submit(pose, buffers, light, OverlayTexture.NO_OVERLAY, player.outlineColor);
        pose.popPose();
        callback.cancel();
    }
}
