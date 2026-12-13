package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.optics.Trajectory;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The trajectory calculator draws the path of whatever the player is about to shoot or throw, and
 * marks where it lands: red on a living target, yellow on a block.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class TrajectoryRenderer {
    private TrajectoryRenderer() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || !Implants.isActive(player, ModItems.TRAJECTORY_CALCULATOR)) return;

        Trajectory.Ballistics ballistics = null;
        for (InteractionHand hand : InteractionHand.values()) {
            ballistics = Trajectory.ballistics(player, player.getItemInHand(hand));
            if (ballistics != null) break;
        }
        if (ballistics == null) return;
        Trajectory.Path path = Trajectory.simulate(player, ballistics, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (path.points().size() < 2) return;

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Matrix4f matrix = pose.last().pose();
        int color = path.hitEntity() != null ? 0xFFFF4040 : 0xFFFFD040;
        List<Vec3> points = path.points();
        // Skip the first stretch, which runs right through the camera.
        for (int i = 2; i < points.size(); i++) {
            Vec3 a = points.get(i - 1);
            Vec3 b = points.get(i);
            Vec3 normal = b.subtract(a).normalize();
            lines.addVertex(matrix, (float) a.x, (float) a.y, (float) a.z).setColor(color)
                    .setNormal(pose.last(), (float) normal.x, (float) normal.y, (float) normal.z);
            lines.addVertex(matrix, (float) b.x, (float) b.y, (float) b.z).setColor(color)
                    .setNormal(pose.last(), (float) normal.x, (float) normal.y, (float) normal.z);
        }
        if (path.end() != null) {
            Vec3 end = path.end();
            float r = ((color >> 16) & 0xFF) / 255f, g = ((color >> 8) & 0xFF) / 255f, bl = (color & 0xFF) / 255f;
            AABB marker = path.hitEntity() != null ? path.hitEntity().getBoundingBox() : new AABB(end, end).inflate(0.15);
            LevelRenderer.renderLineBox(pose, lines, marker, r, g, bl, 1f);
        }
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }
}
