package com.holub.life;

import java.util.ArrayList;
import java.util.List;

/** Observed live-cell counts since this board's current run began. */
final class PopulationHistory {
    static final int WINDOW = 120;
    private static final int BLOCK_SIZE = 16;

    record Sample(long generation, int population) {}

    private record Extrema(Sample low, Sample high) {
        Extrema merge(Extrema other) {
            return new Extrema(low.population() <= other.low.population() ? low : other.low,
                    high.population() >= other.high.population() ? high : other.high);
        }

        void appendTo(List<Sample> result) {
            if (high.generation() < low.generation()) {
                appendDistinct(result, high);
                appendDistinct(result, low);
            } else {
                appendDistinct(result, low);
                appendDistinct(result, high);
            }
        }
    }

    private final List<Sample> samples = new ArrayList<>();
    // Each level summarizes complete, uneditable blocks of 16, 32, 64, ... samples.
    private final List<List<Extrema>> levels = new ArrayList<>();

    PopulationHistory() {
        reset(0);
    }

    void reset(int population) {
        reset(0, population);
    }

    synchronized void reset(long generation, int population) {
        samples.clear();
        levels.clear();
        samples.add(new Sample(generation, population));
    }

    synchronized void record(long generation, int population) {
        int last = samples.size() - 1;
        long previous = samples.get(last).generation();
        if (generation < previous) return;

        Sample next = new Sample(generation, population);
        if (generation == previous) {
            samples.set(last, next);
            return;
        }

        // Only now is the previous point final, including edits/undo before this tick.
        if (samples.size() % BLOCK_SIZE == 0) {
            addCompletedBlock();
        }
        samples.add(next);
    }

    synchronized int size() {
        return samples.size();
    }

    synchronized List<Sample> snapshot(boolean recent, int pixelWidth) {
        if (recent) {
            int start = Math.max(0, samples.size() - WINDOW);
            return List.copyOf(samples.subList(start, samples.size()));
        }

        int width = Math.max(1, pixelWidth);
        if (samples.size() <= width) return List.copyOf(samples);

        int last = samples.size() - 1;
        int bucketSize = Math.ceilDiv(last, width);
        List<Sample> result = new ArrayList<>();
        result.add(samples.getFirst());
        for (int start = 0; start < last;) {
            int end = start + Math.min(last - start, bucketSize);
            summarize(start, end).appendTo(result);
            start = end;
        }
        appendDistinct(result, samples.get(last));
        return List.copyOf(result);
    }

    private void addCompletedBlock() {
        Extrema block = scan(samples.size() - BLOCK_SIZE, samples.size());
        for (int level = 0; ; level++) {
            if (level == levels.size()) levels.add(new ArrayList<>());
            List<Extrema> blocks = levels.get(level);
            blocks.add(block);
            if (blocks.size() % 2 != 0) return;
            block = blocks.get(blocks.size() - 2).merge(block);
        }
    }

    /** Exact extremes in [start, end), using cached blocks and scanning just their edges. */
    private Extrema summarize(int start, int end) {
        Extrema result = new Extrema(samples.get(start), samples.get(start));
        while (start < end) {
            int length = Integer.highestOneBit(end - start);
            if (start != 0) length = Math.min(length, Integer.lowestOneBit(start));

            Extrema block;
            if (length >= BLOCK_SIZE) {
                int level = Integer.numberOfTrailingZeros(length / BLOCK_SIZE);
                block = levels.get(level).get(start / length);
            } else {
                length = Math.min(end - start, BLOCK_SIZE - start % BLOCK_SIZE);
                block = scan(start, start + length);
            }
            result = result.merge(block);
            start += length;
        }
        return result;
    }

    private Extrema scan(int start, int end) {
        Sample low = samples.get(start);
        Sample high = low;
        for (int i = start + 1; i < end; i++) {
            Sample sample = samples.get(i);
            if (sample.population() < low.population()) low = sample;
            if (sample.population() > high.population()) high = sample;
        }
        return new Extrema(low, high);
    }

    private static void appendDistinct(List<Sample> result, Sample sample) {
        if (sample.generation() != result.getLast().generation()) result.add(sample);
    }
}
