//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

// The chrome on implanted mobs: their own model drawn again with a mostly see-through texture of
// plates and parts, and the lights on them drawn again at full brightness.
public final class ChromeLayers {
    private ChromeLayers() {}

    public static class Plating<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
        private final RenderType type;

        public Plating(RenderLayerParent<S, M> parent, ResourceLocation texture) {
            super(parent);
            this.type = RenderTypes.entityCutout(texture);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
            if (state.isInvisible) return;
            collector.order(1).submitModel(getParentModel(), state, pose, type, light,
                    LivingEntityRenderer.getOverlayCoords(state, 0.0f), state.outlineColor);
        }
    }

    public static class Lights<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
        private final RenderType type;

        public Lights(RenderLayerParent<S, M> parent, ResourceLocation texture) {
            super(parent);
            this.type = RenderTypes.eyes(texture);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
            if (state.isInvisible) return;
            collector.order(2).submitModel(getParentModel(), state, pose, type, 0xF00000, OverlayTexture.NO_OVERLAY,
                    state.outlineColor);
        }
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * The chrome on implanted mobs: their own model drawn again with a mostly see-through texture of
 * plates and parts, and the lights on them drawn again at full brightness.
 */
public final class ChromeLayers {
    private ChromeLayers() {}

    public static class Plating<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation texture;

        public Plating(RenderLayerParent<T, M> parent, ResourceLocation texture) {
            super(parent);
            this.texture = texture;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            getParentModel().renderToBuffer(pose, consumer, light, LivingEntityRenderer.getOverlayCoords(entity, 0.0f));
        }
    }

    public static class Lights<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final RenderType type;

        public Lights(RenderLayerParent<T, M> parent, ResourceLocation texture) {
            super(parent);
            this.type = RenderType.eyes(texture);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(type), 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
//?}
