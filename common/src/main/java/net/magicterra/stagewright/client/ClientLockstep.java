package net.magicterra.stagewright.client;

import java.util.ArrayDeque;
import java.util.Deque;
import net.magicterra.stagewright.lockstep.ServerLockstep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ServerboundPongPacket;

/**
 * The client half of {@link ServerLockstep}: a client a scene run drives runs one tick for each lockstep ping its
 * server sends, and answers the ping once that tick has run and sent its input. While the pings come, the client's own
 * clock decides nothing; when they stop for {@link #QUIET_NANOS}, as they do on a frozen server or one that is not a
 * scene's, it ticks by its clock again. Client thread only.
 */
public final class ClientLockstep {

    /** How long without a ping before the client goes back to its own clock. */
    private static final long QUIET_NANOS = 250_000_000L;

    /** Vanilla's most ticks in one frame. */
    private static final int MOST_TICKS_A_FRAME = 10;

    /** The pings still to be answered, one tick each, oldest first. */
    private static final Deque<Integer> OWED = new ArrayDeque<>();

    private static long pingedAt;

    private ClientLockstep() {}

    /** A ping from the server: true when it is answered after a tick rather than now, as vanilla would. */
    public static boolean defer(Minecraft minecraft, int id) {
        if (!ServerLockstep.ours(id) || !inStep(minecraft)) {
            return false;
        }
        OWED.add(id);
        pingedAt = System.nanoTime();
        return true;
    }

    /** The ticks this frame runs: one for each ping owed, while pings come; else the count of the client's clock. */
    public static int ticks(Minecraft minecraft, int byTheClock) {
        if (OWED.isEmpty()) {
            return System.nanoTime() - pingedAt > QUIET_NANOS ? byTheClock : 0;
        }
        if (!inStep(minecraft)) {
            while (!OWED.isEmpty()) {
                answer(minecraft);
            }
            return byTheClock;
        }
        return Math.min(OWED.size(), MOST_TICKS_A_FRAME);
    }

    /** After a client tick: answers the ping it was run for. */
    public static void afterTick(Minecraft minecraft) {
        if (!OWED.isEmpty()) {
            answer(minecraft);
        }
    }

    private static void answer(Minecraft minecraft) {
        int id = OWED.poll();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            connection.send(new ServerboundPongPacket(id));
        }
    }

    /** A client a scene run drives, in a world whose server ticks normally. */
    private static boolean inStep(Minecraft minecraft) {
        return ClientDirector.directed()
                && minecraft.level != null
                && minecraft.level.tickRateManager().runsNormally();
    }
}
