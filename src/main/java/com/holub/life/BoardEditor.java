package com.holub.life;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Set;

/** Edits a board at cell coordinates. The caller serializes edits with clock ticks. */
final class BoardEditor {
    private final Cell board;

    BoardEditor(Cell board) {
        this.board = board;
    }

    boolean apply(CellStroke stroke) {
        LiveCellCollector before = new LiveCellCollector();
        board.transfer(before, new Point(), Cell.STORE);
        Set<Point> path = stroke.cells();
        int width = board.widthInCells();
        Rectangle grid = new Rectangle(0, 0, width, width);
        boolean changed = false;
        for (Point cell : path) {
            if (!stroke.isDrag() || !before.isAlive(cell)) {
                board.userClicked(cell, grid);
                changed = true;
            }
        }
        return changed;
    }
}
