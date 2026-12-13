package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.implant.LegUpgrades;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Beeps while the metal detector is over metal: louder the nearer it is, softer when it's off to one side. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class MetalDetectorClient {
    private MetalDetectorClient() {}

    private static Beeps beeps;

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        Minecraft mc = Minecraft.getInstance();
        LegUpgrades.Detection found = Implants.isActive(player, ModItems.METAL_DETECTOR)
                ? LegUpgrades.scan(player.level(), player) : null;
        if (found == null || !found.found()) {
            stop(mc);
            return;
        }
        if (beeps == null || !mc.getSoundManager().isActive(beeps)) {
            beeps = new Beeps(player);
            mc.getSoundManager().play(beeps);
        }
        float near = 1f - found.depth() / (float) LegUpgrades.DETECTOR_DEPTH;
        beeps.target = (0.2f + 0.8f * near) * (found.below() ? 1f : 0.5f);
    }

    private static void stop(Minecraft mc) {
        if (beeps != null) {
            mc.getSoundManager().stop(beeps);
            beeps = null;
        }
    }

    private static final class Beeps extends AbstractTickableSoundInstance {
        private final Player player;
        float target = 1f;

        Beeps(Player player) {
            super(ModSounds.METAL_DETECTOR_BEEPS.get(), SoundSource.PLAYERS, player.getRandom());
            this.player = player;
            this.looping = true;
            this.delay = 0;
            follow();
        }

        private void follow() {
            x = player.getX();
            y = player.getY();
            z = player.getZ();
        }

        @Override
        public void tick() {
            if (player.isRemoved() || !player.isAlive()) {
                stop();
                return;
            }
            follow();
            volume = target;
        }
    }
}
