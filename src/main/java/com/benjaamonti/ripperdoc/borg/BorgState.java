package com.benjaamonti.ripperdoc.borg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Where a player stands on the way to going full borg: in the final surgery, living through the
 * cyberpsychosis that follows it, or shut down for lack of power once converted. Saved and synced,
 * so the screen can show it. Whether the body is already all machine is kept with the cyberware itself.
 */
public final class BorgState {
    public enum Stage implements StringRepresentable {
        NONE("none"),
        /** Held in the surgery chamber while the neural core goes in. */
        SURGERY("surgery"),
        /** The conversion's cyberpsychosis, with containment squads coming. */
        TRIAL("trial");

        public static final Codec<Stage> CODEC = StringRepresentable.fromEnum(Stage::values);
        private final String name;

        Stage(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private Stage stage = Stage.NONE;
    /** Seconds left of the surgery or the trial. */
    private int secondsLeft;
    /** Length of the stage, so the screen can show how far along it is. */
    private int totalSeconds;
    /** Squad waves sent so far in the trial. */
    private int wavesSent;
    private int totalWaves;
    /** The bottom half of the surgery chamber, while in surgery. */
    @Nullable
    private GlobalPos chamber;
    /** Seconds left of a shutdown for lack of power. */
    private int shutdownLeft;

    public BorgState() {}

    private BorgState(Stage stage, int secondsLeft, int totalSeconds, int wavesSent, int totalWaves,
                      Optional<GlobalPos> chamber, int shutdownLeft) {
        this.stage = stage;
        this.secondsLeft = secondsLeft;
        this.totalSeconds = totalSeconds;
        this.wavesSent = wavesSent;
        this.totalWaves = totalWaves;
        this.chamber = chamber.orElse(null);
        this.shutdownLeft = shutdownLeft;
    }

    public Stage stage() {
        return stage;
    }

    public int secondsLeft() {
        return secondsLeft;
    }

    public int totalSeconds() {
        return totalSeconds;
    }

    public int wavesSent() {
        return wavesSent;
    }

    public int totalWaves() {
        return totalWaves;
    }

    @Nullable
    public GlobalPos chamber() {
        return chamber;
    }

    public int shutdownLeft() {
        return shutdownLeft;
    }

    public boolean isShutDown() {
        return shutdownLeft > 0;
    }

    void startSurgery(GlobalPos chamber, int seconds) {
        stage = Stage.SURGERY;
        this.chamber = chamber;
        secondsLeft = totalSeconds = seconds;
        wavesSent = totalWaves = 0;
    }

    void startTrial(int seconds, int waves) {
        stage = Stage.TRIAL;
        chamber = null;
        secondsLeft = totalSeconds = seconds;
        wavesSent = 0;
        totalWaves = waves;
    }

    void reset() {
        stage = Stage.NONE;
        chamber = null;
        secondsLeft = totalSeconds = wavesSent = totalWaves = 0;
    }

    void countDown() {
        if (secondsLeft > 0) secondsLeft--;
    }

    void waveSent() {
        wavesSent++;
    }

    void setShutdownLeft(int seconds) {
        shutdownLeft = Math.max(0, seconds);
    }

    /** Seconds since the stage began. */
    public int elapsed() {
        return totalSeconds - secondsLeft;
    }

    public static final Codec<BorgState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Stage.CODEC.optionalFieldOf("stage", Stage.NONE).forGetter(BorgState::stage),
            Codec.INT.optionalFieldOf("seconds_left", 0).forGetter(BorgState::secondsLeft),
            Codec.INT.optionalFieldOf("total_seconds", 0).forGetter(BorgState::totalSeconds),
            Codec.INT.optionalFieldOf("waves_sent", 0).forGetter(BorgState::wavesSent),
            Codec.INT.optionalFieldOf("total_waves", 0).forGetter(BorgState::totalWaves),
            GlobalPos.CODEC.optionalFieldOf("chamber").forGetter(state -> Optional.ofNullable(state.chamber)),
            Codec.INT.optionalFieldOf("shutdown", 0).forGetter(BorgState::shutdownLeft)
    ).apply(instance, BorgState::new));

    public static final StreamCodec<FriendlyByteBuf, BorgState> STREAM_CODEC = StreamCodec.of(
            (buf, state) -> {
                buf.writeVarInt(state.stage.ordinal());
                buf.writeVarInt(state.secondsLeft);
                buf.writeVarInt(state.totalSeconds);
                buf.writeVarInt(state.wavesSent);
                buf.writeVarInt(state.totalWaves);
                buf.writeVarInt(state.shutdownLeft);
            },
            buf -> new BorgState(Stage.values()[buf.readVarInt()], buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), Optional.empty(), buf.readVarInt()));

    /** The position of a chamber, for code that only has a block position at hand. */
    public boolean isChamber(GlobalPos pos) {
        return chamber != null && chamber.equals(pos);
    }

    static GlobalPos at(net.minecraft.world.level.Level level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos.immutable());
    }
}
