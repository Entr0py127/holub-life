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
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A read-only view of the two outcomes of the same tick. */
final class RuleComparisonPanel extends JPanel {
    private static final Color INK = new Color(36, 47, 59);
    private static final Color MUTED = new Color(78, 92, 105);
    private static final Color LIVE = new Color(182, 46, 48);
    private static final Color DIFFERENCE = new Color(0, 94, 128);
    private static final Color GRID = new Color(232, 231, 219);
    private static final Color BLOCK_GRID = new Color(198, 202, 192);
    private static final Color DEAD = new Color(255, 254, 245);

    RuleComparisonPanel(RuleComparison result, int widthInCells) {
        super(new BorderLayout(0, 12));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setPreferredSize(new Dimension(852, 528));

        Set<Point> differences = result.differences();
        long generation = result.sourceGeneration();
        String title = "Generation " + generation + " → " + (generation + 1);
        String summary = differenceSummary(differences);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        header.add(label(title, 19f, Font.BOLD, INK));
        header.add(Box.createVerticalStrut(3));
        header.add(label(summary, 13f, Font.PLAIN, differences.isEmpty() ? MUTED : DIFFERENCE));
        add(header, BorderLayout.NORTH);

        JPanel boards = new JPanel(new GridLayout(1, 2, 16, 0));
        boards.setOpaque(false);
        boards.add(boardPanel("Conway", "B3/S23", result.conway(), differences, widthInCells));
        boards.add(boardPanel("HighLife", "B36/S23", result.highLife(), differences, widthInCells));
        add(boards, BorderLayout.CENTER);

        if (!differences.isEmpty()) {
            String legend = "Outlines mark different results on both boards.";
            if (differences.size() == 1) {
                Point cell = differences.iterator().next();
                boolean aliveInConway = result.conway().liveCells().contains(cell);
                legend = aliveInConway ? "Outlined cell: alive in Conway, dead in HighLife."
                                       : "Outlined cell: dead in Conway, alive in HighLife.";
            }
            add(label(legend, 12f, Font.PLAIN, MUTED), BorderLayout.SOUTH);
        }
        getAccessibleContext().setAccessibleName(title + ". " + summary);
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

    private static JPanel boardPanel(String rule, String notation, Generation outcome,
                                    Set<Point> differences, int widthInCells) {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.add(label(rule + "  " + notation, 14f, Font.BOLD, INK), BorderLayout.WEST);
        int count = outcome.liveCount();
        String population = count + (count == 1 ? " live cell" : " live cells");
        heading.add(label(population, 12f, Font.PLAIN, MUTED), BorderLayout.EAST);
        panel.add(heading, BorderLayout.NORTH);
        BoardView board = new BoardView(outcome.liveCells(), differences, widthInCells);
        board.getAccessibleContext().setAccessibleName(rule + " board");
        board.getAccessibleContext().setAccessibleDescription(population + ". " + differenceSummary(differences));
        panel.add(board, BorderLayout.CENTER);
        return panel;
    }

    private static final class BoardView extends JPanel {
        private final Set<Point> cells;
        private final Set<Point> differences;
        private final int widthInCells;

        BoardView(Set<Point> cells, Set<Point> differences, int widthInCells) {
            this.cells = cells;
            this.differences = differences;
            this.widthInCells = widthInCells;
            setOpaque(false);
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
