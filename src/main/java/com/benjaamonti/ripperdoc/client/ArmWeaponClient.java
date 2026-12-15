package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cannon.ArcCannon;
import com.benjaamonti.ripperdoc.cannon.ArmWeapon;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.ArmUpgrades;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
//? if <26.3 {
import com.mojang.blaze3d.platform.GlStateManager;
//?}
//? if <26.3 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Right-click with an empty main hand fires the arm cannon or the arc cannon at once, and holding it
 * keeps the arm machine gun firing. It also fires when aiming at a creature or a block, unless the
 * click would do something there: trading with a villager, opening a door or a chest and the like
 * (sneak to fire anyway). V opens the magazine and B picks the next loaded slot.
 *
 * <p>While a weapon recharges, a bar like the vanilla attack indicator fills up under the crosshair
 * (or next to the hotbar, following the attack indicator option).
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class ArmWeaponClient {
    private ArmWeaponClient() {}

    private enum Weapon { CANNON, MACHINE_GUN, ARC }

    private static final ResourceLocation CROSSHAIR_BACKGROUND = ResourceLocation.withDefaultNamespace("hud/crosshair_attack_indicator_background");
    private static final ResourceLocation CROSSHAIR_PROGRESS = ResourceLocation.withDefaultNamespace("hud/crosshair_attack_indicator_progress");
    private static final ResourceLocation HOTBAR_BACKGROUND = ResourceLocation.withDefaultNamespace("hud/hotbar_attack_indicator_background");
    private static final ResourceLocation HOTBAR_PROGRESS = ResourceLocation.withDefaultNamespace("hud/hotbar_attack_indicator_progress");
    /** Recharges shorter than this many ticks don't get a bar: it would only flicker. */
    private static final int SHORTEST_SHOWN = 5;
    /** Ticks between arm swings while the machine gun fires. */
    private static final int GUN_SWING_TICKS = 6;

    /** Whether each kind of block does something when clicked with an empty hand. */
    private static final Map<Class<?>, Boolean> USABLE_BLOCKS = new ConcurrentHashMap<>();

    private static boolean gunHeld;
    private static int gunSwing;
    private static long trackedReadyAt = Long.MIN_VALUE;
    private static long trackedFrom;

    /** The weapon an empty main hand would fire. The three can't be installed together. */
    @Nullable
    private static Weapon weapon(Player player) {
        if (!player.getMainHandItem().isEmpty()) return null;
        if (ArmWeapon.CANNON.isActive(player)) return Weapon.CANNON;
        if (ArmWeapon.MACHINE_GUN.isActive(player)) return Weapon.MACHINE_GUN;
        if (Implants.isActive(player, ModItems.ARC_CANNON)) return Weapon.ARC;
        return null;
    }

    /** The installed weapon's implant and the name of its recharge timer, whatever is in hand. */
    @Nullable
    private static Map.Entry<ItemStack, String> timer(Player player) {
        ArmWeapon weapon = ArmWeapon.of(player);
        // The machine gun fires as fast as it's held: there's no recharge to show.
        if (weapon == ArmWeapon.MACHINE_GUN) return null;
        if (weapon != null) return Map.entry(weapon.installed(player), ArmWeapon.SHOT);
        if (!CyberwareManager.data(player).isInitialized()) return null;
        ItemStack arc = CyberwareManager.data(player).findInstalled(ModItems.ARC_CANNON.get());
        return arc.isEmpty() ? null : Map.entry(arc, ArcCannon.COOLDOWN_KEY);
    }

    private static long ticksLeft(Player player) {
        Map.Entry<ItemStack, String> timer = timer(player);
        if (timer == null) return 0;
        // A weapon that never fired has no timer at all (Long.MIN_VALUE), so compare before subtracting.
        long readyAt = Cooldowns.readyAt(timer.getKey(), timer.getValue());
        long now = player.level().getGameTime();
        return readyAt <= now ? 0 : readyAt - now;
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) return;
        Weapon weapon = weapon(player);
        if (weapon == null) return;
        // Once the machine gun is going, keep it going past doors and chests.
        if (!(weapon == Weapon.MACHINE_GUN && gunHeld) && !clearShot(mc, player)) return;

        event.setCanceled(true);
        event.setSwingHand(false);
        if (weapon == Weapon.MACHINE_GUN) {
            gunHeld = true;
            return;
        }
        // The server has the last word on the recharge; the client only decides whether to swing.
        if (ticksLeft(player) <= 1) player.swing(InteractionHand.MAIN_HAND);
        PacketDistributor.sendToServer(weapon == Weapon.CANNON
                ? ModNetwork.Action.Kind.ARM_CANNON_FIRE.payload() : ModNetwork.Action.Kind.ARC_CANNON_FIRE.payload());
    }

    /** Whether a right-click at what the player aims at should fire rather than use it. */
    private static boolean clearShot(Minecraft mc, Player player) {
        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) return true;
        if (player.isShiftKeyDown()) {
            // Sneaking forces a shot, except when the firestarter wants the click.
            return !ArmUpgrades.inHand(player, ModItems.FIRESTARTER);
        }
        if (hit instanceof EntityHitResult entityHit) return shootable(entityHit.getEntity());
        if (hit instanceof BlockHitResult blockHit) {
            Level level = player.level();
            BlockPos pos = blockHit.getBlockPos();
            return !usable(level, pos, level.getBlockState(pos));
        }
        return true;
    }

    /** Creatures are shot, except the ones an empty hand talks to, rides or orders around. */
    private static boolean shootable(Entity entity) {
        if (!(entity instanceof LivingEntity)) return false;
        if (entity instanceof Enemy || entity instanceof Player) return true;
        if (entity instanceof Merchant || entity instanceof AbstractHorse || entity instanceof Allay) return false;
        return !(entity instanceof OwnableEntity owned && owned.getOwnerUUID() != null);
    }

    /** Doors, buttons, chests, crafting tables and the like: blocks that do something when clicked. */
    private static boolean usable(Level level, BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (state.getMenuProvider(level, pos) != null) return true;
        return USABLE_BLOCKS.computeIfAbsent(state.getBlock().getClass(), ArmWeaponClient::overridesUse);
    }

    private static boolean overridesUse(Class<?> type) {
        for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                if (method.getName().equals("useWithoutItem")) return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            gunHeld = false;
            return;
        }
        while (KeyBinds.ARM_CANNON_MAGAZINE.consumeClick()) {
            if (mc.screen == null && ArmWeapon.of(player) != null) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.ARM_CANNON_MAGAZINE.payload());
            }
        }
        while (KeyBinds.ARM_CANNON_CYCLE.consumeClick()) {
            if (mc.screen == null && ArmWeapon.of(player) != null) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.ARM_CANNON_CYCLE.payload());
            }
        }

        if (gunHeld && (!mc.options.keyUse.isDown() || mc.screen != null || weapon(player) != Weapon.MACHINE_GUN)) {
            gunHeld = false;
            gunSwing = 0;
        }
        if (gunHeld) {
            // Asked every tick: the server fires whenever its own timer allows, so the rate doesn't depend on lag.
            PacketDistributor.sendToServer(ModNetwork.Action.Kind.MACHINE_GUN_FIRE.payload());
            if (gunSwing-- <= 0) {
                player.swing(InteractionHand.MAIN_HAND);
                gunSwing = GUN_SWING_TICKS;
            }
        }
    }

    // ---- Recharge bar ----

    /** How far the installed weapon has recharged, from 0 to 1, or 1 if it's ready or the wait is too short to show. */
    static float progress(Player player, float partialTick) {
        Map.Entry<ItemStack, String> timer = timer(player);
        if (timer == null) return 1.0f;
        long readyAt = Cooldowns.readyAt(timer.getKey(), timer.getValue());
        long now = player.level().getGameTime();
        if (readyAt <= now) return 1.0f;
        if (readyAt != trackedReadyAt) {
            // A new recharge started (the client hears about it a moment after the shot).
            trackedReadyAt = readyAt;
            trackedFrom = now;
        }
        long total = readyAt - trackedFrom;
        if (total < SHORTEST_SHOWN) return 1.0f;
        return Math.min(1.0f, (now - trackedFrom + partialTick) / total);
    }

    public static void renderCooldown(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;
        float progress = progress(player, delta.getGameTimeDeltaPartialTick(false));
        if (progress >= 1.0f) return;

        AttackIndicatorStatus mode = mc.options.attackIndicator().get();
        boolean vanillaShown = player.getAttackStrengthScale(0.0f) < 1.0f;
        if (mode == AttackIndicatorStatus.CROSSHAIR) {
            if (!mc.options.getCameraType().isFirstPerson()) return;
            int x = graphics.guiWidth() / 2 - 8;
            int y = graphics.guiHeight() / 2 - 7 + 16 + (vanillaShown ? 6 : 0);
            //? if >=26.3 {
            /*// Drawn inverted against the world, like vanilla's crosshair.
            graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.CROSSHAIR, CROSSHAIR_BACKGROUND, x, y, 16, 4);
            graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.CROSSHAIR, CROSSHAIR_PROGRESS, 16, 4, 0, 0, x, y,
                    (int) (progress * 17.0f), 4);
            *///?} else {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            graphics.blitSprite(CROSSHAIR_BACKGROUND, x, y, 16, 4);
            graphics.blitSprite(CROSSHAIR_PROGRESS, 16, 4, 0, 0, x, y, (int) (progress * 17.0f), 4);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            //?}
        } else if (mode == AttackIndicatorStatus.HOTBAR) {
            int center = graphics.guiWidth() / 2;
            boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
            int x = offhandLeft ? center + 91 + 6 : center - 91 - 22;
            if (vanillaShown) x += offhandLeft ? 20 : -20;
            int y = graphics.guiHeight() - 20;
            int filled = (int) (progress * 19.0f);
            //? if <26.3 {
            RenderSystem.enableBlend();
            //?}
            graphics.blitSprite(HOTBAR_BACKGROUND, x, y, 18, 18);
            graphics.blitSprite(HOTBAR_PROGRESS, 18, 18, 0, 18 - filled, x, y + 18 - filled, 18, filled);
            //? if <26.3 {
            RenderSystem.disableBlend();
            //?}
        }
    }
}
