package com.benjaamonti.ripperdoc.command;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.Humanity;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.implant.LimbEffects;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

/**
 * {@code /ripperdoc} admin and debug commands.
 */
public final class RipperdocCommand {
    private static final DynamicCommandExceptionType UNKNOWN_SLOT =
            new DynamicCommandExceptionType(name -> Component.translatable("ripperdoc.command.unknown_slot", name));

    private static final SuggestionProvider<CommandSourceStack> SLOTS = (context, builder) ->
            SharedSuggestionProvider.suggest(Arrays.stream(BodySlot.values()).map(BodySlot::getSerializedName), builder);

    private RipperdocCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("ripperdoc")
                .then(Commands.literal("info")
                        .executes(c -> info(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .requires(s -> s.hasPermission(2))
                                .executes(c -> info(c.getSource(), EntityArgument.getPlayer(c, "target")))))
                .then(Commands.literal("install")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("implant", ItemArgument.item(context))
                                        .executes(c -> install(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                                                //? if >=26.3 {
                                                /*ItemArgument.getItem(c, "implant").createItemStack(1))))))
                                                *///?} else {
                                                ItemArgument.getItem(c, "implant").createItemStack(1, false))))))
                                                //?}
                .then(Commands.literal("remove")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("slot", StringArgumentType.word())
                                        .suggests(SLOTS)
                                        .then(Commands.argument("number", IntegerArgumentType.integer(1, BodySlot.MAX_CAPACITY))
                                                .executes(c -> remove(c.getSource(), EntityArgument.getPlayer(c, "target"),
                                                        slot(StringArgumentType.getString(c, "slot")),
                                                        IntegerArgumentType.getInteger(c, "number") - 1))))))
                // Anyone can switch their own implants on and off, or open the fine manipulators' crafting grid.
                .then(Commands.literal("toggle")
                        .then(Commands.argument("slot", StringArgumentType.word())
                                .suggests(SLOTS)
                                .then(Commands.argument("number", IntegerArgumentType.integer(1, BodySlot.MAX_CAPACITY))
                                        .executes(c -> toggle(c.getSource(), c.getSource().getPlayerOrException(),
                                                slot(StringArgumentType.getString(c, "slot")),
                                                IntegerArgumentType.getInteger(c, "number") - 1)))))
                .then(Commands.literal("craft")
                        .executes(c -> craft(c.getSource(), c.getSource().getPlayerOrException())))
                .then(Commands.literal("clear")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> clear(c.getSource(), EntityArgument.getPlayers(c, "targets")))))
                .then(Commands.literal("reset")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> reset(c.getSource(), EntityArgument.getPlayers(c, "targets")))))
                .then(Commands.literal("humanity")
                        .requires(s -> s.hasPermission(2))
                        // Without players it's for whoever runs it, like info. Listed first so a bare number isn't
                        // read as a player's name.
                        .then(Commands.argument("bonus", IntegerArgumentType.integer(0))
                                .executes(c -> setBonusHumanity(c.getSource(), List.of(c.getSource().getPlayerOrException()),
                                        IntegerArgumentType.getInteger(c, "bonus"))))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("bonus", IntegerArgumentType.integer(0))
                                        .executes(c -> setBonusHumanity(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                                                IntegerArgumentType.getInteger(c, "bonus"))))))
                .then(Commands.literal("energy")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(c -> setEnergy(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                                                IntegerArgumentType.getInteger(c, "amount"))))))
                .then(Commands.literal("borg")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.literal("on")
                                        .executes(c -> borg(c.getSource(), EntityArgument.getPlayers(c, "targets"), "on")))
                                .then(Commands.literal("off")
                                        .executes(c -> borg(c.getSource(), EntityArgument.getPlayers(c, "targets"), "off")))
                                .then(Commands.literal("trial")
                                        .executes(c -> borg(c.getSource(), EntityArgument.getPlayers(c, "targets"), "trial"))))));
    }

    /** Makes players full borgs, turns them back, or starts the psychosis trial. For testing and admins. */
    private static int borg(CommandSourceStack source, Collection<ServerPlayer> targets, String mode) {
        for (ServerPlayer player : targets) {
            switch (mode) {
                case "on" -> com.benjaamonti.ripperdoc.borg.Trial.complete(player);
                case "off" -> {
                    CyberwareManager.ensureInitialized(player).setBorg(false);
                    CyberwareManager.refresh(player);
                }
                default -> com.benjaamonti.ripperdoc.borg.Trial.start(player);
            }
        }
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.borg_" + mode, targets.size()), true);
        return targets.size();
    }

    private static BodySlot slot(String name) throws CommandSyntaxException {
        BodySlot slot = BodySlot.byName(name);
        if (slot == null) throw UNKNOWN_SLOT.create(name);
        return slot;
    }

    private static int info(CommandSourceStack source, ServerPlayer player) {
        CyberwareData data = CyberwareManager.data(player);
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.info.header", player.getDisplayName())
                .withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.info.humanity",
                data.humanity(), data.maxHumanity(), data.psychosisLevel()), false);
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.info.energy",
                data.storedEnergy(), data.energyCapacity(), data.energyProduction(), data.energyDemand()), false);

        List<CyberwareData.Entry> entries = data.entries();
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("ripperdoc.command.info.none").withStyle(ChatFormatting.GRAY), false);
        }
        boolean[] powered = data.powered();
        for (int i = 0; i < entries.size(); i++) {
            CyberwareData.Entry entry = entries.get(i);
            MutableComponent line = Component.translatable("ripperdoc.command.info.entry",
                    entry.slot().displayName(), entry.index() + 1, entry.stack().getHoverName());
            if (i < powered.length && !powered[i]) {
                line.append(Component.translatable("ripperdoc.command.info.unpowered").withStyle(ChatFormatting.RED));
            }
            source.sendSuccess(() -> line, false);
        }
        return entries.size();
    }

    private static int install(CommandSourceStack source, Collection<ServerPlayer> targets, ItemStack stack) {
        int installed = 0;
        for (ServerPlayer player : targets) {
            CyberwareManager.Installation installation = CyberwareManager.install(player, stack, true);
            CyberwareManager.InstallResult result = installation.result();
            if (result == CyberwareManager.InstallResult.SUCCESS) {
                installed++;
                if (!installation.replaced().isEmpty()) player.getInventory().placeItemBackInInventory(installation.replaced());
                source.sendSuccess(() -> Component.translatable("ripperdoc.command.installed",
                        stack.getHoverName(), player.getDisplayName()), true);
            } else {
                source.sendFailure(Component.translatable("ripperdoc.command.install_failed",
                        player.getDisplayName(), result.message()));
            }
        }
        return installed;
    }

    private static int remove(CommandSourceStack source, ServerPlayer player, BodySlot slot, int index) {
        CyberwareManager.Removal removal = CyberwareManager.remove(player, slot, index);
        if (removal.result() != CyberwareManager.RemoveResult.SUCCESS) {
            source.sendFailure(removal.result().message());
            return 0;
        }
        player.getInventory().placeItemBackInInventory(removal.stack());
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.removed",
                removal.stack().getHoverName(), player.getDisplayName()), true);
        return 1;
    }

    private static int toggle(CommandSourceStack source, ServerPlayer player, BodySlot slot, int index) {
        if (!CyberwareManager.toggle(player, slot, index)) {
            source.sendFailure(Component.translatable("ripperdoc.command.not_toggleable"));
            return 0;
        }
        ItemStack stack = CyberwareManager.data(player).get(slot).get(index);
        boolean on = ImplantItem.isEnabled(stack);
        source.sendSuccess(() -> Component.translatable(on ? "ripperdoc.command.toggled_on" : "ripperdoc.command.toggled_off",
                stack.getHoverName()), false);
        return 1;
    }

    private static int craft(CommandSourceStack source, ServerPlayer player) {
        if (!LimbEffects.openPortableCrafting(player)) {
            source.sendFailure(Component.translatable("ripperdoc.command.no_manipulators"));
            return 0;
        }
        return 1;
    }

    private static int clear(CommandSourceStack source, Collection<ServerPlayer> targets) {
        int total = 0;
        for (ServerPlayer player : targets) {
            List<ItemStack> removed = CyberwareManager.clear(player);
            removed.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            total += removed.size();
        }
        int count = total;
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.cleared", count, targets.size()), true);
        return total;
    }

    /**
     * Gets a player out of a broken state: natural body back, implants returned to the inventory,
     * no rejection, cyberpsychosis or missing-part effects, full health and air.
     */
    private static int reset(CommandSourceStack source, Collection<ServerPlayer> targets) {
        for (ServerPlayer player : targets) {
            List<ItemStack> removed = CyberwareManager.clear(player);
            removed.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            CyberwareManager.data(player).setStoredEnergy(0);
            for (var effect : List.of(ModEffects.REJECTION, MobEffects.CONFUSION, MobEffects.WEAKNESS, MobEffects.HUNGER,
                    MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DARKNESS, MobEffects.BLINDNESS)) {
                player.removeEffect(effect);
            }
            if (player.isAlive()) {
                player.setHealth(player.getMaxHealth());
                player.setAirSupply(player.getMaxAirSupply());
            }
            CyberwareManager.refresh(player);
        }
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.reset", targets.size()), true);
        return targets.size();
    }

    /** Sets the maximum humanity a player gained from engrams. The cap still applies. */
    private static int setBonusHumanity(CommandSourceStack source, Collection<ServerPlayer> targets, int bonus) {
        for (ServerPlayer player : targets) {
            CyberwareManager.data(player).setBonusHumanity(bonus);
            CyberwareManager.refresh(player);
        }
        int base = RipperdocConfig.MAX_HUMANITY.getAsInt();
        int cap = RipperdocConfig.HUMANITY_CAP.getAsInt();
        int max = Humanity.max(base, cap, bonus);
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.humanity_set", bonus, targets.size(), max), true);
        if (base + bonus > max) {
            source.sendSuccess(() -> Component.translatable("ripperdoc.command.humanity_capped", max)
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        return targets.size();
    }

    private static int setEnergy(CommandSourceStack source, Collection<ServerPlayer> targets, int amount) {
        for (ServerPlayer player : targets) {
            CyberwareManager.data(player).setStoredEnergy(amount);
            CyberwareManager.refresh(player);
        }
        source.sendSuccess(() -> Component.translatable("ripperdoc.command.energy_set", amount, targets.size()), true);
        return targets.size();
    }
}
