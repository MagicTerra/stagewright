package net.magicterra.stagewright.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.TickRateManager;

/**
 * How long a tick of a client a scene run drives lasts. Vanilla never ticks a client faster than twenty times a second,
 * whatever its server's rate, so on a server ticking faster the client plays its player at a fraction of the server's
 * pace: the server sees the player hang in the air and kicks it for flying once a jump outlasts eighty of its ticks. A
 * driven client keeps its server's rate instead; any other client keeps vanilla's.
 */
public final class ClientTicks {

    private ClientTicks() {}

    /** The tick length in milliseconds a driven client keeps on {@code level}, or null to leave vanilla's. */
    public static Float targetMillis(ClientLevel level) {
        if (level == null || !ClientDirector.directed()) {
            return null;
        }
        TickRateManager rate = level.tickRateManager();
        // Not runsNormally, which holds while a frozen world steps. Frozen or stepping, vanilla's answer is the plain
        // twenty a second, and stepping counts on it.
        return rate.isFrozen() ? null : rate.millisecondsPerTick();
    }
}
