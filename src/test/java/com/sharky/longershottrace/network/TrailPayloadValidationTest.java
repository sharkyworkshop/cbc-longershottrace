package com.sharky.longershottrace.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrailPayloadValidationTest {

    @Test
    void rejectsNonFinitePositionsAndVelocities() {
        assertThrows(IllegalArgumentException.class,
            () -> new TrailPoint(Double.NaN, 0, 0, 0, 0, 0, 100));
        assertThrows(IllegalArgumentException.class,
            () -> new TrailPoint(0, Double.POSITIVE_INFINITY, 0, 0, 0, 0, 100));
        assertThrows(IllegalArgumentException.class,
            () -> new TrailPoint(0, 0, 0, Float.NaN, 0, 0, 100));
        assertThrows(IllegalArgumentException.class,
            () -> new TrailPoint(0, 0, 0, 0, Float.NEGATIVE_INFINITY, 0, 100));
    }

    @Test
    void clampsLifetimeIntoTheSupportedRange() {
        assertEquals(1, new TrailPoint(0, 0, 0, 0, 0, 0, -5).lifetime());
        assertEquals(1, new TrailPoint(0, 0, 0, 0, 0, 0, 0).lifetime());
        assertEquals(TrailPoint.MAX_LIFETIME,
            new TrailPoint(0, 0, 0, 0, 0, 0, Integer.MAX_VALUE).lifetime());
    }

    @Test
    void nonThrowingFactoryDropsInvalidAndOverflowingServerInput() {
        assertNull(TrailPoint.tryCreate(Double.NaN, 0, 0, 0, 0, 0, 100));
        assertNull(TrailPoint.tryCreate(0, 0, 0, Double.MAX_VALUE, 0, 0, 100));
        assertNull(TrailPoint.tryCreate(0, 0, Double.NEGATIVE_INFINITY, 0, 0, 0, 100));
        TrailPoint valid = TrailPoint.tryCreate(1, 2, 3, 0.001, -0.002, 0.003, 0);
        assertNotNull(valid);
        assertEquals(1, valid.lifetime());
        assertEquals(0.001f, valid.vx());
    }

    @Test
    void chunksBatchesAt256PointsAndKeepsEveryPoint() {
        List<TrailPoint> points = new ArrayList<>();
        for (int i = 0; i < 513; i++) {
            points.add(new TrailPoint(i, i + 0.5, -i, 0.001f, 0.002f, -0.003f, 100));
        }
        List<TrailBatchPayload> batches = TrailBatchPayload.chunked(points, 12000);
        assertEquals(3, batches.size());
        assertEquals(256, batches.get(0).points().size());
        assertEquals(256, batches.get(1).points().size());
        assertEquals(1, batches.get(2).points().size());
        assertEquals(12000, batches.get(0).maxLiveTrailParticles());
        assertEquals(points.get(0), batches.get(0).points().get(0));
        assertEquals(points.get(512), batches.get(2).points().get(0));
    }

    @Test
    void chunkedResultAndPayloadAreImmutable() {
        List<TrailPoint> points = new ArrayList<>(List.of(
            new TrailPoint(1, 2, 3, 0, 0, 0, 100)));
        List<TrailBatchPayload> batches = TrailBatchPayload.chunked(points, 12000);
        points.clear();
        assertEquals(1, batches.get(0).points().size());
        assertThrows(UnsupportedOperationException.class,
            () -> batches.get(0).points().add(new TrailPoint(0, 0, 0, 0, 0, 0, 1)));
        assertTrue(TrailBatchPayload.chunked(List.of(), 12000).isEmpty());
        assertThrows(IllegalArgumentException.class,
            () -> new TrailBatchPayload(List.of(), -1));
    }
}
