package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModItems;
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
    public static final ModelLayerLocation WIDE = new ModelLayerLocation(Ripperdoc.id("cyberlimbs"), "main");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(Ripperdoc.id("cyberlimbs_slim"), "main");

    private static final Map<PlayerSkin.Model, PlayerModel<AbstractClientPlayer>> MODELS = new EnumMap<>(PlayerSkin.Model.class);

    private CyberlimbRendering() {}

    /** Which limbs are metal. */
    public record Limbs(boolean leftArm, boolean rightArm, boolean leftLeg, boolean rightLeg) {
        public boolean any() {
            return leftArm || rightArm || leftLeg || rightLeg;
        }

        public static Limbs of(Player player) {
            CyberwareData data = CyberwareManager.data(player);
            if (!data.isInitialized()) return new Limbs(false, false, false, false);
            return new Limbs(data.countInstalled(ModItems.CYBERARM_LEFT.get()) > 0, data.countInstalled(ModItems.CYBERARM_RIGHT.get()) > 0,
                    data.countInstalled(ModItems.CYBERLEG_LEFT.get()) > 0, data.countInstalled(ModItems.CYBERLEG_RIGHT.get()) > 0);
        }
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
        if (limbs.leftArm()) model.leftArm.visible = model.leftSleeve.visible = false;
        if (limbs.rightArm()) model.rightArm.visible = model.rightSleeve.visible = false;
        if (limbs.leftLeg()) model.leftLeg.visible = model.leftPants.visible = false;
        if (limbs.rightLeg()) model.rightLeg.visible = model.rightPants.visible = false;
    }

    /** The arm seen in first person. */
    @SubscribeEvent
    public static void onArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        Limbs limbs = Limbs.of(player);
        boolean left = event.getArm() == HumanoidArm.LEFT;
        if (!(left ? limbs.leftArm() : limbs.rightArm())) return;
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
        arm.render(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.entitySolid(TEXTURE)),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY);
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
            model.setAllVisible(false);
            model.leftArm.visible = limbs.leftArm();
            model.rightArm.visible = limbs.rightArm();
            model.leftLeg.visible = limbs.leftLeg();
            model.rightLeg.visible = limbs.rightLeg();
            model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                    LivingEntityRenderer.getOverlayCoords(player, 0f));
        }
    }
}
