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
