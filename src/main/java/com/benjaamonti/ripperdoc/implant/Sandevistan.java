package com.benjaamonti.ripperdoc.implant;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Sandevistan: for a few seconds, everything around its user except the user gets only one
 * tick in every few. Mobs, projectiles, items and the like really move slower on the server, and
 * clients skip the same ticks for what they simulate themselves, so it looks the same for everyone.
 * Other players can't be held back that way, so they get heavy Slowness instead.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class Sandevistan {
    private Sandevistan() {}

    public static final String COOLDOWN_KEY = "sandevistan";

    public enum Result { NOT_INSTALLED, COOLING_DOWN, NO_ENERGY, STARTED, STOPPED }

    /** One user's slowed field. It moves with the user. */
    public static final class Field {
        public final ServerPlayer owner;
        public final ResourceKey<Level> dimension;
        public final long end;
        public final double radius;
        public final int slowdown;

        Field(ServerPlayer owner, long end, double radius, int slowdown) {
            this.owner = owner;
            this.dimension = owner.level().dimension();
            this.end = end;
            this.radius = radius;
            this.slowdown = slowdown;
        }

        public boolean covers(Entity entity) {
            return entity.level() == owner.level() && entity.distanceToSqr(owner) <= radius * radius;
        }
    }

    private static final Map<UUID, Field> FIELDS = new LinkedHashMap<>();

    /** Switches the Sandevistan on, or off if it's running. */
    public static Result toggle(ServerPlayer player) {
        if (isRunning(player)) {
            stop(player);
            return Result.STOPPED;
        }
        return start(player);
    }

    public static Result start(ServerPlayer player) {
        if (!Implants.isActive(player, ModItems.SANDEVISTAN)) return Result.NOT_INSTALLED;
        long now = player.level().getGameTime();
        ItemStack implant = CyberwareManager.data(player).findInstalled(ModItems.SANDEVISTAN.get());
        long readyAt = Cooldowns.readyAt(implant, COOLDOWN_KEY);
        if (now < readyAt) {
            long seconds = (readyAt - now + 19) / 20;
            player.displayClientMessage(Component.translatable("ripperdoc.sandevistan.charging", seconds), true);
            return Result.COOLING_DOWN;
        }
        boolean free = player.getAbilities().instabuild;
        int energy = RipperdocConfig.SANDEVISTAN_ENERGY.get();
        if (!free && !CyberwareManager.drawEnergy(player, energy)) {
            player.displayClientMessage(Component.translatable("ripperdoc.sandevistan.no_energy"), true);
            return Result.NO_ENERGY;
        }
        Cooldowns.start(implant, COOLDOWN_KEY, now, RipperdocConfig.SANDEVISTAN_COOLDOWN.get() * 20L);
        Field field = new Field(player, now + RipperdocConfig.SANDEVISTAN_DURATION.get() * 20L,
                RipperdocConfig.SANDEVISTAN_RADIUS.get(), RipperdocConfig.SANDEVISTAN_SLOWDOWN.get());
        FIELDS.put(player.getUUID(), field);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SANDEVISTAN_ON.get(),
                SoundSource.PLAYERS, 1.0f, 1.0f);
        sync(field, true);
        return Result.STARTED;
    }

    public static void stop(ServerPlayer player) {
        Field field = FIELDS.remove(player.getUUID());
        if (field != null) end(field);
    }

    private static void end(Field field) {
        ServerPlayer owner = field.owner;
        if (!owner.isRemoved()) {
            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.SANDEVISTAN_OFF.get(),
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        sync(field, false);
    }

    public static boolean isRunning(Player player) {
        Field field = FIELDS.get(player.getUUID());
        return field != null && field.owner == player;
    }

    @Nullable
    public static Field field(Player player) {
        return FIELDS.get(player.getUUID());
    }

    /** The field that holds this entity back, or null if it moves at full speed. */
    @Nullable
    public static Field slowing(Entity entity) {
        if (FIELDS.isEmpty() || entity instanceof Player) return null;
        for (Field field : FIELDS.values()) {
            if (exempt(entity, field.owner)) continue;
            if (field.covers(entity)) return field;
        }
        return null;
    }

    /** The user, what it rides or carries, and its own shots keep full speed. */
    public static boolean exempt(Entity entity, Entity owner) {
        if (entity == owner || entity.getRootVehicle() == owner.getRootVehicle()) return true;
        return entity instanceof Projectile projectile && projectile.getOwner() == owner;
    }

    /** True on the ticks a slowed entity skips. Each entity is offset by its id so they don't all move on the same tick. */
    public static boolean skips(long gameTime, int entityId, int slowdown) {
        return Math.floorMod(gameTime + entityId, slowdown) != 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        Field field = slowing(entity);
        if (field == null || !skips(entity.level().getGameTime(), entity.getId(), field.slowdown)) return;
        event.setCanceled(true);
        // Keep the hurt cooldown on real time, so the user's quick blows land.
        //? if >=26.3 {
        /*if (entity instanceof LivingEntity living && living.getInvulnerableTime() > 0) living.setInvulnerableTime(living.getInvulnerableTime() - 1);
        *///?} else {
        if (entity instanceof LivingEntity living && living.invulnerableTime > 0) living.invulnerableTime--;
        //?}
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (FIELDS.isEmpty()) return;
        List<Field> ended = new ArrayList<>();
        for (Iterator<Field> it = FIELDS.values().iterator(); it.hasNext(); ) {
            Field field = it.next();
            ServerPlayer owner = field.owner;
            boolean over = owner.isRemoved() || !owner.isAlive() || owner.level().dimension() != field.dimension
                    || owner.level().getGameTime() >= field.end || !Implants.isActive(owner, ModItems.SANDEVISTAN);
            if (over) {
                it.remove();
                ended.add(field);
                continue;
            }
            if (owner.level().getGameTime() % 10 == 0 && RipperdocConfig.SANDEVISTAN_SLOWS_PLAYERS.get()) {
                for (ServerPlayer other : ((ServerLevel) owner.level()).players()) {
                    if (other != owner && !isRunning(other) && !other.isSpectator() && field.covers(other)) {
                        other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3, false, false, true));
                        other.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 25, 2, false, false, true));
                    }
                }
            }
        }
        ended.forEach(Sandevistan::end);
    }

    /** Tells the players in the user's dimension that its field started or ended. */
    private static void sync(Field field, boolean active) {
        if (!(field.owner.level() instanceof ServerLevel level)) return;
        ModNetwork.SandevistanField payload = payload(field, active);
        for (ServerPlayer player : level.players()) ModNetwork.sendIfListening(player, payload);
    }

    private static ModNetwork.SandevistanField payload(Field field, boolean active) {
        int left = (int) Math.max(0, field.end - field.owner.level().getGameTime());
        return new ModNetwork.SandevistanField(field.owner.getId(), active, (float) field.radius, field.slowdown, left);
    }

    /** Players who arrive in a dimension learn about the fields already running there. */
    private static void catchUp(ServerPlayer player) {
        for (Field field : FIELDS.values()) {
            if (field.owner.level() == player.level()) ModNetwork.sendIfListening(player, payload(field, true));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) catchUp(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) catchUp(player);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        FIELDS.clear();
    }
}
