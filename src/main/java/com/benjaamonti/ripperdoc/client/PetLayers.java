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
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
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
