package net.magicterra.stagewright.lockstep;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.magicterra.stagewright.StageWrightCommon;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Keeps a scene server one tick ahead of the clients it drives, and no more: after each tick it pings every player, and
 * it starts the next tick only once each client that answers these pings has run a tick of its own after this one and
 * said so.
 *
 * <p>Left to their own clocks, a client ticks at some point between two server ticks, wherever its frames fall. At
 * twenty ticks a second that point almost always comes after the server's last tick reached it and before its own input
 * is due; at a hundred it often does not, so the client acts on a tick-old picture or its input lands a tick late, and
 * the scenes that hinge on one tick, a sword swing before a creeper lights or a shield raised before a fireball lands,
 * passed or failed by chance. In step, every client tick sees the server's last tick and its input reaches the next
 * one, as at twenty ticks a second, however fast the server is set to tick.
 *
 * <p>The pings are vanilla's, tagged so a ping of anyone else's passes untouched. A driven client tags its answer
 * differently, so any other client, which echoes the ping at once, is never waited for; and a driven client that stops
 * answering is waited for at most {@link #WAIT_LIMIT_NANOS}, then not again until it answers. Server thread only.
 */
public final class ServerLockstep {

    /** The high half of a lockstep ping's id. */
    private static final int TAG = 0x53570000;

    /** The high half of a driven client's answer; a vanilla client echoes {@link #TAG} instead. */
    private static final int ANSWER_TAG = 0x53580000;

    private static final int TAG_MASK = 0xFFFF0000;

    /** How long a tick waits for a client before going on without it. */
    private static final long WAIT_LIMIT_NANOS = 1_000_000_000L;

    /** What a client that owes no answer owes. */
    private static final int NOTHING = 0;

    /** Only a scene server keeps its clients in step. */
    private static final boolean ENABLED = System.getProperty("stagewright.scene.world") != null;

    /** Each connection that answers lockstep pings, and the id of the ping it still owes, or {@link #NOTHING}. */
    private static final Map<PacketListener, Integer> OWED = new HashMap<>();

    private static int tick;

    private static long pingedAt;

    private ServerLockstep() {}

    /** Whether {@code id} is a lockstep ping's. */
    public static boolean isPing(int id) {
        return (id & TAG_MASK) == TAG;
    }

    /** The id a driven client answers the ping {@code id} with. */
    public static int answerTo(int id) {
        return ANSWER_TAG | id & ~TAG_MASK;
    }

    /** Whether {@code id} is a driven client's answer to a lockstep ping of this server's. */
    public static boolean isAnswer(int id) {
        return ENABLED && (id & TAG_MASK) == ANSWER_TAG;
    }

    /** At the end of a server tick: pings every player, and owes an answer from each that answers them. */
    public static void afterTick(MinecraftServer server) {
        if (!ENABLED) {
            return;
        }
        if (server.tickRateManager().isFrozen()) {
            // Not runsNormally, which holds while a frozen world steps. Frozen or stepping, a client keeps its own
            // clock, so nothing is owed.
            OWED.replaceAll((connection, id) -> NOTHING);
            return;
        }
        tick = (tick + 1) & ~TAG_MASK;
        int id = TAG | tick;
        Set<PacketListener> present = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            present.add(player.connection);
            player.connection.send(new ClientboundPingPacket(id));
            OWED.computeIfPresent(player.connection, (connection, before) -> id);
        }
        OWED.keySet().retainAll(present);
        pingedAt = System.nanoTime();
    }

    /** {@code connection} sent the answer {@code id}; the first answer makes it a client the server waits for. */
    public static void answered(PacketListener connection, int id) {
        Integer owed = OWED.get(connection);
        if (owed == null || answerTo(owed) == id) {
            OWED.put(connection, NOTHING);
        }
    }

    /** Whether the server should go on running tasks rather than start its next tick. */
    public static boolean waiting() {
        if (!ENABLED) {
            return false;
        }
        // One that left is only taken off the player list by the tick being held.
        OWED.keySet().removeIf(connection -> !connection.isAcceptingMessages());
        if (!owesAny()) {
            return false;
        }
        if (System.nanoTime() - pingedAt < WAIT_LIMIT_NANOS) {
            return true;
        }
        int dropped = OWED.size();
        OWED.values().removeIf(owed -> owed != NOTHING);
        StageWrightCommon.LOG.warn(
                "[{}] {} client(s) did not answer a tick within {} ms; the server goes on without them until they answer",
                StageWrightCommon.MOD_ID,
                dropped - OWED.size(),
                WAIT_LIMIT_NANOS / 1_000_000L);
        return false;
    }

    private static boolean owesAny() {
        for (int owed : OWED.values()) {
            if (owed != NOTHING) {
                return true;
            }
        }
        return false;
    }
}
