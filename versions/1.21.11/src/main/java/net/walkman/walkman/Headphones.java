package net.walkman.walkman;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.walkman.music.Music;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Music.MODID, value = Dist.CLIENT)
public final class Headphones extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(Music.MODID, "headphones");

    private Headphones(AvatarRenderer<AbstractClientPlayer> renderer) {
        super(renderer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) renderer.addLayer(new Headphones(renderer));
        }
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector buffers, int light, AvatarRenderState player,
                       float yaw, float pitch) {
        if (player.isInvisible || player.isSpectator) return;
        boolean right = player.rightHandItemStack.is(Music.CASSETTE_PLAYER.get());
        boolean left = player.leftHandItemStack.is(Music.CASSETTE_PLAYER.get());
        if (!right && !left) return;
        HumanoidArm arm = right && left ? player.mainArm : right ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var model = getParentModel();
        boolean helmet = !player.headEquipment.isEmpty();
        var mc = Minecraft.getInstance();
        var headphones = new ItemStack(Music.CASSETTE_PLAYER.get());
        headphones.set(DataComponents.ITEM_MODEL, MODEL);
        var state = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(state, headphones, ItemDisplayContext.NONE, mc.level, null, 0);
        pose.pushPose();
        model.head.translateAndRotate(pose);
        HeadphoneCable.onHead(pose, helmet);
        state.submit(pose, buffers, light, OverlayTexture.NO_OVERLAY, player.outlineColor);
        pose.popPose();

        var local = new PoseStack();
        model.head.translateAndRotate(local);
        HeadphoneCable.onHead(local, helmet);
        Vector3f ear = HeadphoneCable.socket(local, side);
        local.setIdentity();
        model.translateToHand(player, arm, local);
        HeadphoneCable.arm(local, arm);
        connect(pose, buffers, light, local, ear, side, false);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !event.getItemStack().is(Music.CASSETTE_PLAYER.get()) || player.isInvisible()) return;
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        if (!main && player.getMainHandItem().is(Music.CASSETTE_PLAYER.get())) return;
        int side = main == (player.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1;
        var local = new PoseStack();
        HeadphoneCable.swing(local, side, event.getSwingProgress(), event.getEquipProgress());
        connect(event.getPoseStack(), event.getSubmitNodeCollector(), event.getPackedLight(), local,
                new Vector3f(side * 0.37f, 0.08f, -0.08f), side, true);
    }

    private static void connect(PoseStack pose, SubmitNodeCollector buffers, int light, PoseStack local, Vector3f ear,
                                int side, boolean first) {
        // 1.21.11 stores these transforms inside private item render layers. Mirror player_shell.json.
        float radians = (float) Math.PI / 180;
        if (first) {
            local.translate(side * 0.15f / 16, 2.75f / 16, -1.75f / 16);
            local.mulPose(new org.joml.Quaternionf().rotationXYZ(-14 * radians, side * 126 * radians, -4 * side * radians));
            local.scale(0.51f, 0.51f, 0.51f);
        } else {
            local.translate(0, 1.5f / 16, 1f / 16);
            local.mulPose(new org.joml.Quaternionf().rotationXYZ(82 * radians, side * -15 * radians, 0));
            local.scale(0.55f, 0.55f, 0.55f);
        }
        Vector3f jack = HeadphoneCable.jack(local, 0);
        Vector3f plug = HeadphoneCable.jack(local, 1.35f);
        buffers.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(HeadphoneCable.WHITE),
                (transform, out) -> HeadphoneCable.draw(transform, out, light, ear, jack, plug, side, first));
    }
}
