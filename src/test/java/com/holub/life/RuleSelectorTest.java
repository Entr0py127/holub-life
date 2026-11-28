package com.holub.life;

import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleSelectorTest {
    @Test
    void swappingTheTwoPresetsChangesEachBoardOnce() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<Rule> leftChanges = new ArrayList<>();
            List<Rule> rightChanges = new ArrayList<>();
            RuleSelector left = new RuleSelector(new ConwayRule(), leftChanges::add);
            RuleSelector right = new RuleSelector(new HighLifeRule(), rightChanges::add);

            left.setSelectedItem("HighLife  B36/S23");
            assertInstanceOf(HighLifeRule.class, left.selectedRule());
            assertTrue(rightChanges.isEmpty());
            right.setSelectedItem("Conway  B3/S23");
            right.setSelectedItem("Conway  B3/S23");

            assertEquals(1, leftChanges.size());
            assertInstanceOf(HighLifeRule.class, leftChanges.getFirst());
            assertEquals("HighLife  B36/S23", left.getSelectedItem());
            assertEquals(1, rightChanges.size());
            assertInstanceOf(ConwayRule.class, rightChanges.getFirst());
        });
    }

    @Test
    void menuUpdatesAreSilentAndCustomNotationRemainsAvailableBesideThePreset() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<Rule> changes = new ArrayList<>();
            RuleSelector selector = new RuleSelector(new HighLifeRule(), changes::add);
            BirthSurvivalRule custom = new BirthSurvivalRule("B3/S23");

            selector.setRule(custom);
            assertEquals("Custom  B3/S23", selector.getSelectedItem());
            assertInstanceOf(BirthSurvivalRule.class, selector.selectedRule());
            selector.setRule(new ConwayRule());
            assertEquals("Conway  B3/S23", selector.getSelectedItem());
            assertTrue(changes.isEmpty());

            selector.setSelectedItem("Custom  B3/S23");
            selector.rememberCustom(new BirthSurvivalRule("B2/S"));
            assertEquals("Custom  B3/S23", selector.getSelectedItem());
            assertEquals(List.of(custom), changes);
            selector.setSelectedItem("Custom  B2/S");
            assertEquals("B2/S", selector.selectedRule().toString());
            assertEquals(2, changes.size());
        });
    }
}
