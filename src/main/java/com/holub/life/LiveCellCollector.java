package com.holub.life;

import java.awt.Point;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * 판에서 살아 있는 칸의 좌표를 모은다. 예측기는 이 좌표를 읽고, 편집 취소는 같은 스냅샷을
 * Cell.LOAD로 복원한다. 파일 직렬화는 원본의 NeighborhoodState가 담당한다.
 */
public class LiveCellCollector implements Cell.Memento {

    private final Set<Point> cells = new HashSet<>();

    /** 모은 좌표들. */
    public Set<Point> cells() {
        return cells;
    }

    @Override
    public void markAsAlive(Point location) {
        cells.add(new Point(location));   // 복사해서 담는다. Neighborhood가 Point 객체 하나를 옮겨 가며 다시 쓰기 때문이다
    }

    @Override
    public boolean isAlive(Point location) {
        return cells.contains(location);
    }

    // 파일 저장·읽기용 메서드. 파일로 저장하는 것은 원본의 NeighborhoodState가 맡는다
    @Override
    public void load(InputStream in) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void flush(OutputStream out) {
        throw new UnsupportedOperationException();
    }
}
