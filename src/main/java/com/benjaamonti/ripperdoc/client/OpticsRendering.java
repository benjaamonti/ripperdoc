//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.mojang.blaze3d.vertex.PoseStack;
import javax.annotation.Nullable;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

// Draws cybereyes that change the face (monovision and the multioptics) over the player's head,
// with a glowing pass when they are powered.
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class OpticsRendering {
    private OpticsRendering() {}

    // The face texture for a set of eyes, or null if they don't change the face.
    @Nullable
    public static Identifier texture(ImplantItem eyes) {
        String path = BuiltInRegistries.ITEM.getKey(eyes).getPath();
        if (!path.equals("monovision") && !path.startsWith("multioptics_")) return null;
        return Ripperdoc.id("textures/entity/optics/" + path + ".png");
    }

    public static Identifier glow(Identifier texture) {
        return texture.withPath(path -> path.replace(".png", "_glow.png"));
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
            if (renderer == null) continue;
            // Only the head and its outer layer, in the pose of the player's head.
            PlayerModel head = CyberlimbRendering.masked(event, skin, (model, state) -> model.head.visible = model.hat.visible = true);
            renderer.addLayer(new Layer(renderer, head));
        }
    }

    public static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PlayerModel head;

        public Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, PlayerModel head) {
            super(parent);
            this.head = head;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (state.isInvisible) return;
            Player player = CyberlimbRendering.player(state);
            if (player == null) return;
            ImplantItem eyes = Implants.cyberlimb(player, Essential.EYES, false);
            Identifier texture = eyes == null ? null : texture(eyes);
            if (texture == null) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
            collector.submitModel(head, state, poseStack, RenderTypes.entityCutout(texture), light, overlay, state.outlineColor);
            if (Implants.cyberlimb(player, Essential.EYES, true) != null) {
                collector.order(1).submitModel(head, state, poseStack, RenderTypes.eyes(glow(texture)), LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws monovision and multioptics on the player's face. The lenses glow while the eyes have power.
 * Plain cybereyes leave the face as it is.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class OpticsRendering {
    private OpticsRendering() {}

    /** The face texture for a set of eyes, or null if they don't change the face. */
    @Nullable
    public static ResourceLocation texture(ImplantItem eyes) {
        String path = BuiltInRegistries.ITEM.getKey(eyes).getPath();
        if (!path.equals("monovision") && !path.startsWith("multioptics_")) return null;
        return Ripperdoc.id("textures/entity/optics/" + path + ".png");
    }

    public static ResourceLocation glow(ResourceLocation texture) {
        return texture.withPath(path -> path.replace(".png", "_glow.png"));
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new Layer(renderer));
        }
    }

    public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible()) return;
            ImplantItem eyes = Implants.cyberlimb(player, Essential.EYES, false);
            ResourceLocation texture = eyes == null ? null : texture(eyes);
            if (texture == null) return;
            PlayerModel<AbstractClientPlayer> model = getParentModel();
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0f);
            renderHead(model, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
            if (Implants.cyberlimb(player, Essential.EYES, true) != null) {
                renderHead(model, poseStack, buffer.getBuffer(RenderType.eyes(glow(texture))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }

        private static void renderHead(PlayerModel<AbstractClientPlayer> model, PoseStack poseStack,
                                       VertexConsumer consumer, int light, int overlay) {
            for (ModelPart part : new ModelPart[] {model.head, model.hat}) {
                boolean visible = part.visible;
                part.visible = true;
                part.render(poseStack, consumer, light, overlay);
                part.visible = visible;
            }
        }
    }
}
//?}
