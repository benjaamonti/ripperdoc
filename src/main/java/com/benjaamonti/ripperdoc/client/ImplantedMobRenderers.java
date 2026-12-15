//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.resources.ResourceLocation;

// The implanted mobs: each one's vanilla look with its chrome and lights on top.
public final class ImplantedMobRenderers {
    private ImplantedMobRenderers() {}

    private static ResourceLocation tex(String name) {
        return Ripperdoc.id("textures/entity/chromed/" + name + ".png");
    }

    public static class Skeleton extends SkeletonRenderer {
        public Skeleton(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("cyber_skeleton")));
            addLayer(new ChromeLayers.Lights<>(this, tex("cyber_skeleton_lights")));
        }
    }

    public static class Creeper extends CreeperRenderer {
        public Creeper(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("emp_creeper")));
            addLayer(new ChromeLayers.Lights<>(this, tex("emp_creeper_lights")));
        }
    }

    public static class Brute extends PiglinRenderer {
        private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin_brute.png");

        public Brute(EntityRendererProvider.Context context) {
            super(context, ModelLayers.PIGLIN_BRUTE, ModelLayers.PIGLIN_BRUTE, ModelLayers.PIGLIN_BRUTE_ARMOR, ModelLayers.PIGLIN_BRUTE_ARMOR);
            addLayer(new ChromeLayers.Plating<>(this, tex("elite_piglin_brute")));
            addLayer(new ChromeLayers.Lights<>(this, tex("elite_piglin_brute_lights")));
        }

        @Override
        public ResourceLocation getTextureLocation(PiglinRenderState state) {
            return BASE;
        }
    }

    public static class ChromedWardenRenderer extends WardenRenderer {
        public ChromedWardenRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("chromed_warden")));
            addLayer(new ChromeLayers.Lights<>(this, tex("chromed_warden_lights")));
        }
    }
    // ---- The chromed variants ----

    private static <S extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState, M extends net.minecraft.client.model.EntityModel<S>>
    void chrome(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, S, M> renderer, String name) {
        renderer.addLayer(new ChromeLayers.Plating<>(renderer, tex(name)));
        renderer.addLayer(new ChromeLayers.Lights<>(renderer, tex(name + "_lights")));
    }

    public static class CyberHusk extends net.minecraft.client.renderer.entity.HuskRenderer {
        public CyberHusk(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "cyber_husk");
        }
    }

    public static class CyberDrowned extends net.minecraft.client.renderer.entity.DrownedRenderer {
        public CyberDrowned(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "cyber_drowned");
        }
    }

    public static class ChromedWitherSkeleton extends net.minecraft.client.renderer.entity.WitherSkeletonRenderer {
        public ChromedWitherSkeleton(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_wither_skeleton");
        }
    }

    public static class BiohackerWitch extends net.minecraft.client.renderer.entity.WitchRenderer {
        public BiohackerWitch(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "biohacker_witch");
        }
    }

    public static class MantisVindicator extends net.minecraft.client.renderer.entity.VindicatorRenderer {
        public MantisVindicator(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "mantis_vindicator");
            addLayer(new Blades(this));
        }
    }

    // Open mantis blades on both arms while the vindicator fights.
    static class Blades extends net.minecraft.client.renderer.entity.layers.RenderLayer<net.minecraft.client.renderer.entity.state.IllagerRenderState,
            net.minecraft.client.model.monster.illager.IllagerModel<net.minecraft.client.renderer.entity.state.IllagerRenderState>> {
        Blades(net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.IllagerRenderState,
                net.minecraft.client.model.monster.illager.IllagerModel<net.minecraft.client.renderer.entity.state.IllagerRenderState>> parent) {
            super(parent);
        }

        @Override
        public void submit(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light,
                           net.minecraft.client.renderer.entity.state.IllagerRenderState state, float yRot, float xRot) {
            if (state.isInvisible || !state.isAggressive) return;
            for (net.minecraft.world.entity.HumanoidArm arm : net.minecraft.world.entity.HumanoidArm.values()) {
                pose.pushPose();
                getParentModel().translateToHand(state, arm, pose);
                LimbAttachments.mobBlade(pose, collector, light, arm == net.minecraft.world.entity.HumanoidArm.LEFT);
                pose.popPose();
            }
        }
    }

    public static class NetrunnerEvoker extends net.minecraft.client.renderer.entity.EvokerRenderer<net.minecraft.world.entity.monster.illager.SpellcasterIllager> {
        public NetrunnerEvoker(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "netrunner_evoker");
        }
    }

    public static class DroneVex extends net.minecraft.client.renderer.entity.VexRenderer {
        public DroneVex(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "drone_vex");
        }
    }

    public static class ChromedHoglin extends net.minecraft.client.renderer.entity.HoglinRenderer {
        public ChromedHoglin(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_hoglin");
        }
    }

    public static class ChromedZoglin extends net.minecraft.client.renderer.entity.ZoglinRenderer {
        public ChromedZoglin(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_zoglin");
        }
    }

    public static class ScrapPiglin extends PiglinRenderer {
        public ScrapPiglin(EntityRendererProvider.Context context) {
            super(context, ModelLayers.PIGLIN, ModelLayers.PIGLIN_BABY, ModelLayers.PIGLIN_ARMOR, ModelLayers.PIGLIN_BABY_ARMOR);
            chrome(this, "scrap_piglin");
        }
    }

    public static class ChromedZombifiedPiglin extends net.minecraft.client.renderer.entity.ZombifiedPiglinRenderer {
        public ChromedZombifiedPiglin(EntityRendererProvider.Context context) {
            super(context, ModelLayers.ZOMBIFIED_PIGLIN, ModelLayers.ZOMBIFIED_PIGLIN_BABY, ModelLayers.ZOMBIFIED_PIGLIN_ARMOR,
                    ModelLayers.ZOMBIFIED_PIGLIN_BABY_ARMOR);
            chrome(this, "chromed_zombified_piglin");
        }
    }

    public static class ChromedPolarBear extends net.minecraft.client.renderer.entity.PolarBearRenderer {
        public ChromedPolarBear(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_polar_bear");
        }
    }

    public static class IridiumGolem extends net.minecraft.client.renderer.entity.IronGolemRenderer {
        public IridiumGolem(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "iridium_golem");
        }
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.ChromedWarden;
import com.benjaamonti.ripperdoc.entity.CyberSkeleton;
import com.benjaamonti.ripperdoc.entity.EliteBrute;
import com.benjaamonti.ripperdoc.entity.EmpCreeper;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.warden.Warden;

/** The implanted mobs: each one's vanilla look with its chrome and lights on top. */
public final class ImplantedMobRenderers {
    private ImplantedMobRenderers() {}

    private static ResourceLocation tex(String name) {
        return Ripperdoc.id("textures/entity/chromed/" + name + ".png");
    }

    public static class Skeleton extends SkeletonRenderer<CyberSkeleton> {
        public Skeleton(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("cyber_skeleton")));
            addLayer(new ChromeLayers.Lights<>(this, tex("cyber_skeleton_lights")));
        }
    }

    public static class Creeper extends CreeperRenderer {
        public Creeper(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("emp_creeper")));
            addLayer(new ChromeLayers.Lights<>(this, tex("emp_creeper_lights")));
        }
    }

    public static class Brute extends PiglinRenderer {
        private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin_brute.png");

        public Brute(EntityRendererProvider.Context context) {
            super(context, ModelLayers.PIGLIN_BRUTE, ModelLayers.PIGLIN_BRUTE_INNER_ARMOR, ModelLayers.PIGLIN_BRUTE_OUTER_ARMOR, false);
            addLayer(new ChromeLayers.Plating<>(this, tex("elite_piglin_brute")));
            addLayer(new ChromeLayers.Lights<>(this, tex("elite_piglin_brute_lights")));
        }

        @Override
        public ResourceLocation getTextureLocation(Mob mob) {
            return BASE;
        }
    }

    public static class ChromedWardenRenderer extends WardenRenderer {
        public ChromedWardenRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new ChromeLayers.Plating<>(this, tex("chromed_warden")));
            addLayer(new ChromeLayers.Lights<>(this, tex("chromed_warden_lights")));
        }
    }

    // ---- The chromed variants ----

    private static <T extends net.minecraft.world.entity.LivingEntity, M extends net.minecraft.client.model.EntityModel<T>>
    void chrome(net.minecraft.client.renderer.entity.LivingEntityRenderer<T, M> renderer, String name) {
        renderer.addLayer(new ChromeLayers.Plating<>(renderer, tex(name)));
        renderer.addLayer(new ChromeLayers.Lights<>(renderer, tex(name + "_lights")));
    }

    public static class CyberHusk extends net.minecraft.client.renderer.entity.HuskRenderer {
        public CyberHusk(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "cyber_husk");
        }
    }

    public static class CyberDrowned extends net.minecraft.client.renderer.entity.DrownedRenderer {
        public CyberDrowned(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "cyber_drowned");
        }
    }

    public static class ChromedWitherSkeleton extends net.minecraft.client.renderer.entity.WitherSkeletonRenderer {
        public ChromedWitherSkeleton(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_wither_skeleton");
        }
    }

    public static class BiohackerWitch extends net.minecraft.client.renderer.entity.WitchRenderer {
        public BiohackerWitch(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "biohacker_witch");
        }
    }

    public static class MantisVindicator extends net.minecraft.client.renderer.entity.VindicatorRenderer {
        public MantisVindicator(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "mantis_vindicator");
            addLayer(new Blades(this));
        }
    }

    /** Open mantis blades on both arms while the vindicator fights. */
    static class Blades extends net.minecraft.client.renderer.entity.layers.RenderLayer<net.minecraft.world.entity.monster.Vindicator,
            net.minecraft.client.model.IllagerModel<net.minecraft.world.entity.monster.Vindicator>> {
        Blades(net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.world.entity.monster.Vindicator,
                net.minecraft.client.model.IllagerModel<net.minecraft.world.entity.monster.Vindicator>> parent) {
            super(parent);
        }

        @Override
        public void render(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffer, int light,
                           net.minecraft.world.entity.monster.Vindicator entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || !entity.isAggressive()) return;
            for (net.minecraft.world.entity.HumanoidArm arm : net.minecraft.world.entity.HumanoidArm.values()) {
                pose.pushPose();
                getParentModel().translateToHand(arm, pose);
                LimbAttachments.mobBlade(pose, buffer, light, arm == net.minecraft.world.entity.HumanoidArm.LEFT);
                pose.popPose();
            }
        }
    }

    public static class NetrunnerEvoker extends net.minecraft.client.renderer.entity.EvokerRenderer<net.minecraft.world.entity.monster.SpellcasterIllager> {
        public NetrunnerEvoker(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "netrunner_evoker");
        }
    }

    public static class DroneVex extends net.minecraft.client.renderer.entity.VexRenderer {
        public DroneVex(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "drone_vex");
        }
    }

    public static class ChromedHoglin extends net.minecraft.client.renderer.entity.HoglinRenderer {
        public ChromedHoglin(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_hoglin");
        }
    }

    public static class ChromedZoglin extends net.minecraft.client.renderer.entity.ZoglinRenderer {
        public ChromedZoglin(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_zoglin");
        }
    }

    public static class ScrapPiglin extends PiglinRenderer {
        private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin.png");

        public ScrapPiglin(EntityRendererProvider.Context context) {
            super(context, ModelLayers.PIGLIN, ModelLayers.PIGLIN_INNER_ARMOR, ModelLayers.PIGLIN_OUTER_ARMOR, false);
            chrome(this, "scrap_piglin");
        }

        @Override
        public ResourceLocation getTextureLocation(Mob mob) {
            return BASE;
        }
    }

    public static class ChromedZombifiedPiglin extends PiglinRenderer {
        private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/piglin/zombified_piglin.png");

        public ChromedZombifiedPiglin(EntityRendererProvider.Context context) {
            super(context, ModelLayers.ZOMBIFIED_PIGLIN, ModelLayers.ZOMBIFIED_PIGLIN_INNER_ARMOR, ModelLayers.ZOMBIFIED_PIGLIN_OUTER_ARMOR, true);
            chrome(this, "chromed_zombified_piglin");
        }

        @Override
        public ResourceLocation getTextureLocation(Mob mob) {
            return BASE;
        }
    }

    public static class ChromedPolarBear extends net.minecraft.client.renderer.entity.PolarBearRenderer {
        public ChromedPolarBear(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "chromed_polar_bear");
        }
    }

    public static class IridiumGolem extends net.minecraft.client.renderer.entity.IronGolemRenderer {
        public IridiumGolem(EntityRendererProvider.Context context) {
            super(context);
            chrome(this, "iridium_golem");
        }
    }
}
//?}
