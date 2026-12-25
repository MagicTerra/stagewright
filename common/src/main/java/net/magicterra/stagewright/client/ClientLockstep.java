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
 * clock decides nothing; on a frozen or stepping server, or once they stop for several ticks, as they do on a server
 * that is not a scene's, it ticks by its clock again. Client thread only.
 */
public final class ClientLockstep {

    /** How long without a ping before the client goes back to its own clock, at the least. */
    private static final long QUIET_NANOS = 250_000_000L;

    /** The same in the server's ticks: at a few ticks a second, pings are further apart than the time above. */
    private static final int QUIET_TICKS = 5;

    /** Vanilla's most ticks in one frame. */
    private static final int MOST_TICKS_A_FRAME = 10;

    /** The pings still to be answered, one tick each, oldest first. */
    private static final Deque<Integer> OWED = new ArrayDeque<>();

    private static long pingedAt;

    private ClientLockstep() {}

    /** A ping from the server: true when it is answered after a tick rather than now, as vanilla would. */
    public static boolean defer(Minecraft minecraft, int id) {
        if (!ServerLockstep.isPing(id) || !ClientDirector.directed()) {
            return false;
        }
        OWED.add(id);
        if (!inStep(minecraft)) {
            answerAll(minecraft);
            return true;
        }
        // Only the newest answer counts after a stall this long; vanilla's clock drops the ticks past these too.
        if (OWED.size() > MOST_TICKS_A_FRAME) {
            OWED.remove();
        }
        pingedAt = System.nanoTime();
        return true;
    }

    /** The ticks this frame runs: one for each ping owed, while pings come; else the count of the client's clock. */
    public static int ticks(Minecraft minecraft, int byTheClock) {
        if (!inStep(minecraft)) {
            answerAll(minecraft);
            return byTheClock;
        }
        if (OWED.isEmpty()) {
            long quiet = Math.max(
                    QUIET_NANOS, QUIET_TICKS * minecraft.level.tickRateManager().nanosecondsPerTick());
            return System.nanoTime() - pingedAt > quiet ? byTheClock : 0;
        }
        return Math.min(OWED.size(), MOST_TICKS_A_FRAME);
    }

    /** After a client tick: answers the ping it was run for. */
    public static void afterTick(Minecraft minecraft) {
        if (!OWED.isEmpty()) {
            answer(minecraft);
        }
    }

    private static void answerAll(Minecraft minecraft) {
        while (!OWED.isEmpty()) {
            answer(minecraft);
        }
    }

    private static void answer(Minecraft minecraft) {
        int id = OWED.poll();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            connection.send(new ServerboundPongPacket(ServerLockstep.answerTo(id)));
        }
    }

    /** A client a scene run drives, in a world that is neither frozen nor stepping. */
    private static boolean inStep(Minecraft minecraft) {
        return ClientDirector.directed()
                && minecraft.level != null
                && !minecraft.level.tickRateManager().isFrozen();
    }
}
