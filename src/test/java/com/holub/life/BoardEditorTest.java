package com.holub.life;

import java.awt.Point;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 실제와 동일한 중첩 Neighborhood에 셀 좌표로 편집을 적용한다. */
class BoardEditorTest {
    private final Cell board = new Neighborhood(8, new Neighborhood(8, new Resident()));
    private final BoardEditor editor = new BoardEditor(board);

    @Test
    void 한_칸_클릭은_기존처럼_켜고_끄며_꺼진_칸도_복원한다() {
        Point corner = new Point(63, 63);
        assertFalse(editor.canUndo());
        assertTrue(editor.apply(new CellStroke(corner)));
        assertEquals(Set.of(corner), liveCells());
        assertTrue(editor.apply(new CellStroke(corner)));
        assertTrue(liveCells().isEmpty());
        assertTrue(editor.undo());
        assertEquals(Set.of(corner), liveCells());
        assertFalse(editor.undo());
    }

    @Test
    void 구역을_넘는_드래그는_이미_살아있는_칸을_보존하고_한번에_되돌린다() {
        Point middle = new Point(8, 12);
        Point elsewhere = new Point(2, 2);
        editor.apply(new CellStroke(middle));
        editor.apply(new CellStroke(elsewhere));

        CellStroke stroke = new CellStroke(new Point(7, 12));
        stroke.extendTo(new Point(9, 12));
        stroke.extendTo(new Point(7, 12));
        assertTrue(editor.apply(stroke));
        assertEquals(Set.of(elsewhere, new Point(7, 12), middle, new Point(9, 12)), liveCells());

        assertTrue(editor.canUndo());
        assertTrue(editor.undo());
        assertEquals(Set.of(elsewhere, middle), liveCells());
        assertFalse(editor.canUndo());
        assertFalse(editor.undo());
    }

    @Test
    void 살아_있는_선에_다시_그리면_직전_편집을_여전히_취소할_수_있다() {
        CellStroke line = new CellStroke(new Point(20, 20));
        line.extendTo(new Point(23, 20));
        assertTrue(editor.apply(line));
        assertFalse(editor.apply(line));
        assertTrue(editor.undo());
        assertTrue(liveCells().isEmpty());
    }

    @Test
    void 드래그로_놓은_세_칸_L은_다음_세대에_네_칸_블록이_된다() {
        CellStroke corner = new CellStroke(new Point(7, 7));
        corner.extendTo(new Point(7, 8));
        corner.extendTo(new Point(8, 8));
        assertTrue(editor.apply(corner));
        assertEquals(Set.of(new Point(7, 7), new Point(7, 8), new Point(8, 8)), liveCells());

        board.figureNextState(Cell.DUMMY, Cell.DUMMY, Cell.DUMMY, Cell.DUMMY,
                Cell.DUMMY, Cell.DUMMY, Cell.DUMMY, Cell.DUMMY);
        board.transition();
        editor.forgetEdit();
        assertEquals(Set.of(new Point(7, 7), new Point(7, 8), new Point(8, 8), new Point(8, 7)), liveCells());
        assertFalse(editor.canUndo());
        assertFalse(editor.undo());
    }

    private Set<Point> liveCells() {
        LiveCellCollector collector = new LiveCellCollector();
        board.transfer(collector, new Point(), Cell.STORE);
        return collector.cells();
    }
}
