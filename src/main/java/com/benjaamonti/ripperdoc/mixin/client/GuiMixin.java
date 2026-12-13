//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.VitalsHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Swaps the red hearts for chrome ones as humanity is lost; vanilla still lays the hearts out.
@Mixin(Hud.class)
public abstract class GuiMixin {
    @Inject(method = "extractHearts", at = @At("HEAD"))
    private void ripperdoc$beginHearts(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenHeart,
                                       float maxHealth, int health, int displayHealth, int absorption, boolean blinking,
                                       CallbackInfo ci) {
        VitalsHud.beginHearts(player, maxHealth, absorption);
    }

    @Inject(method = "extractHearts", at = @At("RETURN"))
    private void ripperdoc$endHearts(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenHeart,
                                     float maxHealth, int health, int displayHealth, int absorption, boolean blinking,
                                     CallbackInfo ci) {
        VitalsHud.endHearts();
    }

    @Inject(method = "extractHeart", at = @At("HEAD"), cancellable = true)
    private void ripperdoc$cyberHeart(GuiGraphics graphics, Hud.HeartType type, int x, int y, boolean hardcore,
                                      boolean blinking, boolean half, CallbackInfo ci) {
        if (VitalsHud.drawHeart(graphics, type, x, y, blinking, half)) ci.cancel();
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.VitalsHud;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swaps the red hearts for chrome ones as humanity is lost. Vanilla still lays the hearts out (rows, absorption,
 * the shake at low health, the regeneration wave), so other mods that move or add hearts keep working; only the
 * sprite of each lost heart changes.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "renderHearts", at = @At("HEAD"))
    private void ripperdoc$beginHearts(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenHeart,
                                       float maxHealth, int health, int displayHealth, int absorption, boolean blinking,
                                       CallbackInfo ci) {
        VitalsHud.beginHearts(player, maxHealth, absorption);
    }

    @Inject(method = "renderHearts", at = @At("RETURN"))
    private void ripperdoc$endHearts(GuiGraphics graphics, Player player, int x, int y, int rowHeight, int regenHeart,
                                     float maxHealth, int health, int displayHealth, int absorption, boolean blinking,
                                     CallbackInfo ci) {
        VitalsHud.endHearts();
    }

    @Inject(method = "renderHeart", at = @At("HEAD"), cancellable = true)
    private void ripperdoc$cyberHeart(GuiGraphics graphics, Gui.HeartType type, int x, int y, boolean hardcore,
                                      boolean blinking, boolean half, CallbackInfo ci) {
        if (VitalsHud.drawHeart(graphics, type, x, y, blinking, half)) ci.cancel();
    }
}
//?}
