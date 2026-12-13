//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.BabyZombieModel;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.ResourceLocation;

// The zombie model with its own skin. Brutes are drawn bigger through their size attribute.
public class CyberZombieRenderer extends AbstractZombieRenderer<CyberZombie, CyberZombieRenderer.State, ZombieModel<CyberZombieRenderer.State>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/cyberzombie.png");
    private static final ResourceLocation BRUTE_TEXTURE = Ripperdoc.id("textures/entity/cyberzombie_brute.png");

    public static class State extends ZombieRenderState {
        boolean brute;
    }

    public CyberZombieRenderer(EntityRendererProvider.Context context) {
        super(context,
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)),
                new BabyZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_BABY)),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel::new),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_BABY_ARMOR, context.getModelSet(), BabyZombieModel::new));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CyberZombie zombie, State state, float partialTick) {
        super.extractRenderState(zombie, state, partialTick);
        state.brute = zombie.isBrute();
    }

    @Override
    public ResourceLocation getTextureLocation(State state) {
        return state.brute ? BRUTE_TEXTURE : TEXTURE;
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** The zombie model with its own skin. Brutes are drawn bigger through their size attribute. */
public class CyberZombieRenderer extends AbstractZombieRenderer<CyberZombie, ZombieModel<CyberZombie>> {
    private static final ResourceLocation TEXTURE = Ripperdoc.id("textures/entity/cyberzombie.png");
    private static final ResourceLocation BRUTE_TEXTURE = Ripperdoc.id("textures/entity/cyberzombie_brute.png");

    public CyberZombieRenderer(EntityRendererProvider.Context context) {
        super(context,
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)),
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)));
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie zombie) {
        return zombie instanceof CyberZombie cyber && cyber.isBrute() ? BRUTE_TEXTURE : TEXTURE;
    }
}
//?}
