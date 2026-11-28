package com.holub.life;

import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleComparisonPanelTest {
    @Test
    void rememberingMainCustomDoesNotReplaceTheSelectedComparisonRule() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<Rule> changes = new ArrayList<>();
            RuleComparisonPanel panel = new RuleComparisonPanel(5, new PopulationHistory(), changes::add);
            JComboBox<?> selector = (JComboBox<?>) find(panel, "rightRule");
            BirthSurvivalRule first = new BirthSurvivalRule("B0/S");
            BirthSurvivalRule second = new BirthSurvivalRule("B2/S");
            panel.rememberCustom(first);
            assertTrue(selector.getSelectedItem().toString().startsWith("HighLife"));
            assertTrue(changes.isEmpty());
            selector.setSelectedItem("Custom  B0/S");
            panel.rememberCustom(second);
            assertEquals("Custom  B0/S", selector.getSelectedItem());
            assertEquals(List.of(first), changes);
            selector.setSelectedItem("Custom  B2/S");
            assertEquals(List.of(first, second), changes);
        });
    }

    @Test
    void showsTheReportedGenerationPopulationAndOneBasedDifference() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RuleComparisonPanel panel = new RuleComparisonPanel(5, new PopulationHistory(), rule -> {});
            Point changed = new Point(1, 2);
            panel.showState(17, new Generation(Set.of(changed), 5), Set.of(changed));
            JLabel status = (JLabel) find(panel, "comparisonStatus");
            JLabel summary = (JLabel) find(panel, "comparisonDifferences");
            assertEquals("Generation 17 | Cells 1 | Rule B36/S23", status.getText());
            assertEquals("1 differing cell · Column 2, row 3", summary.getText());
            panel.showState(18, new Generation(Set.of(), 5), Set.of());
            assertEquals("Boards match", summary.getText());
            assertTrue(status.getText().startsWith("Generation 18 | Cells 0"));
            assertEquals("Comparison population history", panel.populationChart().getAccessibleContext().getAccessibleName());
        });
    }

    private static Component find(Container parent, String name) {
        ArrayDeque<Component> pending = new ArrayDeque<>();
        pending.add(parent);
        while (!pending.isEmpty()) {
            Component component = pending.removeFirst();
            if (name.equals(component.getName())) return component;
            if (component instanceof Container container) Collections.addAll(pending, container.getComponents());
        }
        return fail("Missing component " + name);
    }
}
