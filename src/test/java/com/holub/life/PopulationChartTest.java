package com.holub.life;

import java.awt.Component;
import java.awt.Container;
import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PopulationChartTest {
    @Test
    void rangeChoiceAppearsOnlyWhenUsefulAndPersistsUntilReset() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PopulationHistory history = new PopulationHistory();
            PopulationChart chart = new PopulationChart(history);
            for (int generation = 1; generation <= 119; generation++) {
                history.record(generation, 3);
            }
            chart.refresh();
            assertNull(visibleButton(chart, "Last 120"));

            history.record(120, 4);
            chart.refresh();
            assertTrue(visibleButton(chart, "All").isSelected());
            visibleButton(chart, "Last 120").doClick(0);
            history.record(120, 7);
            history.record(121, 5);
            chart.refresh();
            assertTrue(visibleButton(chart, "Last 120").isSelected());

            history.reset(14);
            chart.resetView();
            assertNull(visibleButton(chart, "Last 120"));
            for (int generation = 1; generation <= 120; generation++) {
                history.record(generation, 14);
            }
            chart.refresh();
            assertTrue(visibleButton(chart, "All").isSelected());
        });
    }

    @Test
    void bothChartsShareTheVisibleRangeAndHeightAfterAComparisonRestart() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PopulationHistory left = new PopulationHistory();
            left.reset(100);
            for (int generation = 1; generation <= 120; generation++) left.record(generation, 3);
            PopulationHistory right = new PopulationHistory();
            right.reset(120, 9);
            PopulationChart main = new PopulationChart(left);
            PopulationChart comparison = new PopulationChart(right);
            main.shareScaleWith(comparison);

            PopulationChart.Axes all = new PopulationChart.Axes(0, 120, 100);
            assertEquals(all, main.axesFor(left.snapshot(false, 300)));
            assertEquals(all, comparison.axesFor(right.snapshot(false, 300)));
            visibleButton(comparison, "Last 120").doClick(0);
            assertTrue(visibleButton(main, "Last 120").isSelected());
            PopulationChart.Axes recent = new PopulationChart.Axes(1, 120, 9);
            assertEquals(recent, main.axesFor(left.snapshot(true, 300)));
            assertEquals(recent, comparison.axesFor(right.snapshot(true, 300)));
            comparison.refresh();
            assertTrue(visibleButton(comparison, "Last 120").isSelected());
            main.resetView();
            assertTrue(visibleButton(comparison, "All").isSelected());
        });
    }

    @Test
    void closingComparisonRestoresMainScaleAndReopeningUsesItsSelectedRange() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PopulationHistory left = new PopulationHistory();
            for (int generation = 1; generation <= 120; generation++) left.record(generation, 3);
            PopulationHistory right = new PopulationHistory();
            right.reset(120, 90);
            PopulationChart main = new PopulationChart(left);
            PopulationChart comparison = new PopulationChart(right);
            main.shareScaleWith(comparison);
            visibleButton(main, "Last 120").doClick(0);

            main.stopSharingScale();
            comparison.resetView();
            assertNull(visibleButton(comparison, "Last 120"));
            assertTrue(visibleButton(main, "Last 120").isSelected());
            assertEquals(new PopulationChart.Axes(1, 120, 3), main.axesFor(left.snapshot(true, 300)));

            main.shareScaleWith(comparison);
            assertTrue(visibleButton(comparison, "Last 120").isSelected());
            assertEquals(new PopulationChart.Axes(1, 120, 90), main.axesFor(left.snapshot(true, 300)));
        });
    }

    private static AbstractButton visibleButton(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (!child.isVisible()) continue;
            if (child instanceof AbstractButton button && text.equals(button.getText())) return button;
            if (child instanceof Container container) {
                AbstractButton found = visibleButton(container, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
