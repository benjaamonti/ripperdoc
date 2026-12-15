package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.surgery.SurgeryChamberBlock;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
//? if >=26.3 {
/*import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
*///?} else {
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
//?}

/**
 * The view from the operating table in first person: the patient lies on their back with the head
 * raised a little, looking down along their own body to their feet. They can turn their head to
 * watch the robot, as far as a neck turns. Their own head isn't drawn, since the eyes are in it.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class TableView {
    /** How far down the patient looks when laid on the table: at the belly, with the feet in view. */
    public static final float LOOK_DOWN = 32f;
    /** How far the head turns left or right, and up toward the robot or down at the chest. */
    private static final float MAX_TURN = 75f;
    private static final float MAX_UP = 80f;
    private static final float MAX_DOWN = 55f;
    /** Where the eyes are: over the top of the head, a little toward the feet. */
    private static final double EYES_UP = 0.42;
    private static final double EYES_FORWARD = 0.12;

    private static boolean wasOnTable;

    private TableView() {}

    /** The way the table points (from the feet to the head) if this entity lies on one, else null. */
    @Nullable
    public static Direction table(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isSleeping()) return null;
        return living.getSleepingPos().map(pos -> {
            BlockState state = living.level().getBlockState(pos);
            return state.getBlock() instanceof SurgeryChamberBlock ? state.getValue(SurgeryChamberBlock.FACING) : null;
        }).orElse(null);
    }

    /** True if this is the player we see through, lying on a table, seen in first person. */
    public static boolean seenFromInside(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.player && mc.options.getCameraType().isFirstPerson() && table(entity) != null;
    }

    /** The way to the feet. */
    private static float footYaw(Direction table) {
        return table.getOpposite().toYRot();
    }

    /** Where the camera looks from on the table, given the head's turn. Returns {yaw, pitch}. */
    public static float[] angles(Direction table, float yRot, float xRot) {
        float foot = footYaw(table);
        float turn = Mth.clamp(Mth.wrapDegrees(yRot - foot), -MAX_TURN, MAX_TURN);
        return new float[] {foot + turn, Mth.clamp(xRot, -MAX_UP, MAX_DOWN)};
    }

    /** Where the eyes are, from where the body lies (the middle of the table's head end). */
    public static Vec3 eyes(Direction table, Vec3 lying) {
        Direction foot = table.getOpposite();
        return lying.add(foot.getStepX() * EYES_FORWARD, EYES_UP, foot.getStepZ() * EYES_FORWARD);
    }

    /**
     * On getting onto the table, the patient looks at their feet. While there, the head keeps to
     * what a neck can do, so turning back is never a long way.
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        Direction table = player == null ? null : table(player);
        if (table == null) {
            wasOnTable = false;
            return;
        }
        float[] look = wasOnTable ? angles(table, player.getYRot(), player.getXRot()) : new float[] {footYaw(table), LOOK_DOWN};
        player.setYRot(look[0]);
        player.setXRot(look[1]);
        if (!wasOnTable) {
            player.yRotO = look[0];
            player.xRotO = look[1];
            player.setYHeadRot(look[0]);
        }
        wasOnTable = true;
    }

    //? if >=26.3 {
    /*// Called by a mixin after the player's own model is posed.
    public static void hideHead(PlayerModel model, AvatarRenderState state) {
        Player player = CyberlimbRendering.player(state);
        if (player != null && seenFromInside(player)) model.head.visible = false;
    }
    *///?} else {
    /** The eyes are inside the head, so the head and its hat layer aren't drawn. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        if (!seenFromInside(event.getEntity())) return;
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        model.head.visible = false;
        model.hat.visible = false;
    }
    //?}
}
