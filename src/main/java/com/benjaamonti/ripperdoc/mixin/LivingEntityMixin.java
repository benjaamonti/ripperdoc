package com.benjaamonti.ripperdoc.mixin;

import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=26.3 {
/*import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?} else {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** Keeps a patient lying on the operating table: on top of it, facing along it, and through the pain. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** Every hit wakes a sleeper, but a patient strapped to the table stays down. */
    //? if >=26.3 {
    /*@WrapWithCondition(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;stopSleeping()V"))
    *///?} else {
    @WrapWithCondition(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;stopSleeping()V"))
    //?}
    private boolean ripperdoc$wakeUnlessStrapped(LivingEntity self) {
        return !SurgeryChamberBlockEntity.strappedDown(self);
    }

    //? if >=26.3 {
    /*// The game only lays sleepers on its own beds; the table is laid on at its top.
    @Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void ripperdoc$layOnTable(BlockPos bed, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().getBlockState(bed).getBlock() instanceof SurgeryChamberBlock) {
            self.setPos(bed.getX() + 0.5, bed.getY() + SurgeryChamberBlock.TABLE_TOP, bed.getZ() + 0.5);
            cir.setReturnValue(true);
        }
    }

    // Lying along the table, head at its head end, as in a bed.
    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true)
    private void ripperdoc$tableOrientation(CallbackInfoReturnable<Direction> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        self.getSleepingPos().ifPresent(bed -> {
            BlockState state = self.level().getBlockState(bed);
            if (state.getBlock() instanceof SurgeryChamberBlock) cir.setReturnValue(state.getValue(SurgeryChamberBlock.FACING));
        });
    }
    *///?} else {
    /** A bed is laid on just under its top; the table's top is higher, so the patient would sink into it. */
    @Inject(method = "setPosToBed", at = @At("TAIL"))
    private void ripperdoc$layOnTable(BlockPos bed, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        BlockState state = self.level().getBlockState(bed);
        if (state.getBlock() instanceof SurgeryChamberBlock) {
            self.setPos(bed.getX() + 0.5, bed.getY() + SurgeryChamberBlock.TABLE_TOP, bed.getZ() + 0.5);
        }
    }
    //?}
}
