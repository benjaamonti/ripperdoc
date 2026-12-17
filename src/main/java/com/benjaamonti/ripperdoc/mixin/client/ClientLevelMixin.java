//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.TrialSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Turns the sky red over a psychosis trial.
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
    private void ripperdoc$trialSky(EnvironmentAttributeSystem.Builder builder,
                                    CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir) {
        builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (color, tick) -> TrialSky.sky(color));
        builder.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (color, tick) -> TrialSky.clouds(color));
        builder.addTimeBasedLayer(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, (color, tick) -> TrialSky.sunrise(color));
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.TrialSky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turns the sky red over a psychosis trial. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void ripperdoc$trialSky(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (TrialSky.active()) cir.setReturnValue(TrialSky.sky(cir.getReturnValue(), partialTick));
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void ripperdoc$trialClouds(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if (TrialSky.active()) cir.setReturnValue(TrialSky.clouds(cir.getReturnValue(), partialTick));
    }
}
//?}
