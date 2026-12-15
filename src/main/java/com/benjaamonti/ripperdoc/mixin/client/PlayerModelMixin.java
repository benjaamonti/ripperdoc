//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.mixin.client;

import com.benjaamonti.ripperdoc.client.CyberlimbRendering;
import com.benjaamonti.ripperdoc.client.TableView;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hides the skin's own arms and legs where metal ones are drawn, and the head of a patient seen from
// inside it on the table. The model is posed when the frame is drawn, after the render events have
// run, so the parts can only be hidden here.
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void ripperdoc$hideCyberlimbs(AvatarRenderState state, CallbackInfo ci) {
        CyberlimbRendering.hideSkinLimbs((PlayerModel) (Object) this, state);
        TableView.hideHead((PlayerModel) (Object) this, state);
    }
}
*///?} else {
package com.benjaamonti.ripperdoc.mixin.client;

import net.minecraft.client.model.PlayerModel;
import org.spongepowered.asm.mixin.Mixin;

/** Nothing to change on Minecraft 1.21.1, where the render event hides the limbs before drawing. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
}
//?}
