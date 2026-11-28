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
    private PopulationChart peer;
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
            button.addActionListener(event -> {
                if (peer != null) peer.selectRange(recent.isSelected());
                repaintCharts();
            });
            modes.add(button);
            buttons.add(button);
        }
        all.setToolTipText("Show populations from the first recorded generation");
        recent.setToolTipText("Show the last " + PopulationHistory.WINDOW + " generations");
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(3, 12, 1, 10));
        header.add(title, BorderLayout.WEST);
        header.add(buttons, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        refresh();
    }

    void shareScaleWith(PopulationChart other) {
        peer = other;
        other.peer = this;
        other.selectRange(recent.isSelected());
        refresh();
    }

    void stopSharingScale() {
        if (peer == null) return;
        PopulationChart other = peer;
        peer = null;
        other.peer = null;
        refresh();
        other.refresh();
    }

    private void repaintCharts() {
        repaint();
        if (peer != null) peer.repaint();
    }

    void refresh() {
        boolean showModes = history.size() > PopulationHistory.WINDOW
                || (peer != null && peer.history.size() > PopulationHistory.WINDOW);
        showRangeControls(showModes);
        if (peer != null) peer.showRangeControls(showModes);
        repaintCharts();
    }

    private void showRangeControls(boolean visible) {
        all.setVisible(visible);
        recent.setVisible(visible);
    }

    private void selectRange(boolean lastWindow) {
        (lastWindow ? recent : all).setSelected(true);
    }

    void resetView() {
        selectRange(false);
        if (peer != null) peer.selectRange(false);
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
        Axes axes = axesFor(samples);
        int maximum = axes.maximum();
        graph.setColor(MUTED);
        graph.drawString("Live cells", left, top - 7);
        long firstGeneration = axes.first();
        long lastGeneration = axes.last();
        String range = firstGeneration == lastGeneration
                ? "Gen " + lastGeneration : "Gen " + firstGeneration + "–" + lastGeneration;
        graph.drawString(range, right - metrics.stringWidth(range), top - 7);
        graph.drawString(Integer.toString(maximum), left - 5 - metrics.stringWidth(Integer.toString(maximum)), top + 4);
        graph.drawString("0", left - 5 - metrics.stringWidth("0"), bottom + 4);
        graph.setColor(GRID);
        graph.drawLine(left, top, right, top);
        graph.drawLine(left, bottom, right, bottom);
        graph.drawLine(left, top, left, bottom);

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
                int labelWidth = metrics.stringWidth(value);
                int labelX = x + 9 + labelWidth <= right ? x + 9 : Math.max(left, x - labelWidth - 9);
                graph.drawString(value, labelX, Math.min(bottom, Math.max(top + 11, y + 4)));
            }
        }
        graph.draw(line);

        graph.setColor(MUTED);
        graph.drawString(Long.toString(firstGeneration), left, bottom + 16);
        String axis = "Generation";
        graph.drawString(axis, (left + right - metrics.stringWidth(axis)) / 2, bottom + 16);
        if (lastGeneration > firstGeneration) {
            String end = Long.toString(lastGeneration);
            graph.drawString(end, right - metrics.stringWidth(end), bottom + 16);
        }
    }

    record Axes(long first, long last, int maximum) {
        static Axes covering(List<PopulationHistory.Sample> samples) {
            int maximum = 1;
            for (PopulationHistory.Sample sample : samples) {
                maximum = Math.max(maximum, sample.population());
            }
            return new Axes(samples.getFirst().generation(), samples.getLast().generation(), maximum);
        }
    }

    Axes axesFor(List<PopulationHistory.Sample> samples) {
        Axes own = Axes.covering(samples);
        if (peer == null) return own;
        // A one-pixel snapshot still includes both endpoints and extrema of the peer's range.
        Axes other = Axes.covering(peer.history.snapshot(recent.isSelected(), 1));
        return new Axes(Math.min(own.first(), other.first()), Math.max(own.last(), other.last()),
                Math.max(own.maximum(), other.maximum()));
    }
}
