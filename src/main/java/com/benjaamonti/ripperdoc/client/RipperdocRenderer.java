//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.ResourceLocation;

// The ripperdoc: a person in a lab coat with goggles and one chrome arm, on the player model.
public class RipperdocRenderer extends HumanoidMobRenderer<RipperdocNpc, AvatarRenderState, PlayerModel> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc.png");
    private static final ResourceLocation LIGHTS = Ripperdoc.id("textures/entity/ripperdoc/ripperdoc_lights.png");

    public RipperdocRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new ChromeLayers.Lights<>(this, LIGHTS));
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(AvatarRenderState state) {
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
