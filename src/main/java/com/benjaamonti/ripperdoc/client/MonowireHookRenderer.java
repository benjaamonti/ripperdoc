//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.grapple.MonowireHook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// Draws the monowire: a glowing filament from the wrist to a small claw-shaped tip.
//
// The way the line is placed between the hand and the tip is adapted from Yori3o's Grappling
// Hooks by yori3o (MIT), which in turn follows the vanilla fishing line.
public class MonowireHookRenderer extends EntityRenderer<MonowireHook, MonowireHookRenderer.State> {
    private static final ResourceLocation LINE = Ripperdoc.id("textures/entity/monowire_line.png");
    private static final ResourceLocation TIP = Ripperdoc.id("textures/entity/monowire_hook.png");
    private static final RenderType TIP_TYPE = RenderTypes.entityCutout(TIP);
    private static final RenderType LINE_TYPE = RenderTypes.entityTranslucentEmissive(LINE);
    private static final float LINE_WIDTH = 0.05f;
    private static final float TIP_SIZE = 0.09f;

    public static class State extends EntityRenderState {
        // From the tip to the hand; null when the hook has no owner to draw it to.
        Vec3 cable;
    }

    public MonowireHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected boolean affectedByCulling(MonowireHook hook) {
        return false;
    }

    @Override
    public void extractRenderState(MonowireHook hook, State state, float partialTicks) {
        super.extractRenderState(hook, state, partialTicks);
        Player player = hook.playerOwner();
        state.cable = player == null ? null
                : handPosition(player, partialTicks, entityRenderDispatcher).subtract(hook.getPosition(partialTicks));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cable == null) return;
        float length = (float) state.cable.length();
        if (length < 1.0e-3) return;
        Vec3 dir = state.cable.normalize();
        float pitch = (float) Math.acos(Mth.clamp(dir.y, -1, 1));
        float yawAngle = (float) Math.atan2(dir.z, dir.x);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - yawAngle));
        poseStack.mulPose(Axis.XP.rotation(pitch));

        // The tip: a small box pointing back along the line.
        int tipLight = state.lightCoords;
        collector.submitCustomGeometry(poseStack, TIP_TYPE, (pose, buffer) -> box(buffer, pose, TIP_SIZE, TIP_SIZE * 2.2f, tipLight));

        // The filament: two crossed strips, lit as if it glows.
        float repeat = length * 4.0f;
        int light = LightCoordsUtil.FULL_BRIGHT;
        collector.submitCustomGeometry(poseStack, LINE_TYPE, (pose, line) -> {
            vertex(line, pose, -LINE_WIDTH, length, 0, 0.5f, repeat, light);
            vertex(line, pose, -LINE_WIDTH, 0, 0, 0.5f, 0, light);
            vertex(line, pose, LINE_WIDTH, 0, 0, 0, 0, light);
            vertex(line, pose, LINE_WIDTH, length, 0, 0, repeat, light);
            vertex(line, pose, 0, length, LINE_WIDTH, 1, repeat, light);
            vertex(line, pose, 0, 0, LINE_WIDTH, 1, 0, light);
            vertex(line, pose, 0, 0, -LINE_WIDTH, 0.5f, 0, light);
            vertex(line, pose, 0, length, -LINE_WIDTH, 0.5f, repeat, light);
        });

        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    // A box centered on the line, half wide and running reach toward the hand.
    private static void box(VertexConsumer buffer, PoseStack.Pose pose, float half, float reach, int light) {
        float x0 = -half, x1 = half, z0 = -half, z1 = half, y0 = -half, y1 = reach;
        // Sides (u 0..0.5 of the texture), then the two ends (u 0.5..1).
        quad(buffer, pose, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 0.5f, 1, 0, 0, 1);
        quad(buffer, pose, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, 0.5f, 1, 0, 0, -1);
        quad(buffer, pose, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0, 0, 0.5f, 1, 1, 0, 0);
        quad(buffer, pose, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0, 0, 0.5f, 1, -1, 0, 0);
        quad(buffer, pose, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.5f, 0, 1, 0.5f, 0, -1, 0);
        quad(buffer, pose, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0.5f, 0.5f, 1, 1, 0, 1, 0);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int light,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1, float nx, float ny, float nz) {
        corner(buffer, pose, ax, ay, az, u0, v1, light, nx, ny, nz);
        corner(buffer, pose, bx, by, bz, u1, v1, light, nx, ny, nz);
        corner(buffer, pose, cx, cy, cz, u1, v0, light, nx, ny, nz);
        corner(buffer, pose, dx, dy, dz, u0, v0, light, nx, ny, nz);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light, float nx, float ny, float nz) {
        buffer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light) {
        corner(buffer, pose, x, y, z, u, v, light, 0, 1, 0);
    }

    // Where the line leaves the player's wrist, in first or third person.
    static Vec3 handPosition(Player player, float partialTicks, EntityRenderDispatcher dispatcher) {
        int armSign = Grapple.arm(player) == HumanoidArm.RIGHT ? 1 : -1;
        if (dispatcher.options.getCameraType().isFirstPerson() && player == Minecraft.getInstance().player) {
            float fov = dispatcher.options.fov().get().intValue();
            double fovScale = 960.0 / fov;
            float swing = Mth.sin(Mth.sqrt(player.getSwingAnimation(partialTicks)) * Mth.PI);
            Vec3 base = dispatcher.camera.getNearPlane(fov).getPointOnPlane(armSign * 0.825f, -0.5f).scale(fovScale);
            Quaternionf rotation = new Quaternionf(dispatcher.camera.rotation());
            Vector3f v = new Vector3f((float) base.x, (float) base.y, (float) base.z);
            v.rotate(new Quaternionf(rotation).conjugate());
            v.rotate(new Quaternionf().rotateY(swing * 0.5f).rotateX(-swing * 0.7f));
            v.rotate(rotation);
            return player.getEyePosition(partialTicks).add(v.x, v.y, v.z);
        }
        float bodyYaw = Mth.lerp(partialTicks, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        float scale = player.getScale();
        double side = armSign * 0.35 * scale;
        double forward = 0.4 * scale;
        float crouch = player.isCrouching() ? -0.1875f : 0.0f;
        return player.getEyePosition(partialTicks).add(-cos * side - sin * forward, crouch - 0.55 * scale, -sin * side + cos * forward);
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.grapple.MonowireHook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws the monowire: a glowing filament from the wrist to a small claw-shaped tip.
 *
 * <p>The way the line is placed between the hand and the tip is adapted from Yori3o's Grappling
 * Hooks by yori3o (MIT), which in turn follows the vanilla fishing line.
 */
public class MonowireHookRenderer extends EntityRenderer<MonowireHook> {
    private static final ResourceLocation LINE = Ripperdoc.id("textures/entity/monowire_line.png");
    private static final ResourceLocation TIP = Ripperdoc.id("textures/entity/monowire_hook.png");
    private static final float LINE_WIDTH = 0.05f;
    private static final float TIP_SIZE = 0.09f;

    public MonowireHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MonowireHook hook, float yaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        Player player = hook.playerOwner();
        if (player == null) return;

        Vec3 hand = handPosition(player, partialTicks, entityRenderDispatcher);
        Vec3 tip = new Vec3(
                Mth.lerp(partialTicks, hook.xo, hook.getX()),
                Mth.lerp(partialTicks, hook.yo, hook.getY()),
                Mth.lerp(partialTicks, hook.zo, hook.getZ()));
        Vec3 cable = hand.subtract(tip);
        float length = (float) cable.length();
        if (length < 1.0e-3) return;
        Vec3 dir = cable.normalize();
        float pitch = (float) Math.acos(Mth.clamp(dir.y, -1, 1));
        float yawAngle = (float) Math.atan2(dir.z, dir.x);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - yawAngle));
        poseStack.mulPose(Axis.XP.rotation(pitch));

        // The tip: a small box pointing back along the line.
        VertexConsumer tipBuffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TIP));
        box(tipBuffer, poseStack.last(), TIP_SIZE, TIP_SIZE * 2.2f, packedLight);

        // The filament: two crossed strips, lit as if it glows.
        float repeat = length * 4.0f;
        VertexConsumer line = buffers.getBuffer(RenderType.entityTranslucentEmissive(LINE));
        PoseStack.Pose pose = poseStack.last();
        int light = LightTexture.FULL_BRIGHT;
        vertex(line, pose, -LINE_WIDTH, length, 0, 0.5f, repeat, light);
        vertex(line, pose, -LINE_WIDTH, 0, 0, 0.5f, 0, light);
        vertex(line, pose, LINE_WIDTH, 0, 0, 0, 0, light);
        vertex(line, pose, LINE_WIDTH, length, 0, 0, repeat, light);
        vertex(line, pose, 0, length, LINE_WIDTH, 1, repeat, light);
        vertex(line, pose, 0, 0, LINE_WIDTH, 1, 0, light);
        vertex(line, pose, 0, 0, -LINE_WIDTH, 0.5f, 0, light);
        vertex(line, pose, 0, length, -LINE_WIDTH, 0.5f, repeat, light);

        poseStack.popPose();
        super.render(hook, yaw, partialTicks, poseStack, buffers, packedLight);
    }

    /** A box centered on the line, {@code half} wide and running {@code reach} toward the hand. */
    private static void box(VertexConsumer buffer, PoseStack.Pose pose, float half, float reach, int light) {
        float x0 = -half, x1 = half, z0 = -half, z1 = half, y0 = -half, y1 = reach;
        // Sides (u 0..0.5 of the texture), then the two ends (u 0.5..1).
        quad(buffer, pose, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 0.5f, 1, 0, 0, 1);
        quad(buffer, pose, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, 0.5f, 1, 0, 0, -1);
        quad(buffer, pose, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0, 0, 0.5f, 1, 1, 0, 0);
        quad(buffer, pose, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0, 0, 0.5f, 1, -1, 0, 0);
        quad(buffer, pose, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.5f, 0, 1, 0.5f, 0, -1, 0);
        quad(buffer, pose, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0.5f, 0.5f, 1, 1, 0, 1, 0);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int light,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1, float nx, float ny, float nz) {
        corner(buffer, pose, ax, ay, az, u0, v1, light, nx, ny, nz);
        corner(buffer, pose, bx, by, bz, u1, v1, light, nx, ny, nz);
        corner(buffer, pose, cx, cy, cz, u1, v0, light, nx, ny, nz);
        corner(buffer, pose, dx, dy, dz, u0, v0, light, nx, ny, nz);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light, float nx, float ny, float nz) {
        buffer.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light) {
        corner(buffer, pose, x, y, z, u, v, light, 0, 1, 0);
    }

    /** Where the line leaves the player's wrist, in first or third person. */
    static Vec3 handPosition(Player player, float partialTicks, EntityRenderDispatcher dispatcher) {
        int armSign = Grapple.arm(player) == HumanoidArm.RIGHT ? 1 : -1;
        if (dispatcher.options.getCameraType().isFirstPerson() && player == Minecraft.getInstance().player) {
            double fovScale = 960.0 / dispatcher.options.fov().get();
            float swing = Mth.sin(Mth.sqrt(player.getAttackAnim(partialTicks)) * Mth.PI);
            Vec3 base = dispatcher.camera.getNearPlane().getPointOnPlane(armSign * 0.825f, -0.5f).scale(fovScale);
            Quaternionf rotation = new Quaternionf(dispatcher.camera.rotation());
            Vector3f v = new Vector3f((float) base.x, (float) base.y, (float) base.z);
            v.rotate(new Quaternionf(rotation).conjugate());
            v.rotate(new Quaternionf().rotateY(swing * 0.5f).rotateX(-swing * 0.7f));
            v.rotate(rotation);
            return player.getEyePosition(partialTicks).add(v.x, v.y, v.z);
        }
        float bodyYaw = Mth.lerp(partialTicks, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        float scale = player.getScale();
        double side = armSign * 0.35 * scale;
        double forward = 0.4 * scale;
        float crouch = player.isCrouching() ? -0.1875f : 0.0f;
        return player.getEyePosition(partialTicks).add(-cos * side - sin * forward, crouch - 0.55 * scale, -sin * side + cos * forward);
    }

    @Override
    public ResourceLocation getTextureLocation(MonowireHook hook) {
        return TIP;
    }
}
//?}
