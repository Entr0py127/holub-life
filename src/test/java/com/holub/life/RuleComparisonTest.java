package com.holub.life;

import java.awt.Point;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleComparisonTest {
    private static final Set<Point> TWO_ROWS = Set.of(
            new Point(1, 1), new Point(2, 1), new Point(3, 1),
            new Point(1, 3), new Point(2, 3), new Point(3, 3));

    @Test
    void eachBoardFollowsItsOwnRuleOnEveryTick() {
        Generation source = new Generation(TWO_ROWS, 5);
        RuleComparison comparison = new RuleComparison(source, 39, new HighLifeRule());
        assertEquals(source, comparison.right());
        assertTrue(comparison.differences().isEmpty());

        Generation main = source.next(new ConwayRule());
        comparison.advance(main, 40);
        Point center = new Point(2, 2);
        assertFalse(main.liveCells().contains(center));
        assertTrue(comparison.right().liveCells().contains(center));
        assertEquals(Set.of(center), comparison.differences());

        main = main.next(new ConwayRule());
        comparison.advance(main, 41);
        assertTrue(main.isEmpty());
        assertEquals(9, comparison.right().liveCount());
        assertEquals(comparison.right().liveCells(), comparison.differences());
        assertEquals(List.of(new PopulationHistory.Sample(39, 6),
                new PopulationHistory.Sample(40, 5), new PopulationHistory.Sample(41, 9)),
                comparison.history().snapshot(false, 100));
        assertEquals(TWO_ROWS, source.liveCells());
        assertEquals(41, comparison.generation());
    }

    @Test
    void blinkerAdvancesExactlyOnceUnderBothRules() {
        Generation horizontal = new Generation(Set.of(
                new Point(1, 2), new Point(2, 2), new Point(3, 2)), 5);
        Set<Point> vertical = Set.of(new Point(2, 1), new Point(2, 2), new Point(2, 3));

        RuleComparison comparison = new RuleComparison(horizontal, 0, new HighLifeRule());
        comparison.advance(horizontal.next(new ConwayRule()), 1);
        assertEquals(vertical, comparison.right().liveCells());
        assertTrue(comparison.differences().isEmpty());
        assertFalse(comparison.settled());
    }

    @Test
    void emptyBoardHasTwoEmptyResults() {
        Generation empty = new Generation(Set.of(), 64);
        RuleComparison comparison = new RuleComparison(empty, 1757, new HighLifeRule());
        assertFalse(comparison.settled());
        comparison.advance(empty, 1758);
        assertTrue(comparison.right().isEmpty());
        assertTrue(comparison.differences().isEmpty());
        assertTrue(comparison.settled());
        comparison.advance(empty, 1759);
        assertEquals(new PopulationHistory.Sample(1759, 0), comparison.history().snapshot(false, 100).getLast());
    }

    @Test
    void edgesDoNotWrapIntoHighLifeBirths() {
        Set<Point> start = Set.of(new Point(3, 0), new Point(0, 0), new Point(1, 0),
                new Point(3, 2), new Point(0, 2), new Point(1, 2));
        Generation source = new Generation(start, 4);
        RuleComparison comparison = new RuleComparison(source, 0, new HighLifeRule());
        comparison.advance(source.next(new ConwayRule()), 1);
        // 서쪽 벽 너머의 x=3까지 세면 (0,1)의 이웃이 넷이 아니라 여섯이 된다.
        assertFalse(comparison.right().liveCells().contains(new Point(0, 1)));
        assertTrue(comparison.differences().isEmpty());
    }

    @Test
    void changingReturnedCoordinatesCannotChangeTheComparison() {
        Generation source = new Generation(TWO_ROWS, 5);
        RuleComparison comparison = new RuleComparison(source, 7, new HighLifeRule());
        comparison.advance(source.next(new ConwayRule()), 8);
        comparison.differences().iterator().next().translate(1, 1);
        comparison.right().liveCells().clear();
        assertEquals(Set.of(new Point(2, 2)), comparison.differences());
        assertTrue(comparison.right().liveCells().contains(new Point(2, 2)));
    }

    @Test
    void restartTakesTheCurrentMainBoardAndBeginsNewHistoryAtThatGeneration() {
        Generation source = new Generation(TWO_ROWS, 5);
        RuleComparison comparison = new RuleComparison(source, 39, new HighLifeRule());
        PopulationHistory observed = comparison.history();
        Generation main = source.next(new ConwayRule());
        comparison.advance(main, 40);
        BirthSurvivalRule custom = new BirthSurvivalRule("B/S");
        comparison.restart(main, 40, custom);
        assertSame(observed, comparison.history());
        assertSame(custom, comparison.rule());
        assertEquals(main, comparison.right());
        assertEquals(40, comparison.generation());
        assertFalse(comparison.settled());
        assertTrue(comparison.differences().isEmpty());
        assertEquals(List.of(new PopulationHistory.Sample(40, 4)), observed.snapshot(false, 100));
        comparison.advance(main.next(new ConwayRule()), 41);
        assertTrue(comparison.right().isEmpty());
    }

    @Test
    void customRuleCanLeaveCellsAliveOnlyInConway() {
        Set<Point> block = Set.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1));
        Generation main = new Generation(block, 2);
        RuleComparison result = new RuleComparison(main, 0, new BirthSurvivalRule("B/S"));
        result.advance(main.next(new ConwayRule()), 1);

        assertTrue(result.right().isEmpty());
        assertEquals(block, result.differences());
    }

    @Test
    void customBirthAtZeroCanFillAnEmptyBoard() {
        Generation empty = new Generation(Set.of(), 2);
        RuleComparison result = new RuleComparison(empty, 1, new BirthSurvivalRule("B0/S"));
        Set<Point> all = Set.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1));

        result.advance(empty, 2);
        assertEquals(all, result.right().liveCells());
        assertEquals(all, result.differences());
        assertFalse(result.settled());
        result.advance(empty, 3);
        assertTrue(result.right().isEmpty());
        assertFalse(result.settled());
    }
}
