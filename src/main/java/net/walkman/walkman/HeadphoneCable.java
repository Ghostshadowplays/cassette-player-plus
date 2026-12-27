package net.walkman.walkman;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.walkman.music.Music;
import org.joml.Vector3f;

// All attachment points are in player-model space (or hand-camera space for first person).
final class HeadphoneCable {
    static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(Music.MODID, "textures/entity/cable.png");
    private static final float UNIT = 1f / 16;

    static void arm(PoseStack pose, HumanoidArm arm) {
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(arm == HumanoidArm.LEFT ? -UNIT : UNIT, 0.125f, -0.625f);
    }

    // Match ItemInHandRenderer's normal equip and swing animation before the item display transform.
    static void swing(PoseStack pose, int side, float swing, float equip) {
        float f = Mth.sqrt(swing) * Mth.PI;
        float arc = Mth.sin(f);
        pose.translate(side * (0.56f - 0.4f * arc), -0.52f - 0.6f * equip + 0.2f * Mth.sin(2 * f),
                -0.72f - 0.2f * Mth.sin(swing * Mth.PI));
        pose.mulPose(Axis.YP.rotationDegrees(side * (45 - 20 * Mth.sin(swing * swing * Mth.PI))));
        pose.mulPose(Axis.ZP.rotationDegrees(-20 * side * arc));
        pose.mulPose(Axis.XP.rotationDegrees(-80 * arc));
        pose.mulPose(Axis.YP.rotationDegrees(-45 * side));
    }

    static void onHead(PoseStack pose, boolean helmet) {
        pose.translate(0, -4 * UNIT, -0.35f * UNIT);
        float size = helmet ? 1.17f : 1;
        pose.scale(-size, -size, size);
    }

    static Vector3f socket(PoseStack pose, int side) {
        return pose.last().pose().transformPosition(side * 5.875f * UNIT, -3 * UNIT, 0, new Vector3f());
    }

    // Headphone jack centre in the shared player_shell model, relative to its display origin.
    static Vector3f jack(PoseStack pose, float lift) {
        return pose.last().pose().transformPosition(2.875f * UNIT, (6.25f + lift) * UNIT, 0.125f * UNIT, new Vector3f());
    }

    static void draw(PoseStack.Pose pose, VertexConsumer out, int light, Vector3f ear, Vector3f jack,
                     Vector3f plug, int side, boolean firstPerson) {
        Vector3f a = new Vector3f(ear);
        Vector3f b = new Vector3f(ear).add(firstPerson ? 0.23f * side : -0.36f * side,
                firstPerson ? -0.24f : 0.4f, firstPerson ? -0.24f : -0.5f);
        Vector3f c = new Vector3f(plug).add(firstPerson ? 0.14f * side : -0.28f * side,
                firstPerson ? 0.15f : 0.14f, firstPerson ? 0.085f : -0.36f);
        Vector3f prev = a;
        for (int i = 1; i <= 20; i++) {
            float t = i / 20f, u = 1 - t;
            Vector3f point = new Vector3f(a).mul(u * u * u).fma(3 * u * u * t, b)
                    .fma(3 * u * t * t, c).fma(t * t * t, plug);
            segment(pose, out, light, prev, point, firstPerson ? 0.004f : 0.014f, 0xff272937);
            prev = point;
        }
        segment(pose, out, light, plug, jack, firstPerson ? 0.009f : 0.016f, 0xffed683c);
    }

    private static void segment(PoseStack.Pose pose, VertexConsumer out, int light, Vector3f a, Vector3f b,
                                float width, int color) {
        // Three intersecting ribbons keep the cable visible along every viewing axis.
        for (int axis = 0; axis < 3; axis++) {
            float x = axis == 0 ? width : 0, y = axis == 1 ? width : 0, z = axis == 2 ? width : 0;
            vertex(pose, out, light, a, x, y, z, color);
            vertex(pose, out, light, a, -x, -y, -z, color);
            vertex(pose, out, light, b, -x, -y, -z, color);
            vertex(pose, out, light, b, x, y, z, color);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, int light, Vector3f p,
                               float dx, float dy, float dz, int color) {
        out.addVertex(pose, p.x + dx, p.y + dy, p.z + dz).setColor(color).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
