package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.netrun.Chromed;
import com.benjaamonti.ripperdoc.netrun.Ice;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.netrun.Quickhack;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * An evoker with a cyberdeck. Besides its fangs it uploads quickhacks into a player with implants that
 * it can see: slower against ICE, and black ICE burns it back. The vexes it calls up come as combat
 * drones.
 */
public class NetrunnerEvoker extends Evoker implements Chromed {
    public static final double RANGE = 16.0;
    /** Ticks between quickhacks. */
    public static final int COOLDOWN = 200;
    /** A mob uploads slower than a player's deck, so there's time to break line of sight. */
    public static final int UPLOAD_FACTOR = 2;
    private static final Quickhack[] HACKS = {Quickhack.REBOOT_OPTICS, Quickhack.CRIPPLE_MOVEMENT, Quickhack.WEAPON_GLITCH,
            Quickhack.SHORT_CIRCUIT, Quickhack.OVERHEAT};

    @Nullable
    private LivingEntity uploadTarget;
    private Quickhack uploading = Quickhack.SHORT_CIRCUIT;
    private int uploadLeft;
    private int cooldown = 60;

    private List<ItemStack> implants = new ArrayList<>();
    private boolean equipped;

    public NetrunnerEvoker(EntityType<? extends Evoker> type, Level level) {
        super(type, level);
    }

    @Override
    public List<ItemStack> implants() {
        return implants;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        equip();
        return data;
    }

    @Override
    public void tick() {
        if (!equipped && !level().isClientSide()) equip();
        super.tick();
    }

    /** Applies the chrome. Runs once. */
    public void equip() {
        if (equipped) return;
        if (implants.isEmpty()) implants = ChromedMobs.stacks(ModItems.CYBERDECK, ModItems.RAMDECK, ModItems.NEURAL_PROCESSOR);
        ChromedMobs.applyBonuses(this, implants, "netrunner_evoker");
        ChromedMobs.addModifier(this, Attributes.MAX_HEALTH, "netrunner_evoker/processor", 6.0, AttributeModifier.Operation.ADD_VALUE);
        setHealth(getMaxHealth());
        equipped = true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        hackTick();
    }

    /** Runs the quickhack upload: picks a target, counts down while it stays in sight, then lands it. */
    public void hackTick() {
        if (uploadTarget != null) {
            if (!uploadTarget.isAlive() || distanceToSqr(uploadTarget) > RANGE * RANGE || !hasLineOfSight(uploadTarget)) {
                uploadTarget = null;
                cooldown = COOLDOWN / 2;
                return;
            }
            if (uploadLeft % 5 == 0 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, uploadTarget.getX(), uploadTarget.getY(0.8), uploadTarget.getZ(),
                        3, 0.3, 0.4, 0.3, 0.0);
            }
            if (--uploadLeft <= 0) {
                Netrunning.mobHack(this, uploadTarget, uploading, random.nextFloat());
                uploadTarget = null;
                cooldown = COOLDOWN;
            }
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        LivingEntity target = getTarget();
        if (target instanceof Player && Netrunning.isImplanted(target) && distanceToSqr(target) <= RANGE * RANGE && hasLineOfSight(target)) {
            startUpload(target, HACKS[random.nextInt(HACKS.length)]);
        }
    }

    /** Starts uploading a quickhack into the target, which hears about it. */
    public void startUpload(LivingEntity target, Quickhack hack) {
        uploading = hack;
        uploadTarget = target;
        uploadLeft = Ice.uploadTicks(hack.uploadTicks() * UPLOAD_FACTOR, Ice.tier(target));
        if (target instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ripperdoc.netrun.incoming", getDisplayName(), hack.displayName())
                    .withStyle(ChatFormatting.RED), true);
        }
    }

    @Nullable
    public LivingEntity uploadTarget() {
        return uploadTarget;
    }

    public int uploadLeft() {
        return uploadLeft;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        ChromedMobs.dropScavenged(this, implants, source, random);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Equipped", equipped);
        ChromedMobs.save(tag, "Implants", implants, registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        equipped = tag.getBoolean("Equipped");
        implants = ChromedMobs.load(tag, "Implants", registryAccess());
    }
}
