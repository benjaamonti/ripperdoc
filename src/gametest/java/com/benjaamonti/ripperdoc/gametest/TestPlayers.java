package com.benjaamonti.ripperdoc.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/** Players for game tests. */
final class TestPlayers {
    private TestPlayers() {}

    /**
     * A test player that, unlike the helper's, isn't creative underneath, and whose first three
     * seconds of spawn protection are over, so mobs can target it and it takes damage.
     */
    static ServerPlayer survivor(GameTestHelper helper) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-survivor"), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(),
                cookie.clientInformation()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        //? if >=26.3 {
        /*com.benjaamonti.ripperdoc.gametest.compat.MockPlayers.ready(player);
        *///?}
        player.setGameMode(GameType.SURVIVAL);
        for (int i = 0; i < 61; i++) player.tick();
        return player;
    }
}
