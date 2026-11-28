package com.holub.life;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Set;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleComparisonPanelTest {
    @Test
    void activeCustomRuleTakesPrecedenceOverPreviouslySavedRule() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            BirthSurvivalRule active = new BirthSurvivalRule("B0/S");
            RuleComparisonPanel panel = new RuleComparisonPanel(
                    snapshot(active), 2, new BirthSurvivalRule("B1/S"));

            String selected = rightRuleSelector(panel).getSelectedItem().toString();
            assertTrue(selected.startsWith("Custom"));
            assertTrue(selected.contains("B0/S"));
            assertTrue(panel.getAccessibleContext().getAccessibleName().contains("4 differing cells"));
        });
    }

    @Test
    void conwayStartsWithHighLifeAndSwitchingRecomputesTheSameSnapshot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            RuleComparisonPanel panel = new RuleComparisonPanel(
                    snapshot(new ConwayRule()), 2, new BirthSurvivalRule("B0/S"));
            JComboBox<?> selector = rightRuleSelector(panel);
            Object highLife = selector.getSelectedItem();
            assertTrue(highLife.toString().startsWith("HighLife"));
            String initial = panel.getAccessibleContext().getAccessibleName();
            assertTrue(initial.contains("0 differing cells"));

            for (int i = 0; i < selector.getItemCount(); i++) {
                if (selector.getItemAt(i).toString().startsWith("Custom")) {
                    selector.setSelectedIndex(i);
                    break;
                }
            }
            String custom = panel.getAccessibleContext().getAccessibleName();
            assertTrue(custom.contains("Generation 17"));
            assertTrue(custom.contains("4 differing cells"));

            selector.setSelectedItem(highLife);
            assertEquals(initial, panel.getAccessibleContext().getAccessibleName());
        });
    }

    private static PredictionRequest snapshot(Rule rule) {
        return new PredictionRequest(new Generation(Set.of(), 2), rule, 17, 0);
    }

    private static JComboBox<?> rightRuleSelector(Container panel) {
        ArrayDeque<Component> pending = new ArrayDeque<>();
        pending.add(panel);
        while (!pending.isEmpty()) {
            Component component = pending.removeFirst();
            if (component instanceof JComboBox<?> selector && "rightRule".equals(selector.getName())) {
                return selector;
            }
            if (component instanceof Container container) {
                Collections.addAll(pending, container.getComponents());
            }
        }
        return fail("Missing comparison rule selector");
    }
}
