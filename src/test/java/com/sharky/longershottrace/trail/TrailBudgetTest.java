package com.sharky.longershottrace.trail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class TrailBudgetTest {

    @Test
    void acceptsUpToBudgetThenRejectsUntilExpiry() {
        TrailBudget budget = new TrailBudget(16, 10, 100);
        budget.beginTick(100);
        for (int i = 0; i < 10; i++) {
            assertTrue(budget.tryAccept(3, () -> 0.0), "particle " + i);
        }
        assertEquals(10, budget.liveCount());
        assertFalse(budget.tryAccept(3, () -> 0.0));

        budget.beginTick(101);
        budget.beginTick(102);
        budget.beginTick(103);
        assertEquals(10, budget.liveCount(), "particles expire at creationTick + lifetime + 1");
        budget.beginTick(104);
        assertEquals(0, budget.liveCount());
        assertTrue(budget.tryAccept(3, () -> 0.0));
    }

    @Test
    void enforcesPerTickCap() {
        TrailBudget budget = new TrailBudget(32, 1000, 3);
        budget.beginTick(1);
        assertTrue(budget.tryAccept(5, () -> 0.0));
        assertTrue(budget.tryAccept(5, () -> 0.0));
        assertTrue(budget.tryAccept(5, () -> 0.0));
        assertFalse(budget.tryAccept(5, () -> 0.0));
        assertEquals(3, budget.sentThisTick());

        budget.beginTick(2);
        assertEquals(0, budget.sentThisTick());
        assertTrue(budget.tryAccept(5, () -> 0.0));
    }

    @Test
    void throttlesOnlyInTheLastTenPercentOfTheBudget() {
        TrailBudget budget = new TrailBudget(256, 100, 1000);
        budget.beginTick(1);
        for (int i = 0; i < 95; i++) {
            assertTrue(budget.tryAccept(200, () -> 0.0));
        }
        assertFalse(budget.tryAccept(200, () -> 0.7), "5 remaining of a 10-particle soft band means p=0.5");
        assertTrue(budget.tryAccept(200, () -> 0.4), "roll below 0.5 must pass");
        assertEquals(96, budget.liveCount());
    }

    @Test
    void doesNotConsumeRollWhenTheBudgetHasHeadroom() {
        AtomicInteger draws = new AtomicInteger();
        TrailBudget budget = new TrailBudget(256, 100, 1000);
        budget.beginTick(1);
        for (int i = 0; i < 91; i++) {
            assertTrue(budget.tryAccept(200, () -> {
                draws.incrementAndGet();
                return 0.0;
            }));
        }
        assertEquals(0, draws.get(), "p=1 while at least 10 of 100 remain; no roll is needed");
        assertTrue(budget.tryAccept(200, () -> {
            draws.incrementAndGet();
            return 0.4;
        }));
        assertEquals(1, draws.get());
        assertEquals(92, budget.liveCount());
    }

    @Test
    void clampsHugeLifetimesToTheRingCapacity() {
        TrailBudget budget = new TrailBudget(8, 4, 100);
        budget.beginTick(30);
        assertTrue(budget.tryAccept(1_000_000, () -> 0.0));
        for (long tick = 31; tick <= 36; tick++) {
            budget.beginTick(tick);
        }
        assertEquals(1, budget.liveCount());
        budget.beginTick(37);
        assertEquals(0, budget.liveCount(), "clamped lifetime 6 expires at 30 + 6 + 1");
    }

    @Test
    void clearsEverythingAfterATickJumpLargerThanTheRing() {
        TrailBudget budget = new TrailBudget(8, 4, 100);
        budget.beginTick(2);
        assertTrue(budget.tryAccept(20, () -> 0.0));
        assertEquals(1, budget.liveCount());
        budget.beginTick(100);
        assertEquals(0, budget.liveCount());
        assertTrue(budget.tryAccept(3, () -> 0.0));
    }

    @Test
    void zeroBudgetDisablesTrails() {
        TrailBudget budget = new TrailBudget(16, 0, 100);
        budget.beginTick(1);
        assertFalse(budget.tryAccept(10, () -> 0.0));
        assertEquals(0, budget.liveCount());
    }
}
