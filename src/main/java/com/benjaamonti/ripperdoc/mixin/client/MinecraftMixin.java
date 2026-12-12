package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.TargetingOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the targeting overlay outline entities for this player alone. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void ripperdoc$targeting(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (TargetingOverlay.isTargeted(entity)) result.setReturnValue(true);
    }
}
