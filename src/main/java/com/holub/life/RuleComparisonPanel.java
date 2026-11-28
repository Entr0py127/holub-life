package com.holub.life;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Compares one frozen generation under Conway and a locally selected rule. */
final class RuleComparisonPanel extends JPanel {
    private static final Color INK = new Color(36, 47, 59);
    private static final Color MUTED = new Color(78, 92, 105);
    private static final Color LIVE = new Color(182, 46, 48);
    private static final Color DIFFERENCE = new Color(0, 94, 128);
    private static final Color GRID = new Color(232, 231, 219);
    private static final Color BLOCK_GRID = new Color(198, 202, 192);
    private static final Color DEAD = new Color(255, 254, 245);

    private static final Rule HIGH_LIFE = new HighLifeRule();
    private static final String HIGH_LIFE_OPTION = "HighLife  " + HIGH_LIFE;
    private static final String ENTER_CUSTOM = "Enter custom rule...";

    private final PredictionRequest snapshot;
    private final JComboBox<String> rightRule = new JComboBox<>();
    private BirthSurvivalRule customRule;
    private Rule selectedRule;
    private boolean updatingSelector;

    private final JLabel title;
    private final JLabel summary = label("", 13f, Font.PLAIN, MUTED);
    private final JLabel legend = label("", 12f, Font.PLAIN, MUTED);
    private final JLabel conwayCount = label("", 12f, Font.PLAIN, MUTED);
    private final JLabel rightCount = label("", 12f, Font.PLAIN, MUTED);
    private final BoardView conwayBoard;
    private final BoardView rightBoard;

    RuleComparisonPanel(PredictionRequest snapshot, int widthInCells, BirthSurvivalRule savedCustom) {
        super(new BorderLayout(0, 12));
        this.snapshot = snapshot;
        customRule = savedCustom;
        selectedRule = HIGH_LIFE;
        if (snapshot.rule() instanceof BirthSurvivalRule) {
            customRule = (BirthSurvivalRule) snapshot.rule();
            selectedRule = customRule;
        }
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setPreferredSize(new Dimension(852, 528));

        long generation = snapshot.generation();
        title = label("Generation " + generation + " → " + (generation + 1), 19f, Font.BOLD, INK);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(3));
        header.add(summary);
        add(header, BorderLayout.NORTH);

        rightRule.setName("rightRule");
        rightRule.getAccessibleContext().setAccessibleName("Comparison rule");
        rightRule.getAccessibleContext().setAccessibleDescription("Select the rule for the right board.");
        rightRule.setFont(rightRule.getFont().deriveFont(Font.BOLD, 14f));
        updateSelector();
        rightRule.addActionListener(event -> selectRule());

        JPanel headings = pairedRow();
        headings.add(label("Conway  B3/S23", 14f, Font.BOLD, INK));
        headings.add(rightRule);
        JPanel counts = pairedRow();
        counts.add(conwayCount);
        counts.add(rightCount);
        JPanel boardHeader = new JPanel(new BorderLayout(0, 3));
        boardHeader.setOpaque(false);
        boardHeader.add(headings, BorderLayout.NORTH);
        boardHeader.add(counts, BorderLayout.SOUTH);

        conwayBoard = new BoardView(widthInCells);
        rightBoard = new BoardView(widthInCells);
        JPanel boards = pairedRow();
        boards.add(conwayBoard);
        boards.add(rightBoard);
        JPanel content = new JPanel(new BorderLayout(0, 5));
        content.setOpaque(false);
        content.add(boardHeader, BorderLayout.NORTH);
        content.add(boards, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        add(legend, BorderLayout.SOUTH);
        refreshBoards();
    }

    private static JPanel pairedRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        return row;
    }

    private void updateSelector() {
        updatingSelector = true;
        try {
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement(HIGH_LIFE_OPTION);
            if (customRule != null) {
                model.addElement("Custom  " + customRule);
            }
            model.addElement(ENTER_CUSTOM);
            rightRule.setModel(model);
            rightRule.setSelectedIndex(selectedRule == HIGH_LIFE ? 0 : 1);
        } finally {
            updatingSelector = false;
        }
    }

    private void selectRule() {
        if (updatingSelector) return;
        if (ENTER_CUSTOM.equals(rightRule.getSelectedItem())) {
            rightRule.hidePopup();
            BirthSurvivalRule entered = Universe.promptCustomRule(this, customRule == null ? "" : customRule.toString());
            if (entered != null) {
                customRule = entered;
                selectedRule = entered;
            }
            updateSelector();
            if (entered == null) return;
        } else {
            selectedRule = rightRule.getSelectedIndex() == 0 ? HIGH_LIFE : customRule;
        }
        refreshBoards();
    }

    private void refreshBoards() {
        RuleComparison result = new RuleComparison(snapshot.start(), snapshot.generation(), selectedRule);
        Set<Point> differences = result.differences();
        String description = differenceSummary(differences);
        summary.setText(description);
        summary.setForeground(differences.isEmpty() ? MUTED : DIFFERENCE);
        String name = selectedRule == HIGH_LIFE ? "HighLife" : "Custom";
        rightRule.setToolTipText(name + "  " + selectedRule);
        conwayBoard.showOutcome("Conway", result.conway(), differences, conwayCount);
        rightBoard.showOutcome(name, result.right(), differences, rightCount);
        if (differences.size() == 1) {
            Point cell = differences.iterator().next();
            boolean aliveInConway = conwayBoard.cells.contains(cell);
            legend.setText(aliveInConway ? "Outlined cell: alive in Conway, dead in " + name + "."
                                         : "Outlined cell: dead in Conway, alive in " + name + ".");
        } else {
            legend.setText("Outlines mark different results on both boards.");
        }
        legend.setVisible(!differences.isEmpty());
        getAccessibleContext().setAccessibleName(title.getText() + ". Conway compared with "
                + name + " " + selectedRule + ". " + description);
    }

    private static String differenceSummary(Set<Point> differences) {
        if (differences.isEmpty()) return "Same next generation · 0 differing cells";
        if (differences.size() == 1) {
            Point p = differences.iterator().next();
            return "1 differing cell · Column " + (p.x + 1) + ", row " + (p.y + 1) + " (1-based)";
        }
        return differences.size() + " differing cells";
    }

    private static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, size));
        label.setForeground(color);
        return label;
    }

    private static final class BoardView extends JPanel {
        private Set<Point> cells;
        private Set<Point> differences;
        private final int widthInCells;

        BoardView(int widthInCells) {
            this.widthInCells = widthInCells;
            setOpaque(false);
        }

        void showOutcome(String rule, Generation outcome, Set<Point> differences, JLabel countLabel) {
            cells = outcome.liveCells();
            this.differences = differences;
            int count = outcome.liveCount();
            String population = count + (count == 1 ? " live cell" : " live cells");
            countLabel.setText(population);
            getAccessibleContext().setAccessibleName(rule + " board");
            getAccessibleContext().setAccessibleDescription(population + ". " + differenceSummary(differences));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int side = Math.min(getWidth(), getHeight()) - 2;
            if (side <= 0 || widthInCells <= 0) return;

            Graphics2D board = (Graphics2D) g.create();
            try {
                board.translate((getWidth() - side) / 2, (getHeight() - side) / 2);
                board.setColor(DEAD);
                board.fillRect(0, 0, side, side);
                for (int i = 0; i <= widthInCells; i++) {
                    boolean blockEdge = i % 8 == 0 || i == widthInCells;
                    if (!blockEdge && side < widthInCells * 4) continue;
                    board.setColor(blockEdge ? BLOCK_GRID : GRID);
                    int offset = i * side / widthInCells;
                    board.drawLine(offset, 0, offset, side);
                    board.drawLine(0, offset, side, offset);
                }

                if (differences.size() == 1) {
                    Point p = differences.iterator().next();
                    int centerX = p.x * side / widthInCells + side / widthInCells / 2;
                    int centerY = p.y * side / widthInCells + side / widthInCells / 2;
                    Graphics2D guides = (Graphics2D) board.create();
                    guides.setColor(new Color(118, 157, 171));
                    guides.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                            10f, new float[]{2f, 4f}, 0));
                    guides.drawLine(0, centerY, centerX, centerY);
                    guides.drawLine(centerX, 0, centerX, centerY);
                    guides.dispose();
                }
                board.setColor(LIVE);
                for (Point p : cells) {
                    int x = p.x * side / widthInCells;
                    int y = p.y * side / widthInCells;
                    int w = (p.x + 1) * side / widthInCells - x;
                    int h = (p.y + 1) * side / widthInCells - y;
                    int inset = Math.min(w, h) >= 4 ? 1 : 0;
                    board.fillRect(x + inset, y + inset, Math.max(1, w - inset), Math.max(1, h - inset));
                }
                board.setColor(DIFFERENCE);
                board.setStroke(new BasicStroke(side >= widthInCells * 6 ? 2f : 1f));
                for (Point p : differences) {
                    int x = p.x * side / widthInCells;
                    int y = p.y * side / widthInCells;
                    int w = (p.x + 1) * side / widthInCells - x;
                    int h = (p.y + 1) * side / widthInCells - y;
                    board.drawRect(x, y, Math.max(1, w - 1), Math.max(1, h - 1));
                }
            } finally {
                board.dispose();
            }
        }
    }
}
