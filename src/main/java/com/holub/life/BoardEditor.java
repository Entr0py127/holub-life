package com.holub.life;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Set;

/** Edits a board at cell coordinates. The caller serializes edits with clock ticks. */
final class BoardEditor {
    private final Cell board;
    private final LastEdit<LiveCellCollector> undo = new LastEdit<>();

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
        if (changed) {
            undo.remember(before);
        }
        return changed;
    }

    boolean undo() {
        LiveCellCollector before = undo.take();
        if (before == null) {
            return false;
        }
        board.transfer(before, new Point(), Cell.LOAD);
        return true;
    }

    boolean canUndo() {
        return undo.available();
    }

    void forgetEdit() {
        undo.clear();
    }
}
