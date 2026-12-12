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
