package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.borg.BorgState;
import com.benjaamonti.ripperdoc.borg.Trial;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/**
 * The sky over a psychosis trial: it bleeds red when the trial starts, deeper every minute and
 * throbbing in the last ones, and fades back once it's over. Only the patient sees it.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class TrialSky {
    private static final float SKY_R = 0.45f, SKY_G = 0.02f, SKY_B = 0.05f;
    private static final float FOG_R = 0.32f, FOG_G = 0.01f, FOG_B = 0.03f;
    private static final float CLOUD_R = 0.35f, CLOUD_G = 0.06f, CLOUD_B = 0.08f;
    /** How far the color goes each tick: about five seconds to turn, three to clear. */
    private static final float RISE = 0.01f, FALL = 0.017f;

    private static float amount;
    private static float previous;

    private TrialSky() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        previous = amount;
        float target = target(Minecraft.getInstance().player);
        amount += Mth.clamp(target - amount, -FALL, RISE);
    }

    /** How red the sky should be now: from just under half in the first minute to all of it at the end. */
    static float target(LocalPlayer player) {
        if (player == null) return 0f;
        BorgState state = player.getData(ModAttachments.BORG);
        if (state.stage() != BorgState.Stage.TRIAL) return 0f;
        int phase = Trial.phase(state.elapsed(), state.totalSeconds());
        float base = 0.45f + 0.11f * (phase - 1);
        // From the third minute the red throbs, like a pulse.
        if (phase >= 3) base += 0.08f * Mth.sin(player.tickCount * 0.12f);
        return Mth.clamp(base, 0f, 1f);
    }

    public static boolean active() {
        return amount > 0f || previous > 0f;
    }

    public static float amount(float partialTick) {
        return Mth.clamp(Mth.lerp(partialTick, previous, amount), 0f, 1f);
    }

    public static Vec3 sky(Vec3 base, float partialTick) {
        float t = amount(partialTick);
        return new Vec3(Mth.lerp(t, base.x, SKY_R), Mth.lerp(t, base.y, SKY_G), Mth.lerp(t, base.z, SKY_B));
    }

    public static Vec3 clouds(Vec3 base, float partialTick) {
        float t = amount(partialTick);
        return new Vec3(Mth.lerp(t, base.x, CLOUD_R), Mth.lerp(t, base.y, CLOUD_G), Mth.lerp(t, base.z, CLOUD_B));
    }

    public static Vector3fc sky(Vector3fc base) {
        float t = amount(1f);
        return t <= 0f ? base : new Vector3f(Mth.lerp(t, base.x(), SKY_R), Mth.lerp(t, base.y(), SKY_G), Mth.lerp(t, base.z(), SKY_B));
    }

    public static Vector4fc clouds(Vector4fc base) {
        float t = amount(1f);
        return t <= 0f ? base : new Vector4f(Mth.lerp(t, base.x(), CLOUD_R), Mth.lerp(t, base.y(), CLOUD_G),
                Mth.lerp(t, base.z(), CLOUD_B), base.w());
    }

    /** The glow around the sun at dawn and dusk turns the color of blood too. */
    public static Vector4fc sunrise(Vector4fc base) {
        float t = amount(1f);
        return t <= 0f ? base : new Vector4f(Mth.lerp(t, base.x(), 0.8f), Mth.lerp(t, base.y(), 0.05f),
                Mth.lerp(t, base.z(), 0.05f), base.w());
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!active()) return;
        float t = amount((float) event.getPartialTick()) * 0.85f;
        event.setRed(Mth.lerp(t, event.getRed(), FOG_R));
        event.setGreen(Mth.lerp(t, event.getGreen(), FOG_G));
        event.setBlue(Mth.lerp(t, event.getBlue(), FOG_B));
    }
}
