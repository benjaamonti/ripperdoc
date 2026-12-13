//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.gametest.compat;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

// Mock players on 26.3 start at 0, 0, 0 inside the ground, since the login step that finds a spawn point
// is skipped, and stay invulnerable until their client says it has loaded, which never happens.
// These put them back where 1.21.1 put them: standing at the world spawn, open to harm.
public final class MockPlayers {
    private MockPlayers() {}

    public static ServerPlayer inLevel(GameTestHelper test) {
        return ready(test.makeMockServerPlayerInLevel());
    }

    public static ServerPlayer ready(ServerPlayer player) {
        ServerLevel level = player.level();
        player.snapTo(Vec3.atBottomCenterOf(player.adjustSpawnLocation(level, level.getRespawnData().pos())), 0.0f, 0.0f);
        player.connection.markClientLoaded();
        return player;
    }
}
*///?}
