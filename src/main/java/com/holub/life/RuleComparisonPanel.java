package com.holub.life;

import com.holub.ui.Colors;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** The comparison column advances on the main clock and has its own population history. */
final class RuleComparisonPanel extends JPanel {
    private static final Rule HIGH_LIFE = new HighLifeRule();
    private static final String HIGH_LIFE_OPTION = "HighLife  " + HIGH_LIFE;
    private static final String ENTER_CUSTOM = "Enter custom rule...";
    private static final Color OUTLINE = new Color(0, 85, 125);
    private static final Color MUTED = new Color(78, 92, 105);

    private final JComboBox<String> rightRule = new JComboBox<>();
    private final JLabel status = new JLabel(" ");
    private final JLabel summary = new JLabel(" ");
    private final BoardView board;
    private final PopulationChart chart;
    private final Consumer<Rule> changed;
    private Rule selectedRule = HIGH_LIFE;
    private BirthSurvivalRule customRule;
    private boolean updatingSelector;

    RuleComparisonPanel(int widthInCells, PopulationHistory history, Consumer<Rule> changed) {
        super(new BorderLayout());
        this.changed = changed;
        getAccessibleContext().setAccessibleName("Comparison");
        rightRule.setName("rightRule");
        rightRule.getAccessibleContext().setAccessibleName("Comparison rule");
        rightRule.setToolTipText("Editing the main board or changing a rule restarts the comparison from the main board");
        updateSelector();
        rightRule.addActionListener(event -> selectRule());

        JLabel heading = new JLabel("Comparison rule");
        heading.setLabelFor(rightRule);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        header.add(heading, BorderLayout.WEST);
        header.add(rightRule, BorderLayout.CENTER);
        header.setPreferredSize(new Dimension(320, Math.max(rightRule.getPreferredSize().height,
                new JButton("Undo edit").getPreferredSize().height) + 8));
        add(header, BorderLayout.NORTH);

        board = new BoardView(widthInCells);
        add(Life.boardSlot(board, widthInCells), BorderLayout.CENTER);

        status.setName("comparisonStatus");
        summary.setName("comparisonDifferences");
        summary.setFont(summary.getFont().deriveFont(16f));
        summary.setToolTipText("Outlines mark cells that differ from the main board");
        JPanel lines = new JPanel(new GridLayout(2, 1));
        lines.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        lines.add(status);
        lines.add(summary);
        chart = new PopulationChart(history);
        chart.getAccessibleContext().setAccessibleName("Comparison population history");
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(lines, BorderLayout.NORTH);
        footer.add(chart, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    PopulationChart populationChart() {
        return chart;
    }

    void rememberCustom(BirthSurvivalRule valid) {
        customRule = valid;
        updateSelector();
    }

    private static String option(Rule rule) {
        return rule == HIGH_LIFE ? HIGH_LIFE_OPTION : "Custom  " + rule;
    }

    private void updateSelector() {
        updatingSelector = true;
        try {
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement(HIGH_LIFE_OPTION);
            // Keep an active comparison rule available if the main board supplies a different custom rule.
            if (selectedRule != HIGH_LIFE) model.addElement(option(selectedRule));
            if (customRule != null && model.getIndexOf(option(customRule)) < 0) model.addElement(option(customRule));
            model.addElement(ENTER_CUSTOM);
            rightRule.setModel(model);
            rightRule.setSelectedItem(option(selectedRule));
        } finally {
            updatingSelector = false;
        }
    }

    private void selectRule() {
        if (updatingSelector) return;
        Object choice = rightRule.getSelectedItem();
        if (option(selectedRule).equals(choice)) return;
        Rule next;
        if (ENTER_CUSTOM.equals(choice)) {
            rightRule.hidePopup();
            BirthSurvivalRule entered = Universe.promptCustomRule(this, customRule == null ? "" : customRule.toString());
            if (entered == null) {
                updateSelector();
                return;
            }
            customRule = entered;
            next = entered;
        } else {
            next = HIGH_LIFE_OPTION.equals(choice) ? HIGH_LIFE : customRule;
        }
        boolean different = !option(next).equals(option(selectedRule));
        selectedRule = next;
        updateSelector();
        if (different) changed.accept(selectedRule);
    }

    void showState(long generation, Generation right, Set<Point> differences) {
        String counts = "Generation " + generation + " | Cells " + right.liveCount() + " | Rule " + selectedRule;
        status.setText(counts);
        String comparison = differenceSummary(differences);
        summary.setText(comparison);
        summary.setForeground(differences.isEmpty() ? MUTED : OUTLINE);
        board.cells = right.liveCells();
        board.differences = differences;
        board.getAccessibleContext().setAccessibleDescription(counts + ". " + comparison);
        board.repaint();
        chart.refresh();
    }

    private static String differenceSummary(Set<Point> differences) {
        if (differences.isEmpty()) return "Boards match";
        if (differences.size() == 1) {
            Point cell = differences.iterator().next();
            return "1 differing cell · Column " + (cell.x + 1) + ", row " + (cell.y + 1);
        }
        return differences.size() + " differing cells";
    }

    static void paintDifferences(Graphics g, Set<Point> changes, int cellPixels) {
        if (changes.isEmpty() || cellPixels < 1) return;
        Graphics2D outlines = (Graphics2D) g.create();
        try {
            outlines.setColor(OUTLINE);
            outlines.setStroke(new BasicStroke(cellPixels >= 6 ? 2f : 1f));
            for (Point p : changes) {
                outlines.drawRect(p.x * cellPixels, p.y * cellPixels, cellPixels - 1, cellPixels - 1);
            }
        } finally {
            outlines.dispose();
        }
    }

    private static final class BoardView extends JPanel {
        private final int widthInCells;
        private Set<Point> cells = Set.of();
        private Set<Point> differences = Set.of();

        BoardView(int widthInCells) {
            this.widthInCells = widthInCells;
            setPreferredSize(new Dimension(widthInCells * 8, widthInCells * 8));
            setMinimumSize(new Dimension(widthInCells, widthInCells));
            getAccessibleContext().setAccessibleName("Comparison board");
            setToolTipText("Read-only comparison. Outlines mark cells that differ from the main board.");
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int cell = Math.min(getWidth(), getHeight()) / widthInCells;
            if (cell < 1) return;
            int side = cell * widthInCells;
            Graphics2D grid = (Graphics2D) g.create();
            try {
                grid.translate((getWidth() - side) / 2, (getHeight() - side) / 2);
                grid.setColor(Colors.LIGHT_YELLOW);
                grid.fillRect(0, 0, side, side);
                for (int i = 0; i < widthInCells; i++) {
                    grid.setColor(i % 8 == 0 ? Colors.LIGHT_ORANGE : Colors.DARK_YELLOW);
                    grid.drawLine(i * cell, 0, i * cell, side - 1);
                    grid.drawLine(0, i * cell, side - 1, i * cell);
                }
                int inset = cell < 4 ? 0 : 1;
                grid.setColor(Color.RED);
                for (Point p : cells) {
                    grid.fillRect(p.x * cell + inset, p.y * cell + inset, cell - inset, cell - inset);
                }
                paintDifferences(grid, differences, cell);
            } finally {
                grid.dispose();
            }
        }
    }
}
