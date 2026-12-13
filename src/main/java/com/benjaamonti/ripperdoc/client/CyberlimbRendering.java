package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.implant.Implants;
import javax.annotation.Nullable;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Draws installed cyberarms and cyberlegs over the player's own skin, in third and first person. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class CyberlimbRendering {
    public static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs.png");
    public static final ResourceLocation COPPER_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_copper.png");
    public static final ResourceLocation TITANIUM_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_titanium.png");
    public static final ResourceLocation IRIDIUM_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_iridium.png");
    public static final ModelLayerLocation WIDE = new ModelLayerLocation(Ripperdoc.id("cyberlimbs"), "main");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(Ripperdoc.id("cyberlimbs_slim"), "main");

    private static final Map<PlayerSkin.Model, PlayerModel<AbstractClientPlayer>> MODELS = new EnumMap<>(PlayerSkin.Model.class);

    private CyberlimbRendering() {}

    /** Which limbs are metal, and how each one is built (null for flesh). */
    public record Limbs(@Nullable LimbTier leftArm, @Nullable LimbTier rightArm,
                        @Nullable LimbTier leftLeg, @Nullable LimbTier rightLeg) {
        public boolean any() {
            return leftArm != null || rightArm != null || leftLeg != null || rightLeg != null;
        }

        public static Limbs of(Player player) {
            return new Limbs(tier(player, Essential.LEFT_ARM), tier(player, Essential.RIGHT_ARM),
                    tier(player, Essential.LEFT_LEG), tier(player, Essential.RIGHT_LEG));
        }

        @Nullable
        private static LimbTier tier(Player player, Essential limb) {
            ImplantItem implant = Implants.cyberlimb(player, limb, false);
            return implant == null ? null : LimbTier.of(implant);
        }
    }

    public static ResourceLocation texture(LimbTier tier) {
        return switch (tier) {
            case COPPER -> COPPER_TEXTURE;
            case IRON -> TEXTURE;
            case TITANIUM -> TITANIUM_TEXTURE;
            case IRIDIUM -> IRIDIUM_TEXTURE;
        };
    }

    @EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(WIDE, () -> LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64));
            event.registerLayerDefinition(SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64));
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            MODELS.clear();
            for (PlayerSkin.Model skin : event.getSkins()) {
                boolean slim = skin == PlayerSkin.Model.SLIM;
                PlayerModel<AbstractClientPlayer> model = new PlayerModel<>(event.getEntityModels().bakeLayer(slim ? SLIM : WIDE), slim);
                MODELS.put(skin, model);
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new Layer(renderer, model));
                }
            }
        }
    }

    /** Hides the skin's own arms and legs where metal ones will be drawn. */
    @SubscribeEvent
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        Limbs limbs = Limbs.of(event.getEntity());
        if (!limbs.any()) return;
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (limbs.leftArm() != null) model.leftArm.visible = model.leftSleeve.visible = false;
        if (limbs.rightArm() != null) model.rightArm.visible = model.rightSleeve.visible = false;
        if (limbs.leftLeg() != null) model.leftLeg.visible = model.leftPants.visible = false;
        if (limbs.rightLeg() != null) model.rightLeg.visible = model.rightPants.visible = false;
    }

    /** The arm seen in first person. */
    @SubscribeEvent
    public static void onArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        Limbs limbs = Limbs.of(player);
        boolean left = event.getArm() == HumanoidArm.LEFT;
        LimbTier tier = left ? limbs.leftArm() : limbs.rightArm();
        if (tier == null) return;
        PlayerModel<AbstractClientPlayer> model = MODELS.get(player.getSkin().model());
        if (model == null) return;
        event.setCanceled(true);

        model.setAllVisible(false);
        model.attackTime = 0f;
        model.crouching = false;
        model.swimAmount = 0f;
        model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.visible = true;
        arm.xRot = 0f;
        arm.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.entitySolid(texture(tier))),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY);

        // The arm weapons follow the arm, as on the model.
        ModelPart sleeve = left ? model.leftSleeve : model.rightSleeve;
        sleeve.copyFrom(arm);
        LimbAttachments.knuckles(player, event.getArm(), sleeve, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        event.getPoseStack().pushPose();
        arm.translateAndRotate(event.getPoseStack());
        LimbAttachments.render(player, event.getArm(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), true);
        event.getPoseStack().popPose();
    }

    /** Draws the metal limbs in the pose of the player's own model. */
    public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private final PlayerModel<AbstractClientPlayer> model;

        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, PlayerModel<AbstractClientPlayer> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible()) return;
            Limbs limbs = Limbs.of(player);
            if (!limbs.any()) return;
            getParentModel().copyPropertiesTo(model);
            int overlay = LivingEntityRenderer.getOverlayCoords(player, 0f);
            // One pass per build, so each limb gets its own finish.
            for (LimbTier tier : LimbTier.values()) {
                model.setAllVisible(false);
                model.leftArm.visible = limbs.leftArm() == tier;
                model.rightArm.visible = limbs.rightArm() == tier;
                model.leftLeg.visible = limbs.leftLeg() == tier;
                model.rightLeg.visible = limbs.rightLeg() == tier;
                if (!model.leftArm.visible && !model.rightArm.visible && !model.leftLeg.visible && !model.rightLeg.visible) continue;
                model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(tier))), light, overlay);
            }
        }
    }
}
