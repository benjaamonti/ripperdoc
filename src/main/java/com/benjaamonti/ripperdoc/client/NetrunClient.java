package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.netrun.NetrunNetwork;
import com.benjaamonti.ripperdoc.netrun.Quickhack;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The netrunning key (H): look at a target to open its quickhack menu, or trace an intrusion back
 * while one is coming in. Also draws the upload and intrusion lines under the crosshair.
 */
public final class NetrunClient {
    /** How far the client looks for a target; the server checks the real range. */
    private static final double PICK_RANGE = 128.0;
    private static final int OUTGOING_COLOR = 0xFF40D0E0;
    private static final int INCOMING_COLOR = 0xFFFF4040;

    private static NetrunNetwork.Status current = NetrunNetwork.Status.CLEAR;
    private static int age;

    private NetrunClient() {}

    public static void tick(Player player) {
        if (current.role() != NetrunNetwork.Status.NONE && ++age > 30) current = NetrunNetwork.Status.CLEAR;
        while (KeyBinds.NETRUN.consumeClick()) press(player);
    }

    private static void press(Player player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        if (current.role() == NetrunNetwork.Status.INCOMING) {
            PacketDistributor.sendToServer(NetrunNetwork.Trace.INSTANCE);
            return;
        }
        if (!Implants.isActive(player, ModItems.CYBERDECK)) {
            player.displayClientMessage(Component.translatable("ripperdoc.netrun.no_cyberdeck").withStyle(ChatFormatting.RED), true);
            return;
        }
        LivingEntity target = pick(player);
        if (target == null) {
            player.displayClientMessage(Component.translatable("ripperdoc.netrun.no_target").withStyle(ChatFormatting.RED), true);
        } else {
            PacketDistributor.sendToServer(new NetrunNetwork.Scan(target.getId()));
        }
    }

    /** The living thing under the crosshair, however far, unless a block is in the way. */
    @Nullable
    private static LivingEntity pick(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(PICK_RANGE));
        HitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(look.scale(PICK_RANGE)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area,
                (Entity e) -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    public static void openMenu(NetrunNetwork.Menu menu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) mc.setScreen(new QuickhackScreen(menu));
    }

    public static void openBreach(NetrunNetwork.BreachStart start) {
        Minecraft.getInstance().setScreen(new BreachScreen(start));
    }

    public static void status(NetrunNetwork.Status status) {
        current = status;
        age = 0;
        Minecraft mc = Minecraft.getInstance();
        if (status.role() == NetrunNetwork.Status.NONE && mc.screen instanceof BreachScreen breach) breach.closeWithoutSending();
    }

    public static void clear() {
        current = NetrunNetwork.Status.CLEAR;
    }

    /** The upload line under the crosshair. */
    public static void renderHud(GuiGraphics graphics, Font font) {
        if (current.role() == NetrunNetwork.Status.NONE) return;
        Quickhack hack = Quickhack.byId(current.hack());
        Component name = hack == null ? Component.literal(current.hack()) : hack.displayName();
        int percent = Math.round(current.progress() * 100);
        Component line;
        int color;
        if (current.role() == NetrunNetwork.Status.OUTGOING) {
            line = Component.translatable("ripperdoc.hud.netrun.uploading", name, current.other(), percent);
            color = OUTGOING_COLOR;
        } else {
            Component who = current.other().isEmpty()
                    ? Component.translatable("ripperdoc.hud.netrun.unknown")
                    : Component.literal(current.other());
            line = Component.translatable("ripperdoc.hud.netrun.incoming", name, who, percent, KeyBinds.NETRUN.getTranslatedKeyMessage());
            color = INCOMING_COLOR;
        }
        int x = (graphics.guiWidth() - font.width(line)) / 2;
        int y = graphics.guiHeight() / 2 + 14;
        graphics.drawString(font, line, x, y, color, true);
        int width = 100;
        int bx = (graphics.guiWidth() - width) / 2;
        graphics.fill(bx, y + 11, bx + width, y + 13, 0xA0101418);
        graphics.fill(bx, y + 11, bx + Math.round(width * Math.min(1f, current.progress())), y + 13, color);
    }
}
