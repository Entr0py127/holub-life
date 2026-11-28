package com.holub.life;

import java.awt.Point;
import java.util.Set;

/** The right board shares the main clock and starting position, then follows its own rule. */
final class RuleComparison {
    private final PopulationHistory history = new PopulationHistory();
    private Generation main;
    private Generation right;
    private long generation;
    private Rule rule;
    private boolean settled;

    RuleComparison(Generation source, long generation, Rule rule) {
        restart(source, generation, rule);
    }

    void restart(Generation source, long generation, Rule rule) {
        this.generation = generation;
        this.rule = rule;
        main = source;
        right = source;
        settled = false;
        history.reset(generation, right.liveCount());
    }

    /** Called once per tick with the main board after that same tick. */
    void advance(Generation mainNow, long generation) {
        if (generation != this.generation + 1) {
            throw new IllegalArgumentException("Comparison must advance one generation at a time");
        }
        if (!settled) {
            Generation next = right.next(rule);
            settled = next.equals(right);
            right = next;
        }
        this.generation = generation;
        main = mainNow;
        history.record(generation, right.liveCount());
    }

    long generation() {
        return generation;
    }

    Rule rule() {
        return rule;
    }

    boolean settled() {
        return settled;
    }

    PopulationHistory history() {
        return history;
    }

    Generation right() {
        return right;
    }

    /** 한쪽만 살아 있는 좌표. liveCells()는 좌표까지 복사하므로 결과를 편집해도 스냅샷은 유지된다. */
    Set<Point> differences() {
        Set<Point> cells = main.liveCells();
        for (Point cell : right.liveCells()) {
            if (!cells.add(cell)) {
                cells.remove(cell);
            }
        }
        return cells;
    }
}
