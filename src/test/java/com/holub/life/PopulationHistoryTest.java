package com.holub.life;

import java.awt.Point;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PopulationHistoryTest {
    @Test
    void editsAndUndoReplaceTheSameGeneration() {
        PopulationHistory history = new PopulationHistory();
        history.record(0, 3);
        history.record(0, 7);
        history.record(0, 3);

        assertEquals(List.of(new PopulationHistory.Sample(0, 3)), history.snapshot(false, 512));
    }

    @Test
    void conwayCornerAdvancesFromThreeCellsToFour() {
        PopulationHistory history = new PopulationHistory();
        Generation corner = new Generation(Set.of(new Point(1, 1), new Point(1, 2), new Point(2, 2)), 4);
        history.reset(corner.liveCount());
        history.record(1, corner.next(new ConwayRule()).liveCount());

        assertEquals(List.of(new PopulationHistory.Sample(0, 3), new PopulationHistory.Sample(1, 4)),
                history.snapshot(false, 512));
    }

    @Test
    void resetStartsANewSeriesForTheLoadedBoard() {
        PopulationHistory history = new PopulationHistory();
        history.record(1, 4);
        history.reset(8);

        assertEquals(List.of(new PopulationHistory.Sample(0, 8)), history.snapshot(false, 512));
    }

    @Test
    void staleGenerationCannotOverwriteANewerPoint() {
        PopulationHistory history = new PopulationHistory();
        history.record(1, 6);
        history.record(0, 2);

        assertEquals(List.of(new PopulationHistory.Sample(0, 0), new PopulationHistory.Sample(1, 6)),
                history.snapshot(false, 512));
    }

    @Test
    void longRunsKeepTheLatestWindowEvenWhenEditingAtCapacity() {
        PopulationHistory history = new PopulationHistory();
        for (int i = 1; i <= PopulationHistory.WINDOW; i++) {
            history.record(i, i);
        }
        history.record(PopulationHistory.WINDOW, 42);
        List<PopulationHistory.Sample> recent = history.snapshot(true, 512);

        assertEquals(PopulationHistory.WINDOW, recent.size());
        assertEquals(new PopulationHistory.Sample(1, 1), recent.get(0));
        assertEquals(new PopulationHistory.Sample(PopulationHistory.WINDOW, 42), recent.get(recent.size() - 1));
    }

    @Test
    void fullHistoryStartsAtZeroWhileRecentEndsAtGeneration1757() {
        PopulationHistory history = new PopulationHistory();
        for (int generation = 1; generation <= 1757; generation++) {
            history.record(generation, generation % 8);
        }
        assertEquals(1758, history.size());
        List<PopulationHistory.Sample> full = history.snapshot(false, 2000);
        assertEquals(1758, full.size());
        for (int i = 0; i < full.size(); i++) {
            assertEquals(new PopulationHistory.Sample(i, i % 8), full.get(i));
        }
        List<PopulationHistory.Sample> recent = history.snapshot(true, 463);
        assertEquals(full.subList(1638, 1758), recent);
    }

    @Test
    void compactViewRetainsBothExtremesInTimeOrderAndUsesEditedValues() {
        PopulationHistory history = new PopulationHistory();
        history.reset(20);
        for (int i = 1; i <= 1757; i++) {
            history.record(i, 20);
            if (i == 84) history.record(i, 4000);
            if (i == 140) history.record(i, 2);
            if (i == 1600) history.record(i, 4096);
        }
        history.record(1757, 34);
        List<PopulationHistory.Sample> compact = history.snapshot(false, 3);
        assertEquals(new PopulationHistory.Sample(0, 20), compact.getFirst());
        assertEquals(new PopulationHistory.Sample(1757, 34), compact.getLast());
        assertTrue(compact.contains(new PopulationHistory.Sample(84, 4000)));
        assertTrue(compact.contains(new PopulationHistory.Sample(140, 2)));
        assertTrue(compact.contains(new PopulationHistory.Sample(1600, 4096)));
        assertTrue(compact.size() <= 2 * 3 + 2);
        for (int i = 1; i < compact.size(); i++) {
            assertTrue(compact.get(i - 1).generation() < compact.get(i).generation());
        }
    }

    @Test
    void editsToTheLatestPointDoNotLeaveAnObsoletePeakAfterAResizeOrReset() {
        PopulationHistory history = new PopulationHistory();
        for (int i = 1; i < 64; i++) history.record(i, 1);
        history.record(63, 4096);
        history.record(63, 2);
        history.record(64, 1);
        for (int width : List.of(1, 5, 512)) {
            List<PopulationHistory.Sample> points = history.snapshot(false, width);
            assertEquals(2, points.stream().mapToInt(PopulationHistory.Sample::population).max().orElseThrow());
        }
        history.reset(10);
        assertEquals(1, history.size());
        assertEquals(List.of(new PopulationHistory.Sample(0, 10)), history.snapshot(false, 1));
        for (int i = 1; i <= 64; i++) history.record(i, 10);
        assertTrue(history.snapshot(false, 1).stream().allMatch(sample -> sample.population() == 10));
    }
}
