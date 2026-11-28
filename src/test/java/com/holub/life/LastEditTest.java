package com.holub.life;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LastEditTest {
    @Test
    void 마지막_편집_직전_스냅샷만_한_번_복원한다() {
        LastEdit<String> history = new LastEdit<>();
        assertFalse(history.available());
        history.remember("before first edit");
        history.remember("before second edit");
        assertTrue(history.available());
        assertEquals("before second edit", history.take());
        assertFalse(history.available());
        assertNull(history.take());
    }

    @Test
    void 세대가_바뀌어_기록을_비우면_이전_편집은_복원되지_않는다() {
        LastEdit<String> history = new LastEdit<>();
        history.remember("generation zero");
        history.clear();
        assertFalse(history.available());
        assertNull(history.take());
    }

    @Test
    void 판의_메멘토를_복원하면_겹친_기존_세포만_남는다() {
        Cell board = new Neighborhood(4, new Resident());
        Point origin = new Point(0, 0);
        Rectangle surface = new Rectangle(0, 0, 4, 4);
        board.userClicked(new Point(1, 0), surface);

        LastEdit<Storable> history = new LastEdit<>();
        history.remember(board.createMemento());
        board.userClicked(new Point(0, 0), surface);
        board.userClicked(new Point(2, 0), surface);
        board.transfer(history.take(), origin, Cell.LOAD);

        LiveCellCollector restored = new LiveCellCollector();
        board.transfer(restored, origin, Cell.STORE);
        assertEquals(Set.of(new Point(1, 0)), restored.cells());
    }
}
