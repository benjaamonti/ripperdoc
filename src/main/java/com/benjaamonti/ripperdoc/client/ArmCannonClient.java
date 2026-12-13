package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Right-click with an empty hand fires the arm cannon, or the arc cannon. Aimed at a block, it fires only while sneaking,
 * so doors, chests and levers still work. V opens the magazine and B picks the next loaded slot.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class ArmCannonClient {
    private ArmCannonClient() {}

    /** The shot an empty right hand would fire: the arm cannon or the arc cannon, which can't be installed together. */
    @javax.annotation.Nullable
    private static net.minecraft.network.protocol.common.custom.CustomPacketPayload shot(Player player) {
        if (Minecraft.getInstance().screen != null || !player.getMainHandItem().isEmpty()) return null;
        if (Implants.isActive(player, ModItems.ARM_CANNON)) return ModNetwork.Action.Kind.ARM_CANNON_FIRE.payload();
        if (Implants.isActive(player, ModItems.ARC_CANNON)) return ModNetwork.Action.Kind.ARC_CANNON_FIRE.payload();
        return null;
    }

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        var shot = event.getHand() == InteractionHand.MAIN_HAND ? shot(event.getEntity()) : null;
        if (shot != null) PacketDistributor.sendToServer(shot);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        var shot = player.isShiftKeyDown() ? shot(player) : null;
        if (shot != null) {
            PacketDistributor.sendToServer(shot);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        while (KeyBinds.ARM_CANNON_MAGAZINE.consumeClick()) {
            if (mc.screen == null && !ArmCannon.installed(player).isEmpty()) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.ARM_CANNON_MAGAZINE.payload());
            }
        }
        while (KeyBinds.ARM_CANNON_CYCLE.consumeClick()) {
            if (mc.screen == null && !ArmCannon.installed(player).isEmpty()) {
                PacketDistributor.sendToServer(ModNetwork.Action.Kind.ARM_CANNON_CYCLE.payload());
            }
        }
    }
}
