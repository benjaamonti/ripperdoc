//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.ResourceLocation;

// The cyberpsycho: torn street clothes over chrome, a red visor and blades in both hands, on the player model.
// The game draws every avatar render state with the player's own renderer and skin,
// so these mobs use the plain humanoid state to keep their own texture and lights.
public class CyberpsychoRenderer extends HumanoidMobRenderer<Cyberpsycho, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/cyberpsycho/cyberpsycho.png");
    private static final ResourceLocation LIGHTS = Ripperdoc.id("textures/entity/cyberpsycho/cyberpsycho_lights.png");

    public CyberpsychoRenderer(EntityRendererProvider.Context context) {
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
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The cyberpsycho: torn street clothes over chrome, a red visor and blades in both hands, on the player model. */
public class CyberpsychoRenderer extends HumanoidMobRenderer<Cyberpsycho, PlayerModel<Cyberpsycho>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/cyberpsycho/cyberpsycho.png");
    private static final ResourceLocation LIGHTS = Ripperdoc.id("textures/entity/cyberpsycho/cyberpsycho_lights.png");

    public CyberpsychoRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new ChromeLayers.Lights<>(this, LIGHTS));
    }

    @Override
    public ResourceLocation getTextureLocation(Cyberpsycho psycho) {
        return TEXTURE;
    }
}
//?}
