package com.holub.life;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;

/** Chooses the rule for one board. Synchronizing from the Rule menu does not trigger another change. */
final class RuleSelector extends JComboBox<String> {
    private static final Rule CONWAY = new ConwayRule();
    private static final Rule HIGH_LIFE = new HighLifeRule();
    private static final String ENTER_CUSTOM = "Enter custom rule...";

    private final Consumer<Rule> changed;
    private final Map<String, Rule> options = new LinkedHashMap<>();
    private Rule selected;
    private BirthSurvivalRule recentCustom;
    private boolean refreshing;

    RuleSelector(Rule initial, Consumer<Rule> changed) {
        this.changed = changed;
        setRule(initial);
        addActionListener(event -> {
            if (refreshing) return;
            Object choice = getSelectedItem();
            if (ENTER_CUSTOM.equals(choice)) {
                enterCustomRule();
            } else if (!label(selected).equals(choice)) {
                Rule rule = options.get(choice);
                if (rule != null) choose(rule);
            }
        });
    }

    Rule selectedRule() {
        return selected;
    }

    void setRule(Rule rule) {
        selected = rule;
        if (rule instanceof BirthSurvivalRule custom) recentCustom = custom;
        refreshOptions();
    }

    void rememberCustom(BirthSurvivalRule rule) {
        recentCustom = rule;
        refreshOptions();
    }

    void enterCustomRule() {
        hidePopup();
        String initial = recentCustom == null ? "" : recentCustom.toString();
        String notation = (String) JOptionPane.showInputDialog(this,
                "Rule in B/S notation (e.g. B36/S23)", "Custom rule",
                JOptionPane.QUESTION_MESSAGE, null, null, initial);
        if (notation == null) {
            refreshOptions();
            return;
        }
        BirthSurvivalRule entered;
        try {
            entered = new BirthSurvivalRule(notation);
        } catch (IllegalArgumentException invalid) {
            JOptionPane.showMessageDialog(this, "Not a valid rule: " + notation + "\nExample: B36/S23",
                    "Custom rule", JOptionPane.ERROR_MESSAGE);
            refreshOptions();
            return;
        }
        choose(entered);
    }

    private void choose(Rule rule) {
        boolean different = !label(rule).equals(label(selected));
        setRule(rule);
        if (different) changed.accept(rule);
    }

    private void refreshOptions() {
        refreshing = true;
        try {
            options.clear();
            options.put(label(CONWAY), CONWAY);
            options.put(label(HIGH_LIFE), HIGH_LIFE);
            // A remembered rule from the other board can coexist with the active custom rule.
            options.put(label(selected), selected);
            if (recentCustom != null) options.put(label(recentCustom), recentCustom);
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>(options.keySet().toArray(String[]::new));
            model.addElement(ENTER_CUSTOM);
            model.setSelectedItem(label(selected));
            setModel(model);
        } finally {
            refreshing = false;
        }
    }

    private static String label(Rule rule) {
        if (rule instanceof ConwayRule) return "Conway  " + rule;
        if (rule instanceof HighLifeRule) return "HighLife  " + rule;
        return "Custom  " + rule;
    }
}
