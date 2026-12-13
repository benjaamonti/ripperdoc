//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cannon.Missile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

// Draws a missile as its item, nose first along its flight: the item's diagonal is turned to point
// forward, and it's drawn twice, crossed, so it reads from any side. The exhaust glows.
public class MissileRenderer extends EntityRenderer<Missile, MissileRenderer.State> {
    private final ItemModelResolver items;

    public static class State extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float yRot;
        float xRot;
        float scale;
        boolean hidden;
    }

    public MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Missile missile, State state, float partialTicks) {
        super.extractRenderState(missile, state, partialTicks);
        // Like thrown items, skip the first ticks right in front of the shooter's eyes.
        state.hidden = missile.tickCount < 3 && entityRenderDispatcher.camera.entity().distanceToSqr(missile) < 12.25;
        state.yRot = Mth.lerp(partialTicks, missile.yRotO, missile.getYRot());
        state.xRot = Mth.lerp(partialTicks, missile.xRotO, missile.getXRot());
        state.scale = missile.isMini() ? 0.55f : 0.9f;
        items.updateForNonLiving(state.item, missile.getItem(), ItemDisplayContext.NONE, missile);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.hidden) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0f));
        pose.mulPose(Axis.ZP.rotationDegrees(state.xRot));
        pose.scale(state.scale, state.scale, state.scale);
        // The item is drawn with its nose in the top right corner; turn that corner forward (+X).
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0f));
        for (int i = 0; i < 2; i++) {
            state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.mulPose(Axis.XP.rotationDegrees(90.0f));
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    @Override
    protected int getBlockLightLevel(Missile missile, BlockPos pos) {
        return 15;
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.cannon.Missile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Draws a missile as its item, nose first along its flight: the item's diagonal is turned to point
 * forward, and it's drawn twice, crossed, so it reads from any side. The exhaust glows.
 */
public class MissileRenderer extends EntityRenderer<Missile> {
    private final ItemRenderer items;

    public MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(Missile missile, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        // Like thrown items, skip the first ticks right in front of the shooter's eyes.
        if (missile.tickCount < 3 && entityRenderDispatcher.camera.getEntity().distanceToSqr(missile) < 12.25) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, missile.yRotO, missile.getYRot()) - 90.0f));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, missile.xRotO, missile.getXRot())));
        float scale = missile.isMini() ? 0.55f : 0.9f;
        pose.scale(scale, scale, scale);
        // The item is drawn with its nose in the top right corner; turn that corner forward (+X).
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0f));
        for (int i = 0; i < 2; i++) {
            items.renderStatic(missile.getItem(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    missile.level(), missile.getId());
            pose.mulPose(Axis.XP.rotationDegrees(90.0f));
        }
        pose.popPose();
        super.render(missile, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    protected int getBlockLightLevel(Missile missile, BlockPos pos) {
        return 15;
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(Missile missile) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
//?}
