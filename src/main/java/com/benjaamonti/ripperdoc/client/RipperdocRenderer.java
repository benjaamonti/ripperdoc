//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

// The ripperdoc: a person in a lab coat with goggles and one chrome arm, on the player model.
// The game draws every avatar render state with the player's own renderer and skin,
// so these mobs use the plain humanoid state to keep their own texture and lights.
public class RipperdocRenderer extends HumanoidMobRenderer<RipperdocNpc, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc.png");
    private static final ResourceLocation LIGHTS = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc_lights.png");

    public RipperdocRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        addLayer(new ChromeLayers.Lights<>(this, LIGHTS));
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(HumanoidRenderState state) {
        return TEXTURE;
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The ripperdoc: a person in a lab coat with goggles and one chrome arm, on the player model. */
public class RipperdocRenderer extends HumanoidMobRenderer<RipperdocNpc, PlayerModel<RipperdocNpc>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc.png");
    private static final ResourceLocation LIGHTS = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc_lights.png");

    public RipperdocRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new ChromeLayers.Lights<>(this, LIGHTS));
    }

    @Override
    public ResourceLocation getTextureLocation(RipperdocNpc npc) {
        return TEXTURE;
    }
}
//?}
