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
}
//?}
