package com.holub.life;

import java.awt.Point;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CellStrokeTest {
    @Test
    void 같은_칸을_누르고_떼면_클릭이다() {
        CellStroke stroke = new CellStroke(new Point(3, 4));
        stroke.extendTo(new Point(3, 4));
        assertFalse(stroke.isDrag());
        assertEquals(Set.of(new Point(3, 4)), stroke.cells());
    }

    @Test
    void 빠른_가로_세로_드래그도_모든_칸을_잇는다() {
        CellStroke stroke = new CellStroke(new Point(4, 0));
        stroke.extendTo(new Point(1, 0));
        stroke.extendTo(new Point(1, 2));
        assertTrue(stroke.isDrag());
        assertEquals(Set.of(new Point(4, 0), new Point(3, 0), new Point(2, 0),
                new Point(1, 0), new Point(1, 1), new Point(1, 2)), stroke.cells());
    }

    @Test
    void 대각선을_그린_뒤_되짚어도_같은_칸이_남는다() {
        CellStroke stroke = new CellStroke(new Point(0, 0));
        stroke.extendTo(new Point(4, 2));
        Set<Point> expected = Set.of(new Point(0, 0), new Point(1, 1), new Point(2, 1),
                new Point(3, 2), new Point(4, 2));
        assertEquals(expected, stroke.cells());
        stroke.extendTo(new Point(0, 0));
        assertTrue(stroke.isDrag());
        assertEquals(expected, stroke.cells());
    }

    @Test
    void 호출자가_좌표를_바꿔도_입력된_경로는_보존된다() {
        Point start = new Point(0, 0);
        CellStroke stroke = new CellStroke(start);
        start.move(1, 1);
        stroke.cells().iterator().next().move(2, 2);
        assertEquals(Set.of(new Point(0, 0)), stroke.cells());
    }
}
