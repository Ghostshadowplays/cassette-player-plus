package net.walkman.music;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.entity.HumanoidArm;

/** The caller supplies the player pose before Minecraft applies the swinging arm transform. */
public final class BoomboxShoulder {
    private BoomboxShoulder() {}

    public static void position(PoseStack pose, HumanoidArm arm, boolean crouching, boolean helmet, boolean chestplate) {
        int side = arm == HumanoidArm.LEFT ? 1 : -1;
        // Player-model pixels. Crouching lowers the shoulders by 3.2, and the
        // chassis bottom between the two feet is 7.5 below the item origin.
        float height = (crouching ? 3.2f : 0) - 7.5f - (chestplate ? 1 : 0);
        float offset = helmet ? 8.25f : 7.625f;
        pose.translate(side * offset / 16, height / 16, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-side * 78));
        pose.scale(-1, -1, 1);
    }
}
