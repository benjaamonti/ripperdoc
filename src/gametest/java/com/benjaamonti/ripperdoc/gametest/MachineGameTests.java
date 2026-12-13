package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.machine.ChargerBlockEntity;
import com.benjaamonti.ripperdoc.machine.RadioBeacons;
import com.benjaamonti.ripperdoc.machine.RadioBlock;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private MachineGameTests() {}

    @SuppressWarnings("removal")
    @GameTest(template = "empty")
    public static void chargerFillsImplants(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 1, 0);
        helper.setBlock(pos, ModBlocks.CHARGER.get());
        //? if >=26.3 {
        /*ChargerBlockEntity charger = helper.getBlockEntity(pos, ChargerBlockEntity.class);
        *///?} else {
        ChargerBlockEntity charger = helper.getBlockEntity(pos);
        //?}
        charger.energy().receiveEnergy(ChargerBlockEntity.CAPACITY, false);
        int before = charger.energy().getEnergyStored();

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            CyberwareManager.install(player, new ItemStack(ModItems.INTERNAL_BATTERY.get()));
            int stored = CyberwareManager.data(player).storedEnergy();
            BlockPos abs = helper.absolutePos(pos);
            player.moveTo(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5);

            charger.chargeNow(helper.getLevel());
            int gained = CyberwareManager.data(player).storedEnergy() - stored;
            helper.assertValueEqual(gained, ChargerBlockEntity.PER_CHARGE, "energy given to the player");
            helper.assertValueEqual(before - charger.energy().getEnergyStored(), gained, "energy taken from the charger");

            // Someone standing away from the pad gets nothing.
            player.moveTo(abs.getX() + 5.5, abs.getY() + 1, abs.getZ() + 0.5);
            charger.chargeNow(helper.getLevel());
            helper.assertValueEqual(CyberwareManager.data(player).storedEnergy() - stored, gained, "no charge off the pad");
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(template = "empty")
    public static void radioBeaconNeedsTower(GameTestHelper helper) {
        BlockPos radio = new BlockPos(1, RadioBlock.TOWER_HEIGHT + 1, 1);
        BlockPos base = radio.below(RadioBlock.TOWER_HEIGHT);
        RadioBlock beacon = (RadioBlock) ModBlocks.RADIO_BEACON.get();
        helper.assertFalse(RadioBlock.hasTower(helper.getLevel(), helper.absolutePos(radio)), "no tower yet");
        for (int y = 0; y < RadioBlock.TOWER_HEIGHT; y++) {
            int r = y < RadioBlock.TOWER_BASE_HEIGHT ? 1 : 0;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    helper.setBlock(base.offset(x, y, z), ModBlocks.RADIO_POST.get());
                }
            }
        }
        helper.setBlock(radio, beacon);
        helper.assertTrue(RadioBlock.hasTower(helper.getLevel(), helper.absolutePos(radio)), "tower complete");
        helper.assertTrue(beacon.isWorking(helper.getLevel(), helper.absolutePos(radio)), "beacon on");

        helper.setBlock(base.offset(1, 2, 1), Blocks.AIR);
        helper.assertFalse(RadioBlock.hasTower(helper.getLevel(), helper.absolutePos(radio)), "broken tower");
        helper.assertFalse(beacon.isWorking(helper.getLevel(), helper.absolutePos(radio)), "beacon off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void strongestRadioWins(GameTestHelper helper) {
        BlockPos kit = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos big = kit.offset(100, 0, 0);
        try {
            RadioBeacons.set(helper.getLevel(), kit, RadioBeacons.Tier.RADIO, true);
            RadioBeacons.set(helper.getLevel(), big, RadioBeacons.Tier.LARGE_RADIO, true);
            helper.assertValueEqual(RadioBeacons.strongestAt(helper.getLevel(), kit.getX() + 40, kit.getY(), kit.getZ()),
                    RadioBeacons.Tier.LARGE_RADIO, "covered by both, the large one wins");
            helper.assertValueEqual(RadioBeacons.strongestAt(helper.getLevel(), kit.getX() - 60, kit.getY(), kit.getZ()),
                    RadioBeacons.Tier.RADIO, "only the kit reaches");
            helper.assertTrue(RadioBeacons.strongestAt(helper.getLevel(), kit.getX() - 200, kit.getY(), kit.getZ()) == null,
                    "out of range");
        } finally {
            RadioBeacons.set(helper.getLevel(), kit, RadioBeacons.Tier.RADIO, false);
            RadioBeacons.set(helper.getLevel(), big, RadioBeacons.Tier.LARGE_RADIO, false);
        }
        helper.succeed();
    }
}
