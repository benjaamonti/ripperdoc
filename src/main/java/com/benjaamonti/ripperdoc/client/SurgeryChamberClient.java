package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** The operating table on the client: no bed screen, and arms on every machine. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class SurgeryChamberClient {
    private SurgeryChamberClient() {}

    /**
     * Lying on the table opens the game's bed screen, with its Leave Bed button. The table is not a
     * bed and the patient doesn't get to leave halfway, so it stays shut: they can look around and
     * watch the robot, and get up when it's done.
     */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof InBedChatScreen)) return;
        var player = Minecraft.getInstance().player;
        if (player != null && SurgeryChamberBlockEntity.onTable(player)) event.setCanceled(true);
    }

    /**
     * Machines built before the chamber kept its own block entity have none yet, and the arms are
     * drawn from it. Make it here, so every machine shows its arms.
     */
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.getLevel().isClientSide() || !(event.getChunk() instanceof LevelChunk chunk)) return;
        LevelChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection section = sections[s];
            if (section.hasOnlyAir() || !section.maybeHas(SurgeryChamberClient::isCore)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(s) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (!isCore(section.getBlockState(x, y, z))) continue;
                        BlockPos pos = chunk.getPos().getBlockAt(x, baseY + y, z);
                        chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
                    }
                }
            }
        }
    }

    private static boolean isCore(BlockState state) {
        return state.getBlock() instanceof SurgeryChamberBlock && SurgeryChamberBlock.isCore(state);
    }
}
