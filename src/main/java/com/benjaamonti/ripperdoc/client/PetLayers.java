//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.pet.PetCyberware;
import com.benjaamonti.ripperdoc.pet.PetImplant;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

// Draws the implants a wolf or cat has had put in: plates, a jaw, leg servos, a nanite canister.
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class PetLayers {
    private static final ContextKey<PetCyberware> CYBERWARE = new ContextKey<>(Ripperdoc.id("pet_cyberware"));

    private PetLayers() {}

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        add(event.getRenderer(EntityType.WOLF), "wolf");
        add(event.getRenderer(EntityType.CAT), "cat");
    }

    @SubscribeEvent
    public static void renderStates(RegisterRenderStateModifiersEvent event) {
        event.<LivingEntity, LivingEntityRenderState>registerEntityModifier(WolfRenderer.class, PetLayers::capture);
        event.<LivingEntity, LivingEntityRenderState>registerEntityModifier(CatRenderer.class, PetLayers::capture);
    }

    private static void capture(LivingEntity pet, LivingEntityRenderState state) {
        state.setRenderData(CYBERWARE, pet.hasData(ModAttachments.PET_CYBERWARE) ? pet.getData(ModAttachments.PET_CYBERWARE) : null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer, String species) {
        if (renderer instanceof LivingEntityRenderer living) living.addLayer(new Layer(living, species));
    }

    public static final class Layer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
        private final Map<PetImplant, RenderType> plating = new EnumMap<>(PetImplant.class);
        private final Map<PetImplant, RenderType> lights = new EnumMap<>(PetImplant.class);

        public Layer(RenderLayerParent<S, M> parent, String species) {
            super(parent);
            for (PetImplant implant : PetImplant.values()) {
                String path = "textures/entity/pet/" + species + "/" + implant.getSerializedName();
                plating.put(implant, RenderTypes.entityCutout(Ripperdoc.id(path + ".png")));
                lights.put(implant, RenderTypes.eyes(Ripperdoc.id(path + "_lights.png")));
            }
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
            PetCyberware cyberware = state.getRenderData(CYBERWARE);
            if (state.isInvisible || cyberware == null) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0f);
            M model = getParentModel();
            // In enum order, so the canister sits on top of the plating.
            for (PetImplant implant : PetImplant.values()) {
                if (!cyberware.has(implant)) continue;
                collector.order(1).submitModel(model, state, pose, plating.get(implant), light, overlay, state.outlineColor);
                collector.order(2).submitModel(model, state, pose, lights.get(implant), 0xF00000, OverlayTexture.NO_OVERLAY,
                        state.outlineColor);
            }
        }
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.pet.PetCyberware;
import com.benjaamonti.ripperdoc.pet.PetImplant;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the implants a wolf or cat has had put in: plates, a jaw, leg servos, a nanite canister. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class PetLayers {
    private PetLayers() {}

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        add(event.getRenderer(EntityType.WOLF), "wolf");
        add(event.getRenderer(EntityType.CAT), "cat");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer, String species) {
        if (renderer instanceof LivingEntityRenderer living) living.addLayer(new Layer(living, species));
    }

    public static final class Layer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final Map<PetImplant, RenderType> plating = new EnumMap<>(PetImplant.class);
        private final Map<PetImplant, RenderType> lights = new EnumMap<>(PetImplant.class);

        public Layer(RenderLayerParent<T, M> parent, String species) {
            super(parent);
            for (PetImplant implant : PetImplant.values()) {
                String path = "textures/entity/pet/" + species + "/" + implant.getSerializedName();
                plating.put(implant, RenderType.entityCutoutNoCull(Ripperdoc.id(path + ".png")));
                lights.put(implant, RenderType.eyes(Ripperdoc.id(path + "_lights.png")));
            }
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || !entity.hasData(ModAttachments.PET_CYBERWARE)) return;
            PetCyberware cyberware = entity.getData(ModAttachments.PET_CYBERWARE);
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0f);
            M model = getParentModel();
            // In enum order, so the canister sits on top of the plating.
            for (PetImplant implant : PetImplant.values()) {
                if (!cyberware.has(implant)) continue;
                model.renderToBuffer(pose, buffers.getBuffer(plating.get(implant)), light, overlay);
                model.renderToBuffer(pose, buffers.getBuffer(lights.get(implant)), 0xF00000, OverlayTexture.NO_OVERLAY);
            }
        }
    }
}
//?}
