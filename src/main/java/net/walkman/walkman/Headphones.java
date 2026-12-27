package net.walkman.walkman;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.walkman.music.Music;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Music.MODID, value = Dist.CLIENT)
public final class Headphones extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(Music.MODID, "item/headphones"));

    private Headphones(PlayerRenderer renderer) {
        super(renderer);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(MODEL);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new Headphones(renderer));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float walk, float speed, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        boolean main = player.getMainHandItem().is(Music.CASSETTE_PLAYER.get());
        if (!main && !player.getOffhandItem().is(Music.CASSETTE_PLAYER.get())) return;
        HumanoidArm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var model = getParentModel();
        boolean helmet = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        var mc = Minecraft.getInstance();
        pose.pushPose();
        model.head.translateAndRotate(pose);
        HeadphoneCable.onHead(pose, helmet);
        pose.translate(-0.5f, -0.5f, -0.5f);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.solidBlockSheet()),
                null, mc.getModelManager().getModel(MODEL), 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        var local = new PoseStack();
        model.head.translateAndRotate(local);
        HeadphoneCable.onHead(local, helmet);
        Vector3f ear = HeadphoneCable.socket(local, side);
        local.setIdentity();
        model.translateToHand(arm, local);
        HeadphoneCable.arm(local, arm);
        connect(pose, buffers, light, local, ear, side, false, main ? player.getMainHandItem() : player.getOffhandItem(), player);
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
        connect(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), local,
                new Vector3f(side * 0.37f, 0.08f, -0.08f), side, true, event.getItemStack(), player);
    }

    private static void connect(PoseStack pose, MultiBufferSource buffers, int light, PoseStack local, Vector3f ear,
                                int side, boolean first, ItemStack item, AbstractClientPlayer player) {
        var transforms = Minecraft.getInstance().getItemRenderer().getModel(item, player.level(), player, 0).getTransforms();
        var context = first ? (side > 0 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                : (side > 0 ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
        transforms.getTransform(context).apply(side < 0, local);
        HeadphoneCable.draw(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(HeadphoneCable.WHITE)), light,
                ear, HeadphoneCable.jack(local, 0), HeadphoneCable.jack(local, 1.35f), side, first);
    }
}
