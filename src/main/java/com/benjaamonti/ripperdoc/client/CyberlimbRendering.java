//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;

// Draws installed cyberarms and cyberlegs over the player's own skin, in third and first person.
// Models are drawn after the frame is gathered, so each model this class submits poses itself from
// the render state and hides the parts it doesn't draw (see Masked).
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class CyberlimbRendering {
    public static final Identifier TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs.png");
    public static final Identifier COPPER_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_copper.png");
    public static final Identifier TITANIUM_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_titanium.png");
    public static final Identifier IRIDIUM_TEXTURE = Ripperdoc.id("textures/entity/cyberlimbs_iridium.png");
    public static final ModelLayerLocation WIDE = new ModelLayerLocation(Ripperdoc.id("cyberlimbs"), "main");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(Ripperdoc.id("cyberlimbs_slim"), "main");

    private static final Map<PlayerModelType, Map<LimbTier, Masked>> MODELS = new EnumMap<>(PlayerModelType.class);
    // Never posed by a render state: the first person arm, and the sleeves the heavy knuckles plate.
    private static final Map<PlayerModelType, PlayerModel> FIRST_PERSON = new EnumMap<>(PlayerModelType.class);
    private static final Map<PlayerModelType, PlayerModel> SLEEVES = new EnumMap<>(PlayerModelType.class);
    // The players' own body models, whose skin limbs are hidden where metal ones are drawn.
    private static final Set<PlayerModel> SKIN_MODELS = Collections.newSetFromMap(new IdentityHashMap<>());

    private CyberlimbRendering() {}

    // Which limbs are metal, and how each one is built (null for flesh).
    public record Limbs(@Nullable LimbTier leftArm, @Nullable LimbTier rightArm,
                        @Nullable LimbTier leftLeg, @Nullable LimbTier rightLeg) {
        public static final Limbs NONE = new Limbs(null, null, null, null);

        public boolean any() {
            return leftArm != null || rightArm != null || leftLeg != null || rightLeg != null;
        }

        public boolean uses(LimbTier tier) {
            return leftArm == tier || rightArm == tier || leftLeg == tier || rightLeg == tier;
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

    public static Identifier texture(LimbTier tier) {
        return switch (tier) {
            case COPPER -> COPPER_TEXTURE;
            case IRON -> TEXTURE;
            case TITANIUM -> TITANIUM_TEXTURE;
            case IRIDIUM -> IRIDIUM_TEXTURE;
        };
    }

    // The player a render state was taken from, or null for anything else that looks like one.
    @Nullable
    public static Player player(AvatarRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(state.id) instanceof Player player ? player : null;
    }

    public static PlayerModelType skin(Player player) {
        return player instanceof AbstractClientPlayer client ? client.getSkin().model() : PlayerModelType.WIDE;
    }

    // A copy of the player model that poses itself from the render state and then shows only some parts.
    public static final class Masked extends PlayerModel {
        private final BiConsumer<Masked, AvatarRenderState> mask;

        public Masked(ModelPart root, boolean slim, BiConsumer<Masked, AvatarRenderState> mask) {
            super(root, slim);
            this.mask = mask;
        }

        @Override
        public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            head.visible = body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = false;
            hat.visible = jacket.visible = leftSleeve.visible = rightSleeve.visible = leftPants.visible = rightPants.visible = false;
            mask.accept(this, state);
        }
    }

    public static Masked masked(EntityRenderersEvent.AddLayers event, PlayerModelType type, BiConsumer<Masked, AvatarRenderState> mask) {
        boolean slim = type == PlayerModelType.SLIM;
        return new Masked(event.getEntityModels().bakeLayer(slim ? SLIM : WIDE), slim, mask);
    }

    private static PlayerModel plain(EntityRenderersEvent.AddLayers event, PlayerModelType type) {
        boolean slim = type == PlayerModelType.SLIM;
        return new PlayerModel(event.getEntityModels().bakeLayer(slim ? SLIM : WIDE), slim);
    }

    // Called by a mixin after the player's own model is posed.
    public static void hideSkinLimbs(PlayerModel model, AvatarRenderState state) {
        if (!SKIN_MODELS.contains(model)) return;
        Player player = player(state);
        if (player == null) return;
        Limbs limbs = Limbs.of(player);
        if (limbs.leftArm() != null) model.leftArm.visible = false;
        if (limbs.rightArm() != null) model.rightArm.visible = false;
        if (limbs.leftLeg() != null) model.leftLeg.visible = false;
        if (limbs.rightLeg() != null) model.rightLeg.visible = false;
    }

    // The heavy knuckles plating is drawn on a sleeve of a model nothing else poses.
    public static ModelPart sleeve(PlayerModelType type, HumanoidArm arm) {
        PlayerModel model = SLEEVES.get(type);
        if (model == null) return null;
        ModelPart sleeve = arm == HumanoidArm.LEFT ? model.leftSleeve : model.rightSleeve;
        sleeve.visible = true;
        return sleeve;
    }

    @EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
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
            FIRST_PERSON.clear();
            SLEEVES.clear();
            SKIN_MODELS.clear();
            for (PlayerModelType type : event.getSkins()) {
                Map<LimbTier, Masked> models = new EnumMap<>(LimbTier.class);
                for (LimbTier tier : LimbTier.values()) {
                    models.put(tier, masked(event, type, (model, state) -> {
                        Player player = player(state);
                        Limbs limbs = player == null ? Limbs.NONE : Limbs.of(player);
                        model.leftArm.visible = limbs.leftArm() == tier;
                        model.rightArm.visible = limbs.rightArm() == tier;
                        model.leftLeg.visible = limbs.leftLeg() == tier;
                        model.rightLeg.visible = limbs.rightLeg() == tier;
                    }));
                }
                MODELS.put(type, models);
                PlayerModel firstPerson = plain(event, type);
                firstPerson.leftSleeve.visible = firstPerson.rightSleeve.visible = false;
                FIRST_PERSON.put(type, firstPerson);
                SLEEVES.put(type, plain(event, type));
                AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(type);
                if (renderer == null) continue;
                SKIN_MODELS.add(renderer.getModel());
                renderer.addLayer(new Layer(renderer, models));
            }
        }
    }

    // The arm seen in first person.
    @SubscribeEvent
    public static void onArm(RenderArmEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        Limbs limbs = Limbs.of(player);
        boolean left = event.getArm() == HumanoidArm.LEFT;
        LimbTier tier = left ? limbs.leftArm() : limbs.rightArm();
        if (tier == null) return;
        PlayerModelType type = skin(player);
        PlayerModel model = FIRST_PERSON.get(type);
        if (model == null) return;
        event.setCanceled(true);

        ModelPart arm = left ? model.leftArm : model.rightArm;
        arm.resetPose();
        arm.visible = true;
        arm.zRot = left ? -0.1F : 0.1F;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        int light = event.getLightCoords();
        collector.submitModelPart(arm, pose, RenderTypes.entitySolid(texture(tier)), light, OverlayTexture.NO_OVERLAY, null);

        // The arm weapons follow the arm, as on the model.
        pose.pushPose();
        arm.translateAndRotate(pose);
        LimbAttachments.knuckles(player, event.getArm(), pose, collector, light);
        LimbAttachments.render(player, event.getArm(), pose, collector, light, true);
        pose.popPose();
    }

    // Draws the metal limbs in the pose of the player's own model, one model per build.
    public static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final Map<LimbTier, Masked> models;

        public Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, Map<LimbTier, Masked> models) {
            super(parent);
            this.models = models;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (state.isInvisible) return;
            Player player = player(state);
            if (player == null) return;
            Limbs limbs = Limbs.of(player);
            if (!limbs.any()) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0f);
            for (LimbTier tier : LimbTier.values()) {
                if (!limbs.uses(tier)) continue;
                collector.submitModel(models.get(tier), state, poseStack, RenderTypes.entityCutout(texture(tier)), light, overlay, state.outlineColor);
            }
        }
    }
}
*///?} else {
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

    @EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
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
//?}
