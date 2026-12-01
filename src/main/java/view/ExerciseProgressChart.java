package view;

import interface_adapter.exercise_progress.ExerciseProgressState.Point;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Draws chronological, daily weights. Distances on the horizontal axis are calendar days. */
final class ExerciseProgressChart extends JPanel {
    private static final int PADDING = 12;
    private static final int MARKER_RADIUS = 4;
    private static final int WEIGHT_INTERVALS = 4;
    static final Color SERIES_COLOR = new Color(40, 108, 181);
    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("MMM d, uuuu");
    private List<Point> points = List.of();

    ExerciseProgressChart() {
        setPreferredSize(new Dimension(520, 290));
        getAccessibleContext().setAccessibleName("Heaviest set in kilograms by workout date");
    }

    void showSeries(List<Point> series) {
        points = List.copyOf(series);
        if (points.isEmpty()) {
            getAccessibleContext().setAccessibleDescription("");
        } else {
            final Point latest = points.getLast();
            final String count = points.size() == 1 ? "1 logged date." : points.size() + " logged dates.";
            getAccessibleContext().setAccessibleDescription(count + " Latest set on " + DATE_LABEL.format(latest.date())
                    + " was " + latest.kilograms() + " kg.");
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (points.isEmpty()) {
            return;
        }

        final Graphics2D canvas = (Graphics2D) graphics.create();
        try {
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            final FontMetrics text = canvas.getFontMetrics();
            final Plot plot = createPlot(text);
            if (plot.width() > 0 && plot.height() > 0) {
                drawAxes(canvas, text, plot);
                drawSeries(canvas, plot);
            }
        } finally {
            canvas.dispose();
        }
    }

    private Plot createPlot(FontMetrics text) {
        final LocalDate first = points.getFirst().date();
        final LocalDate last = points.getLast().date();
        final long days = ChronoUnit.DAYS.between(first, last);
        double min = Double.POSITIVE_INFINITY;
        double max = 0;
        for (Point point : points) {
            min = Math.min(min, point.kilograms());
            max = Math.max(max, point.kilograms());
        }
        // A flat series still needs a vertical range. Keep the lower bound at or above zero.
        if (max - min < 1) {
            final double margin = Math.max(1, max * 0.05);
            min = Math.max(0, min - margin);
            max = Math.min(Double.MAX_VALUE, max + margin);
        }

        final int dateWidth = Math.max(text.stringWidth(DATE_LABEL.format(first)),
                text.stringWidth(DATE_LABEL.format(last)));
        int weightWidth = 0;
        for (int index = 0; index <= WEIGHT_INTERVALS; index++) {
            weightWidth = Math.max(weightWidth, text.stringWidth(formatWeight(tickWeight(min, max, index))));
        }
        final int left = PADDING + Math.max(weightWidth + PADDING, dateWidth / 2);
        final int right = getWidth() - PADDING - dateWidth / 2;
        final int top = PADDING + text.getHeight() + MARKER_RADIUS;
        final int bottom = getHeight() - PADDING - 2 * text.getHeight();
        return new Plot(left, top, right - left, bottom - top, first, days, min, max);
    }

    private void drawAxes(Graphics2D canvas, FontMetrics text, Plot plot) {
        canvas.setColor(getForeground());
        canvas.drawString("Heaviest set (kg)", plot.left(), PADDING + text.getAscent());

        for (int index = 0; index <= WEIGHT_INTERVALS; index++) {
            final double proportion = (double) index / WEIGHT_INTERVALS;
            final int y = plot.bottom() - (int) Math.round(plot.height() * proportion);
            final String label = formatWeight(tickWeight(plot.minKg(), plot.maxKg(), index));
            final Color foreground = getForeground();
            canvas.setColor(new Color(foreground.getRed(), foreground.getGreen(), foreground.getBlue(), 45));
            canvas.drawLine(plot.left(), y, plot.right(), y);
            canvas.setColor(foreground);
            canvas.drawString(label, plot.left() - 6 - text.stringWidth(label), y + text.getAscent() / 2);
        }
        canvas.drawLine(plot.left(), plot.top(), plot.left(), plot.bottom());
        canvas.drawLine(plot.left(), plot.bottom(), plot.right(), plot.bottom());
        drawDateLabels(canvas, text, plot);
    }

    private static void drawDateLabels(Graphics2D canvas, FontMetrics text, Plot plot) {
        final int spacePerLabel = text.stringWidth("Sep 30, 2026") + PADDING;
        final int intervals = (int) Math.min(plot.days(), Math.min(4, plot.width() / spacePerLabel));
        // A single date or a narrow chart has room for one label.
        for (int index = 0; index <= intervals; index++) {
            final long offset = intervals == 0 ? 0 : Math.round((double) plot.days() * index / intervals);
            final String date = DATE_LABEL.format(plot.firstDate().plusDays(offset));
            final int x = plot.x(offset);
            canvas.drawLine(x, plot.bottom(), x, plot.bottom() + 3);
            canvas.drawString(date, x - text.stringWidth(date) / 2, plot.bottom() + text.getHeight());
        }
        final String axisLabel = "Workout date";
        canvas.drawString(axisLabel, plot.left() + (plot.width() - text.stringWidth(axisLabel)) / 2,
                plot.bottom() + 2 * text.getHeight());
    }

    private void drawSeries(Graphics2D canvas, Plot plot) {
        canvas.setColor(SERIES_COLOR);
        canvas.setStroke(new BasicStroke(2));
        Point previous = null;
        for (Point point : points) {
            final int x = plot.x(ChronoUnit.DAYS.between(plot.firstDate(), point.date()));
            final int y = plot.y(point.kilograms());
            if (previous != null) {
                canvas.drawLine(plot.x(ChronoUnit.DAYS.between(plot.firstDate(), previous.date())),
                        plot.y(previous.kilograms()), x, y);
            }
            canvas.fillOval(x - MARKER_RADIUS, y - MARKER_RADIUS, 2 * MARKER_RADIUS, 2 * MARKER_RADIUS);
            previous = point;
        }
    }

    private static String formatWeight(double kilograms) {
        final boolean useExponent = kilograms >= 10000 || (kilograms > 0 && kilograms < 0.01);
        return new DecimalFormat(useExponent ? "0.##E0" : "0.##").format(kilograms);
    }

    private static double tickWeight(double min, double max, int index) {
        return min + (max - min) * ((double) index / WEIGHT_INTERVALS);
    }

    private record Plot(int left, int top, int width, int height, LocalDate firstDate, long days,
                        double minKg, double maxKg) {
        int right() {
            return left + width;
        }

        int bottom() {
            return top + height;
        }

        int x(long day) {
            return left + (days == 0 ? width / 2 : (int) Math.round((double) day / days * width));
        }

        int y(double weight) {
            return bottom() - (int) Math.round((weight - minKg) / (maxKg - minKg) * height);
        }
    }
}
