package net.magicterra.stagewright.jupiter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RunningClockTest {

    private static final long LONGEST_GAP = 100;

    @Test
    void ticksCountTheTimeBetweenThem() {
        RunningClock clock = new RunningClock(LONGEST_GAP);
        clock.tick(1000);
        assertEquals(0, clock.nanos(), "the first tick only starts the clock");
        clock.tick(1050);
        clock.tick(1130);
        assertEquals(130, clock.nanos());
    }

    @Test
    void pauseCountsOnlyTheLongestGap() {
        RunningClock clock = new RunningClock(LONGEST_GAP);
        clock.tick(1000);
        clock.tick(1050);
        clock.tick(90_000);
        clock.tick(90_020);
        assertEquals(50 + LONGEST_GAP + 20, clock.nanos());
    }

    @Test
    void theTimeBetweenTwoServersCountsNothing() {
        RunningClock clock = new RunningClock(LONGEST_GAP);
        clock.tick(1000);
        clock.tick(1040);
        clock.stop();
        clock.tick(5000);
        assertEquals(40, clock.nanos());
        clock.tick(5030);
        assertEquals(70, clock.nanos());
    }
}
