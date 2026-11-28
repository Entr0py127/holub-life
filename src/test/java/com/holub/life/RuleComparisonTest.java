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
        RuleComparison comparison = new RuleComparison(source, 39, new HighLifeRule());

        Point center = new Point(2, 2);
        assertFalse(comparison.conway().liveCells().contains(center));
        assertTrue(comparison.right().liveCells().contains(center));
        assertEquals(Set.of(center), comparison.differences());
        assertEquals(TWO_ROWS, source.liveCells());
        assertEquals(39, comparison.sourceGeneration());
    }

    @Test
    void blinkerAdvancesExactlyOnceUnderBothRules() {
        Generation horizontal = new Generation(Set.of(
                new Point(1, 2), new Point(2, 2), new Point(3, 2)), 5);
        Set<Point> vertical = Set.of(new Point(2, 1), new Point(2, 2), new Point(2, 3));

        RuleComparison comparison = new RuleComparison(horizontal, 0, new HighLifeRule());
        assertEquals(vertical, comparison.conway().liveCells());
        assertEquals(vertical, comparison.right().liveCells());
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void emptyBoardHasTwoEmptyResults() {
        RuleComparison comparison = new RuleComparison(new Generation(Set.of(), 64), 1757, new HighLifeRule());
        assertTrue(comparison.conway().isEmpty());
        assertTrue(comparison.right().isEmpty());
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void edgesDoNotWrapIntoHighLifeBirths() {
        Set<Point> start = Set.of(new Point(3, 0), new Point(0, 0), new Point(1, 0),
                new Point(3, 2), new Point(0, 2), new Point(1, 2));
        RuleComparison comparison = new RuleComparison(new Generation(start, 4), 0, new HighLifeRule());
        // 서쪽 벽 너머의 x=3까지 세면 (0,1)의 이웃이 넷이 아니라 여섯이 된다.
        assertFalse(comparison.right().liveCells().contains(new Point(0, 1)));
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void changingReturnedCoordinatesCannotChangeTheComparison() {
        RuleComparison comparison = new RuleComparison(new Generation(TWO_ROWS, 5), 7, new HighLifeRule());
        comparison.differences().iterator().next().translate(1, 1);
        comparison.right().liveCells().clear();
        assertEquals(Set.of(new Point(2, 2)), comparison.differences());
        assertTrue(comparison.right().liveCells().contains(new Point(2, 2)));
    }

    @Test
    void switchingRightRuleOnOneSnapshotKeepsConwayAndGenerationFixed() {
        Generation source = new Generation(TWO_ROWS, 5);
        RuleComparison highLife = new RuleComparison(source, 39, new HighLifeRule());
        RuleComparison custom = new RuleComparison(source, 39, new BirthSurvivalRule("B3/S23"));

        assertEquals(highLife.conway(), custom.conway());
        assertEquals(custom.conway(), custom.right());
        assertTrue(custom.differences().isEmpty());
        assertEquals(Set.of(new Point(2, 2)), highLife.differences());
        assertEquals(highLife.sourceGeneration(), custom.sourceGeneration());
        assertEquals(TWO_ROWS, source.liveCells());
    }

    @Test
    void customRuleCanLeaveCellsAliveOnlyInConway() {
        Set<Point> block = Set.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1));
        RuleComparison result = new RuleComparison(new Generation(block, 2), 0, new BirthSurvivalRule("B/S"));

        assertEquals(block, result.conway().liveCells());
        assertTrue(result.right().isEmpty());
        assertEquals(block, result.differences());
    }

    @Test
    void customBirthAtZeroCanFillAnEmptyBoard() {
        RuleComparison result = new RuleComparison(new Generation(Set.of(), 2), 1, new BirthSurvivalRule("B0/S"));
        Set<Point> all = Set.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1));

        assertTrue(result.conway().isEmpty());
        assertEquals(all, result.right().liveCells());
        assertEquals(all, result.differences());
    }
}
