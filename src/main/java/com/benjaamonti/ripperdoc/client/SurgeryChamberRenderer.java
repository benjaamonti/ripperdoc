//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

// Draws the robot arms over the table of a Surgery Chamber. They hang folded up while the machine
// waits, come down over the patient when an operation starts, work while it runs and fold back
// up when it ends.
public class SurgeryChamberRenderer implements BlockEntityRenderer<SurgeryChamberBlockEntity, SurgeryChamberRenderer.State> {
    private static final String[] NAMES = {"arm_upper", "arm_lower_glow", "arm_lower_red", "arm_lower_yellow"};
    @SuppressWarnings("unchecked")
    private static final StandaloneModelKey<BlockStateModelPart>[] KEYS = new StandaloneModelKey[NAMES.length];
    static {
        for (int i = 0; i < NAMES.length; i++) {
            String name = "surgery_chamber/" + NAMES[i];
            KEYS[i] = new StandaloneModelKey<>(() -> Ripperdoc.MOD_ID + ":" + name);
        }
    }
    private static final int UPPER = 0;
    private static final int[] EMPTY_TINTS = new int[0];

    // The four arms along the boom: where they hang (pixels from the foot), which way they bend, their tool.
    private static final float[] ARM_Z = {12, 19, 27, 34};
    private static final int[] ARM_SIDE = {-1, 1, -1, 1};
    private static final int[] ARM_TOOL = {0, 1, 0, 2};
    private static final float UPPER_LENGTH = 5;
    private static final int DEPLOY_TICKS = 20;

    public static class State extends BlockEntityRenderState {
        float time;
        // How far the arms are out over the patient: 0 folded up, 1 at work.
        float out;
        Direction facing = Direction.SOUTH;
        int armLight;
    }

    public SurgeryChamberRenderer(BlockEntityRendererProvider.Context context) {}

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        for (int i = 0; i < NAMES.length; i++) {
            event.register(KEYS[i], SimpleUnbakedStandaloneModel.simpleModelWrapper(Ripperdoc.id("block/surgery_chamber/" + NAMES[i])));
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SurgeryChamberBlockEntity chamber, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(chamber, state, partialTick, camera, breakProgress);
        state.out = 0;
        if (chamber.getLevel() == null) return;
        long now = chamber.getLevel().getGameTime();
        state.time = now + partialTick;
        long running = chamber.operatingFor(now);
        long stopped = chamber.stoppedFor(now);
        if (running >= 0) {
            state.out = smooth((running + partialTick) / DEPLOY_TICKS);
        } else if (stopped >= 0 && stopped < DEPLOY_TICKS) {
            state.out = 1 - smooth((stopped + partialTick) / DEPLOY_TICKS);
        }
        state.facing = chamber.getBlockState().getValue(SurgeryChamberBlock.FACING);
        state.armLight = LightCoordsUtil.getLightCoords(chamber.getLevel(), chamber.chamber().part(1, 2, 1));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var models = Minecraft.getInstance().getModelManager();
        BlockStateModelPart upper = models.getStandaloneModel(KEYS[UPPER]);
        float time = state.time;
        float out = state.out;

        pose.pushPose();
        // Same turn as the block models get from the blockstate.
        pose.translate(0.5, 0, 0.5);
        pose.rotate(Axis.YP.rotationDegrees(-facingRotation(state.facing)));
        pose.translate(-0.5, 0, -0.5);
        for (int i = 0; i < ARM_Z.length; i++) {
            int side = ARM_SIDE[i];
            // Folded: the upper segment out at 45 degrees, the lower one hanging straight.
            float restUpper = 45 * side;
            float restLower = -45 * side;
            // At work: reaching down over the table, each arm on its own rhythm.
            float phase = i * 1.7f;
            float workUpper = side * (22 + 8 * Mth.sin(time * 0.21f + phase));
            float workLower = side * (14 * Mth.sin(time * 0.27f + phase * 1.3f) - 10);
            float drop = 1.5f + 1.5f * Mth.sin(time * 0.17f + phase);

            float upperAngle = Mth.lerp(out, restUpper, workUpper);
            float lowerAngle = Mth.lerp(out, restLower, workLower);
            pose.pushPose();
            pose.translate(8 / 16f, (34 - out * drop) / 16f, ARM_Z[i] / 16f);
            pose.rotate(Axis.ZP.rotationDegrees(upperAngle));
            draw(pose, collector, upper, state.armLight);
            pose.translate(0, -UPPER_LENGTH / 16f, 0);
            pose.rotate(Axis.ZP.rotationDegrees(lowerAngle));
            draw(pose, collector, models.getStandaloneModel(KEYS[1 + ARM_TOOL[i]]), state.armLight);
            pose.popPose();
        }
        pose.popPose();
    }

    // Draws an arm piece whose pivot sits at (8, 16, 8) in its model.
    private static void draw(PoseStack pose, SubmitNodeCollector collector, @Nullable BlockStateModelPart model, int light) {
        if (model == null) return;
        pose.pushPose();
        pose.translate(-0.5, -1, -0.5);
        collector.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), EMPTY_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // The y rotation of the block models for this facing.
    private static float facingRotation(Direction facing) {
        return switch (facing) {
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    @Override
    public AABB getRenderBoundingBox(SurgeryChamberBlockEntity chamber) {
        return chamber.chamber().box();
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Draws the robot arms over the table of a Surgery Chamber. They hang folded up while the machine
 * waits, come down over the patient when an operation starts, work while it runs and fold back
 * up when it ends.
 */
public class SurgeryChamberRenderer implements BlockEntityRenderer<SurgeryChamberBlockEntity> {
    static final ModelResourceLocation UPPER = model("arm_upper");
    static final ModelResourceLocation[] LOWER = {model("arm_lower_glow"), model("arm_lower_red"), model("arm_lower_yellow")};

    /** The four arms along the boom: where they hang (pixels from the foot), which way they bend, their tool. */
    private static final float[] ARM_Z = {12, 19, 27, 34};
    private static final int[] ARM_SIDE = {-1, 1, -1, 1};
    private static final int[] ARM_TOOL = {0, 1, 0, 2};
    private static final float UPPER_LENGTH = 5;
    private static final int DEPLOY_TICKS = 20;

    public SurgeryChamberRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(Ripperdoc.id("block/surgery_chamber/" + name));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(UPPER);
        for (ModelResourceLocation lower : LOWER) event.register(lower);
    }

    @Override
    public void render(SurgeryChamberBlockEntity chamber, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (chamber.getLevel() == null) return;
        long now = chamber.getLevel().getGameTime();
        float time = now + partialTick;
        // How far the arms are out over the patient: 0 folded up, 1 at work.
        float out = 0;
        float working = 0;
        long running = chamber.operatingFor(now);
        long stopped = chamber.stoppedFor(now);
        if (running >= 0) {
            working = running + partialTick;
            out = smooth(working / DEPLOY_TICKS);
        } else if (stopped >= 0 && stopped < DEPLOY_TICKS) {
            out = 1 - smooth((stopped + partialTick) / DEPLOY_TICKS);
        }

        Direction facing = chamber.getBlockState().getValue(SurgeryChamberBlock.FACING);
        SurgeryChamberBlock.Machine machine = chamber.chamber();
        int armLight = LevelRenderer.getLightColor(chamber.getLevel(), machine.part(1, 2, 1));
        var models = Minecraft.getInstance().getModelManager();
        BakedModel upper = models.getModel(UPPER);
        VertexConsumer buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());

        pose.pushPose();
        // Same turn as the block models get from the blockstate.
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facingRotation(facing)));
        pose.translate(-0.5, 0, -0.5);
        for (int i = 0; i < ARM_Z.length; i++) {
            int side = ARM_SIDE[i];
            // Folded: the upper segment out at 45 degrees, the lower one hanging straight.
            float restUpper = 45 * side;
            float restLower = -45 * side;
            // At work: reaching down over the table, each arm on its own rhythm.
            float phase = i * 1.7f;
            float workUpper = side * (22 + 8 * Mth.sin(time * 0.21f + phase));
            float workLower = side * (14 * Mth.sin(time * 0.27f + phase * 1.3f) - 10);
            float drop = 1.5f + 1.5f * Mth.sin(time * 0.17f + phase);

            float upperAngle = Mth.lerp(out, restUpper, workUpper);
            float lowerAngle = Mth.lerp(out, restLower, workLower);
            pose.pushPose();
            pose.translate(8 / 16f, (34 - out * drop) / 16f, ARM_Z[i] / 16f);
            pose.mulPose(Axis.ZP.rotationDegrees(upperAngle));
            draw(pose, buffer, upper, armLight, overlay);
            pose.translate(0, -UPPER_LENGTH / 16f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(lowerAngle));
            draw(pose, buffer, models.getModel(LOWER[ARM_TOOL[i]]), armLight, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Draws an arm piece whose pivot sits at (8, 16, 8) in its model. */
    private static void draw(PoseStack pose, VertexConsumer buffer, BakedModel model, int light, int overlay) {
        pose.pushPose();
        pose.translate(-0.5, -1, -0.5);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer()
                .renderModel(pose.last(), buffer, null, model, 1, 1, 1, light, overlay);
        pose.popPose();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The y rotation of the block models for this facing. */
    private static float facingRotation(Direction facing) {
        return switch (facing) {
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    @Override
    public AABB getRenderBoundingBox(SurgeryChamberBlockEntity chamber) {
        return chamber.chamber().box();
    }
}
//?}
