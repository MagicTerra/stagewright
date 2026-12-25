package net.magicterra.stagewright.lockstep;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The ids that tell a driven client's answer from the echo any other client sends back at once. */
class ServerLockstepTest {

    private static final int PING = 0x53570000 | 41;

    @Test
    void aDrivenClientsAnswerIsNotThePingAVanillaClientEchoes() {
        assertTrue(ServerLockstep.isPing(PING));
        assertFalse(ServerLockstep.isPing(ServerLockstep.answerTo(PING)));
        assertNotEquals(ServerLockstep.answerTo(PING), ServerLockstep.answerTo(PING + 1));
    }

    @Test
    void aServerThatIsNotAScenesTakesNoAnswers() {
        assertFalse(ServerLockstep.isAnswer(ServerLockstep.answerTo(PING)));
    }
}
