package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.TableView;
import net.minecraft.client.Camera;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <26.3 {
import net.minecraft.world.level.BlockGetter;
//?}

/** In first person on the operating table, looks down along the body instead of straight ahead. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private Entity entity;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    //? if >=26.3 {
    /*@Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void ripperdoc$lyingOnTable(float partialTick, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "setup", at = @At("TAIL"))
    private void ripperdoc$lyingOnTable(BlockGetter level, Entity viewer, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
    //?}
        if (!TableView.seenFromInside(entity)) return;
        Direction table = TableView.table(entity);
        float[] look = TableView.angles(table, entity.getViewYRot(partialTick), entity.getViewXRot(partialTick));
        setRotation(look[0], look[1]);
        setPosition(TableView.eyes(table, entity.getPosition(partialTick)));
    }
}
