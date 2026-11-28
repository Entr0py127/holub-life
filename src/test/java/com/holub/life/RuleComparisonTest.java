package com.holub.life;

import java.awt.Point;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleComparisonTest {
    private static final Set<Point> TWO_ROWS = Set.of(
            new Point(1, 1), new Point(2, 1), new Point(3, 1),
            new Point(1, 3), new Point(2, 3), new Point(3, 3));

    @Test
    void sixNeighborsChangeOnlyTheCenterAndLeaveSourceUntouched() {
        Generation source = new Generation(TWO_ROWS, 5);
        RuleComparison comparison = new RuleComparison(source, 39);

        Point center = new Point(2, 2);
        assertFalse(comparison.conway().liveCells().contains(center));
        assertTrue(comparison.highLife().liveCells().contains(center));
        assertEquals(Set.of(center), comparison.differences());
        assertEquals(TWO_ROWS, source.liveCells());
        assertEquals(39, comparison.sourceGeneration());
    }

    @Test
    void blinkerAdvancesExactlyOnceUnderBothRules() {
        Generation horizontal = new Generation(Set.of(
                new Point(1, 2), new Point(2, 2), new Point(3, 2)), 5);
        Set<Point> vertical = Set.of(new Point(2, 1), new Point(2, 2), new Point(2, 3));

        RuleComparison comparison = new RuleComparison(horizontal, 0);
        assertEquals(vertical, comparison.conway().liveCells());
        assertEquals(vertical, comparison.highLife().liveCells());
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void emptyBoardHasTwoEmptyResults() {
        RuleComparison comparison = new RuleComparison(new Generation(Set.of(), 64), 1757);
        assertTrue(comparison.conway().isEmpty());
        assertTrue(comparison.highLife().isEmpty());
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void edgesDoNotWrapIntoHighLifeBirths() {
        Set<Point> start = Set.of(new Point(3, 0), new Point(0, 0), new Point(1, 0),
                new Point(3, 2), new Point(0, 2), new Point(1, 2));
        RuleComparison comparison = new RuleComparison(new Generation(start, 4), 0);
        // 서쪽 벽 너머의 x=3까지 세면 (0,1)의 이웃이 넷이 아니라 여섯이 된다.
        assertFalse(comparison.highLife().liveCells().contains(new Point(0, 1)));
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void changingReturnedCoordinatesCannotChangeTheComparison() {
        RuleComparison comparison = new RuleComparison(new Generation(TWO_ROWS, 5), 7);
        comparison.differences().iterator().next().translate(1, 1);
        comparison.highLife().liveCells().clear();
        assertEquals(Set.of(new Point(2, 2)), comparison.differences());
        assertTrue(comparison.highLife().liveCells().contains(new Point(2, 2)));
    }
}
