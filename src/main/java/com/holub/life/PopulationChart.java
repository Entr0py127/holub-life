package com.holub.life;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

/** Paints observed populations. Edits replace the current point, ticks extend the line. */
final class PopulationChart extends JPanel {
    private static final Color INK = new Color(36, 47, 59);
    private static final Color MUTED = new Color(78, 92, 105);
    private static final Color GRID = new Color(218, 225, 230);
    private static final Color SERIES = new Color(32, 104, 143);
    private final PopulationHistory history;
    private final JToggleButton all = new JToggleButton("All", true);
    private final JToggleButton recent = new JToggleButton("Last " + PopulationHistory.WINDOW);
    private final JPanel header = new JPanel(new BorderLayout());

    PopulationChart(PopulationHistory history) {
        this.history = history;
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(320, 124));
        getAccessibleContext().setAccessibleName("Population history");
        JLabel title = new JLabel("Population history");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(INK);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 2, 0));
        buttons.setOpaque(false);
        ButtonGroup modes = new ButtonGroup();
        for (JToggleButton button : List.of(all, recent)) {
            button.setMargin(new Insets(1, 7, 1, 7));
            button.addActionListener(event -> repaint());
            modes.add(button);
            buttons.add(button);
        }
        all.setToolTipText("Show populations from generation 0");
        recent.setToolTipText("Show the last " + PopulationHistory.WINDOW + " generations");
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(3, 12, 1, 10));
        header.add(title, BorderLayout.WEST);
        header.add(buttons, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        refresh();
    }

    void refresh() {
        boolean showModes = history.size() > PopulationHistory.WINDOW;
        all.setVisible(showModes);
        recent.setVisible(showModes);
        repaint();
    }

    void resetView() {
        all.setSelected(true);
        refresh();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D graph = (Graphics2D) g.create();
        try {
            graph.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawHistory(graph);
        } finally {
            graph.dispose();
        }
    }

    private void drawHistory(Graphics2D graph) {
        Font labelFont = getFont().deriveFont(11f);
        graph.setFont(labelFont);
        FontMetrics metrics = graph.getFontMetrics();
        int left = Math.max(26, metrics.stringWidth("4096") + 12);
        int right = getWidth() - 23;
        int top = Math.max(45, header.getHeight() + 18);
        int bottom = getHeight() - 24;
        if (right <= left || bottom <= top) {
            return;
        }

        List<PopulationHistory.Sample> samples = history.snapshot(recent.isSelected(), right - left + 1);
        PopulationHistory.Sample first = samples.getFirst();
        PopulationHistory.Sample last = samples.getLast();
        int maximum = 1;
        for (PopulationHistory.Sample sample : samples) {
            maximum = Math.max(maximum, sample.population());
        }
        graph.setColor(MUTED);
        graph.drawString("Live cells", left, top - 7);
        String range = first.generation() == last.generation()
                ? "Gen " + last.generation()
                : "Gen " + first.generation() + "–" + last.generation();
        graph.drawString(range, right - metrics.stringWidth(range), top - 7);
        graph.drawString(Integer.toString(maximum), left - 5 - metrics.stringWidth(Integer.toString(maximum)), top + 4);
        graph.drawString("0", left - 5 - metrics.stringWidth("0"), bottom + 4);
        graph.setColor(GRID);
        graph.drawLine(left, top, right, top);
        graph.drawLine(left, bottom, right, bottom);
        graph.drawLine(left, top, left, bottom);

        long firstGeneration = first.generation();
        long lastGeneration = last.generation();
        long span = Math.max(1, lastGeneration - firstGeneration);
        Path2D line = new Path2D.Double();
        graph.setColor(SERIES);
        graph.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < samples.size(); i++) {
            PopulationHistory.Sample sample = samples.get(i);
            double position = (double) (sample.generation() - firstGeneration) / span;
            int x = left + (int) Math.round(position * (right - left));
            int y = bottom - (int) Math.round((double) sample.population() * (bottom - top) / maximum);
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
            if (samples.size() <= 20 || i == samples.size() - 1) {
                graph.fillOval(x - 3, y - 3, 6, 6);
            }
            if (samples.size() == 1) {
                String value = sample.population() + (sample.population() == 1 ? " live cell" : " live cells");
                graph.drawString(value, x + 9, Math.min(bottom, Math.max(top + 11, y + 4)));
            }
        }
        graph.draw(line);

        graph.setColor(MUTED);
        graph.drawString(Long.toString(firstGeneration), left, bottom + 16);
        String axis = "Generation";
        graph.drawString(axis, (left + right - metrics.stringWidth(axis)) / 2, bottom + 16);
        if (samples.size() > 1) {
            String end = Long.toString(lastGeneration);
            graph.drawString(end, right - metrics.stringWidth(end), bottom + 16);
        }
    }
}
