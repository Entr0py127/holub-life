package com.holub.life;

import java.awt.Point;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/** 한 번 누르고 떼는 동안 지나간 격자 칸. 좌표는 픽셀이 아니라 판 안의 칸 번호다. */
final class CellStroke {
    private final Set<Point> touched = new HashSet<>();
    private Point last;

    CellStroke(Point start) {
        last = new Point(start);
        touched.add(last);
    }

    void extendTo(Point cell) {
        int dx = cell.x - last.x;
        int dy = cell.y - last.y;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));

        // 긴 축을 한 칸씩 움직여 두 마우스 이벤트 사이에 빠진 칸도 채운다.
        for (int step = 1; step <= steps; step++) {
            int x = last.x + (int) Math.round((double) dx * step / steps);
            int y = last.y + (int) Math.round((double) dy * step / steps);
            touched.add(new Point(x, y));
        }
        last = new Point(cell);
    }

    boolean isDrag() {
        return touched.size() > 1;
    }

    /** 미리보기는 칸마다 복사본을 만들지 않고 좌표값만 읽는다. */
    void forEachCell(BiConsumer<Integer, Integer> visit) {
        for (Point cell : touched) {
            visit.accept(cell.x, cell.y);
        }
    }

    Set<Point> cells() {
        Set<Point> result = new HashSet<>();
        for (Point cell : touched) {
            result.add(new Point(cell));
        }
        return result;
    }
}
