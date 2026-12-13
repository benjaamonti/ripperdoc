package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.implant.ArmUpgrades;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws the arm weapons on the cyberarm of the main hand: drill fist, ripper claw, mantis blade and the
 * prongs of the arc cannon. The models, their textures and their placement on the arm are taken from
 * Cybernetics by Perigrine33 (MIT), models by Artistic VoidK.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ArmAttachments {
    private ArmAttachments() {}

    public static final ModelLayerLocation DRILL = new ModelLayerLocation(Ripperdoc.id("drill_fist"), "main");
    public static final ModelLayerLocation CLAW = new ModelLayerLocation(Ripperdoc.id("ripper_claw"), "main");
    public static final ModelLayerLocation BLADE = new ModelLayerLocation(Ripperdoc.id("mantis_blade"), "main");
    public static final ModelLayerLocation PRONGS = new ModelLayerLocation(Ripperdoc.id("arc_cannon_prongs"), "main");

    private static final ResourceLocation DRILL_TEXTURE = texture("drill_fist");
    private static final ResourceLocation CLAW_TEXTURE = texture("ripper_claw");
    private static final ResourceLocation PRONGS_TEXTURE = texture("arc_cannon_prongs");
    private static final ResourceLocation BLADE_CLOSED = texture("mantis_blade_closed");

    private static ModelPart drill;
    private static ModelPart claw;
    private static ModelPart bladeHandle;
    private static ModelPart blade;
    private static ModelPart prongs;

    private static ResourceLocation texture(String name) {
        return Ripperdoc.id("textures/entity/attachments/" + name + ".png");
    }

    private static ResourceLocation bladeTexture(LimbTier tier) {
        return texture("mantis_blade_" + tier.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** The heavy knuckles plating, drawn over the sleeve of the arm. */
    public static ResourceLocation knucklesTexture(HumanoidArm arm, PlayerSkin.Model skin) {
        return texture("heavy_knuckles_" + (arm == HumanoidArm.LEFT ? "left" : "right") + (skin == PlayerSkin.Model.SLIM ? "_slim" : "_wide"));
    }

    @SubscribeEvent
    public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DRILL, ArmAttachments::drillLayer);
        event.registerLayerDefinition(CLAW, ArmAttachments::clawLayer);
        event.registerLayerDefinition(BLADE, ArmAttachments::bladeLayer);
        event.registerLayerDefinition(PRONGS, ArmAttachments::prongsLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        drill = event.getEntityModels().bakeLayer(DRILL).getChild("bb_main");
        claw = event.getEntityModels().bakeLayer(CLAW).getChild("ripper_claw");
        ModelPart bladeRoot = event.getEntityModels().bakeLayer(BLADE);
        bladeHandle = bladeRoot.getChild("handle");
        blade = bladeRoot.getChild("blade");
        prongs = event.getEntityModels().bakeLayer(PRONGS).getChild("bb_main");
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new Layer(renderer));
        }
    }

    // ---- Models ----

    private static LayerDefinition drillLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("bb_main", CubeListBuilder.create()
                        .texOffs(0, 7).addBox(-8.0F, -14.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                        .texOffs(0, 0).addBox(-8.5F, -16.0F, -2.5F, 5.0F, 2.0F, 5.0F)
                        .texOffs(0, 13).addBox(-7.5F, -12.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                        .texOffs(12, 13).addBox(-7.0F, -10.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(16, 7).addBox(-6.5F, -8.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static LayerDefinition clawLayer() {
        CubeDeformation thin = new CubeDeformation(0.005F);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("ripper_claw",
                CubeListBuilder.create().texOffs(3, 2).addBox(-3.0F, -4.0F, 1.0F, 3.0F, 9.0F, 0.0F, thin),
                PartPose.offset(-7.0F, 10.0F, -1.5F));
        root.addOrReplaceChild("finger_1", CubeListBuilder.create().texOffs(4, 6).addBox(-2.0F, 0.0F, 0.0F, 2.0F, 5.0F, 0.0F, thin),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.1309F, 0.0F, -0.1745F));
        root.addOrReplaceChild("finger_2", CubeListBuilder.create().texOffs(4, 5).addBox(-2.0F, -1.0F, 0.0F, 2.0F, 6.0F, 0.0F, thin),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0436F, 0.0F, -0.1745F));
        root.addOrReplaceChild("finger_3", CubeListBuilder.create().texOffs(4, 5).addBox(-2.0F, -1.0F, 0.0F, 2.0F, 6.0F, 0.0F, thin),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0873F, 0.0F, -0.1745F));
        return LayerDefinition.create(mesh, 12, 12);
    }

    private static LayerDefinition bladeLayer() {
        float thickness = 0.0005F;
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("handle", CubeListBuilder.create().texOffs(10, 1).addBox(-8.5F, 6.5F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("blade",
                CubeListBuilder.create().texOffs(2, 1).addBox(-4.0F, -8.0F, -thickness / 2, 4.0F, 15.0F, thickness),
                PartPose.offsetAndRotation(-8.0F, 12.5F, 0.0F, 0.0F, 0.0F, -0.0873F));
        return LayerDefinition.create(mesh, 18, 18);
    }

    private static LayerDefinition prongsLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(1, 3).addBox(-6.0F, -13.0F, -2.5F, 0.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 16, 16);
    }

    // ---- Drawing ----

    /**
     * Draws whatever the player has on the arm, in that arm's space (after the arm part's own transform).
     * The drill is left out in first person, where it would fill the view.
     */
    public static void render(AbstractClientPlayer player, HumanoidArm arm, PoseStack pose, MultiBufferSource buffer,
                              int light, boolean firstPerson) {
        if (arm != player.getMainArm() || drill == null) return;
        boolean left = arm == HumanoidArm.LEFT;

        if (!firstPerson && Implants.isActive(player, ModItems.DRILL_FIST)) {
            draw(pose, buffer, DRILL_TEXTURE, light, p -> {
                p.translate(0.07F, -0.25F, 0.45F);
                p.mulPose(Axis.YP.rotationDegrees(90.0F));
                p.scale(1.15F, 1.15F, 1.15F);
                if (left) {
                    p.translate(-0.02F, 0.0F, 0.0F);
                    p.mulPose(Axis.YP.rotationDegrees(-180.0F));
                } else {
                    p.translate(0.8F, 0.0F, -0.1F);
                }
                p.scale(1.1F, 1.1F, 1.1F);
            }, drill);
        }
        if (Implants.isActive(player, ModItems.RIPPER_CLAW)) {
            draw(pose, buffer, CLAW_TEXTURE, light, p -> sideways(p, left, true), claw);
        }
        if (Implants.isActive(player, ModItems.ARC_CANNON)) {
            draw(pose, buffer, PRONGS_TEXTURE, light, p -> {
                p.translate(left ? -0.3F : 0.3F, -0.1F, 0.0F);
                if (left) p.mulPose(Axis.YP.rotationDegrees(180.0F));
            }, prongs);
        }
        LimbTier installed = installedBlade(player);
        if (installed != null) {
            LimbTier out = ArmUpgrades.mantisBlade(player);
            if (out != null) {
                draw(pose, buffer, bladeTexture(out), light, p -> sideways(p, left, true), bladeHandle, blade);
            } else {
                draw(pose, buffer, BLADE_CLOSED, light, p -> sideways(p, left, true), bladeHandle);
            }
        }
    }

    private static LimbTier installedBlade(AbstractClientPlayer player) {
        if (Implants.isInstalled(player, ModItems.TITANIUM_MANTIS_BLADE)) return LimbTier.TITANIUM;
        if (Implants.isInstalled(player, ModItems.IRON_MANTIS_BLADE)) return LimbTier.IRON;
        if (Implants.isInstalled(player, ModItems.COPPER_MANTIS_BLADE)) return LimbTier.COPPER;
        return null;
    }

    /** Moves a model built for the right arm to the outside of either arm, mirrored for the left. */
    private static void sideways(PoseStack pose, boolean left, boolean mirror) {
        pose.translate(left ? -0.3F : 0.3F, -0.1F, 0.0F);
        if (left && mirror) pose.scale(-1.0F, 1.0F, 1.0F);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffer, ResourceLocation texture, int light,
                             Consumer<PoseStack> place, ModelPart... parts) {
        pose.pushPose();
        place.accept(pose);
        var consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        for (ModelPart part : parts) part.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** Draws the heavy knuckles plating over the sleeve part, which carries its own pose. */
    public static void knuckles(AbstractClientPlayer player, HumanoidArm arm, ModelPart sleeve, PoseStack pose,
                                MultiBufferSource buffer, int light) {
        if (arm != player.getMainArm() || !Implants.isActive(player, ModItems.HEAVY_KNUCKLES)) return;
        boolean visible = sleeve.visible;
        sleeve.visible = true;
        sleeve.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(knucklesTexture(arm, player.getSkin().model()))),
                light, OverlayTexture.NO_OVERLAY);
        sleeve.visible = visible;
    }

    /** Draws the attachments on the player's model, following the arm's pose. */
    public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (player.isInvisible()) return;
            HumanoidArm arm = player.getMainArm();
            if (!Implants.mainArmIsCyber(player)) return;
            boolean firstPersonSelf = player == Minecraft.getInstance().getCameraEntity()
                    && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            if (firstPersonSelf) return;
            boolean left = arm == HumanoidArm.LEFT;
            ModelPart part = left ? getParentModel().leftArm : getParentModel().rightArm;
            knuckles(player, arm, left ? getParentModel().leftSleeve : getParentModel().rightSleeve, pose, buffer, light);
            pose.pushPose();
            part.translateAndRotate(pose);
            ArmAttachments.render(player, arm, pose, buffer, light, false);
            pose.popPose();
        }
    }
}
