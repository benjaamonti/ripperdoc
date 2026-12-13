package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

/** Leg upgrades from Cybernetics: the metal detector and ocelot paws. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class LegUpgrades {
    private LegUpgrades() {}

    /** How far down the metal detector reaches, in blocks. */
    public static final int DETECTOR_DEPTH = 15;

    /** What the metal detector found: how far down, and whether it's straight below or off to one side. */
    public record Detection(boolean found, int depth, boolean below) {
        static final Detection NOTHING = new Detection(false, -1, false);
    }

    /** Looks for metal in the 3x3 column under the player, nearest first. */
    public static Detection scan(Level level, Player player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() - 0.05, player.getZ());
        for (int dy = 0; dy <= DETECTOR_DEPTH; dy++) {
            boolean beside = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!level.getBlockState(feet.offset(dx, -dy, dz)).is(ModTags.METAL_DETECTABLE)) continue;
                    if (dx == 0 && dz == 0) return new Detection(true, dy, true);
                    beside = true;
                }
            }
            if (beside) return new Detection(true, dy, false);
        }
        return Detection.NOTHING;
    }

    /** Ocelot paws silence your steps once both legs are cyberlegs. */
    public static boolean silentFeet(Player player) {
        return Implants.isActive(player, ModItems.OCELOT_PAWS) && Implants.cyberlegs(player) == 2;
    }

    /** Steps and landings set off no vibrations, so sculk and wardens don't hear them. */
    @SubscribeEvent
    public static void onVibration(VanillaGameEvent event) {
        if (event.getCause() instanceof Player player && silentFeet(player)
                && (event.getVanillaEvent().is(GameEvent.STEP) || event.getVanillaEvent().is(GameEvent.HIT_GROUND))) {
            event.setCanceled(true);
        }
    }

    public static boolean isFootSound(Holder<SoundEvent> sound) {
        String path = sound.unwrapKey().map(ResourceKey::location).map(id -> id.getPath()).orElse("");
        return path.endsWith(".step") || path.endsWith(".fall") || path.endsWith("small_fall") || path.endsWith("big_fall");
    }

    /** A player's own footsteps are played at their feet; drop them for a player with ocelot paws. */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (event.getSound() == null || event.getSource() != SoundSource.PLAYERS || !isFootSound(event.getSound())) return;
        var pos = event.getPosition();
        for (Player player : event.getLevel().getEntitiesOfClass(Player.class, new AABB(pos, pos).inflate(0.05))) {
            if (silentFeet(player)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onEntitySound(PlayLevelSoundEvent.AtEntity event) {
        if (event.getSound() != null && event.getEntity() instanceof Player player && silentFeet(player) && isFootSound(event.getSound())) {
            event.setCanceled(true);
        }
    }
}
