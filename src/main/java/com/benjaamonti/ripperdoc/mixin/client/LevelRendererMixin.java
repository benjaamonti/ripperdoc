//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.SandevistanClient;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Draws things a Sandevistan slows sliding smoothly across the ticks they skip.
@Mixin(LevelExtractor.class)
public abstract class LevelRendererMixin {
    @ModifyVariable(method = "extractEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float ripperdoc$slowedPartialTick(float partialTick, Entity entity, float original) {
        return SandevistanClient.partialTick(entity, partialTick);
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.SandevistanClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws things a Sandevistan slows sliding smoothly across the ticks they skip. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float ripperdoc$slowedPartialTick(float partialTick, Entity entity, double camX, double camY, double camZ,
                                              float original, PoseStack pose, MultiBufferSource buffers) {
        return SandevistanClient.partialTick(entity, partialTick);
    }
}
//?}
