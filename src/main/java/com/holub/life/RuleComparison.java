package com.holub.life;

import java.awt.Point;
import java.util.Set;

/** 한 시점의 판에서 두 규칙을 한 세대씩 적용한 결과. */
final class RuleComparison {
    private final long sourceGeneration;
    private final Generation conway;
    private final Generation right;

    RuleComparison(Generation source, long sourceGeneration, Rule rightRule) {
        this.sourceGeneration = sourceGeneration;
        conway = source.next(new ConwayRule());
        right = source.next(rightRule);
    }

    long sourceGeneration() {
        return sourceGeneration;
    }

    Generation conway() {
        return conway;
    }

    Generation right() {
        return right;
    }

    /** 한쪽만 살아 있는 좌표. liveCells()는 좌표까지 복사하므로 결과를 편집해도 스냅샷은 유지된다. */
    Set<Point> differences() {
        Set<Point> cells = conway.liveCells();
        for (Point cell : right.liveCells()) {
            if (!cells.add(cell)) {
                cells.remove(cell);
            }
        }
        return cells;
    }
}
