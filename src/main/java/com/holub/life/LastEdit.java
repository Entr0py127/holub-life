package com.holub.life;

import java.util.Objects;

/** 직전 편집의 복구용 스냅샷 하나만 보관한다. 판과 함께 같은 잠금 안에서 사용한다. */
final class LastEdit<T> {
    private T snapshot;

    void remember(T previous) {
        snapshot = Objects.requireNonNull(previous);
    }

    boolean available() {
        return snapshot != null;
    }

    /** 스냅샷을 한 번만 돌려준다. 되돌릴 편집이 없으면 null이다. */
    T take() {
        T previous = snapshot;
        clear();
        return previous;
    }

    void clear() {
        snapshot = null;
    }
}
