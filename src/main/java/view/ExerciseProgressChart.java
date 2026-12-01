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
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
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
        final WeightAxis axis = WeightAxis.covering(min, max);

        final int dateWidth = Math.max(text.stringWidth(DATE_LABEL.format(first)),
                text.stringWidth(DATE_LABEL.format(last)));
        int weightWidth = 0;
        for (int index = 0; index <= axis.intervals(); index++) {
            weightWidth = Math.max(weightWidth, text.stringWidth(axis.label(index)));
        }
        final int left = PADDING + Math.max(weightWidth + PADDING, dateWidth / 2);
        final int right = getWidth() - PADDING - dateWidth / 2;
        final int top = PADDING + text.getHeight() + MARKER_RADIUS;
        final int bottom = getHeight() - PADDING - 2 * text.getHeight();
        return new Plot(left, top, right - left, bottom - top, first, days, axis);
    }

    private void drawAxes(Graphics2D canvas, FontMetrics text, Plot plot) {
        canvas.setColor(getForeground());
        canvas.drawString("Heaviest set (kg)", plot.left(), PADDING + text.getAscent());

        for (int index = 0; index <= plot.axis().intervals(); index++) {
            final int y = plot.y(plot.axis().tick(index));
            final String label = plot.axis().label(index);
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
            final int y = plot.y(BigDecimal.valueOf(point.kilograms()));
            if (previous != null) {
                canvas.drawLine(plot.x(ChronoUnit.DAYS.between(plot.firstDate(), previous.date())),
                        plot.y(BigDecimal.valueOf(previous.kilograms())), x, y);
            }
            canvas.fillOval(x - MARKER_RADIUS, y - MARKER_RADIUS, 2 * MARKER_RADIUS, 2 * MARKER_RADIUS);
            previous = point;
        }
    }

    // Decimal bounds can round outward even at the limits of finite double measurements.
    record WeightAxis(BigDecimal lower, BigDecimal step, int intervals) {
        static WeightAxis covering(double minimum, double maximum) {
            BigDecimal low = BigDecimal.valueOf(minimum);
            BigDecimal high = BigDecimal.valueOf(maximum);
            if (minimum == maximum) {
                final BigDecimal margin = high.multiply(new BigDecimal("0.05")).max(BigDecimal.ONE);
                low = low.subtract(margin).max(BigDecimal.ZERO);
                high = high.add(margin);
            }
            final BigDecimal target = high.subtract(low).divide(BigDecimal.valueOf(WEIGHT_INTERVALS));
            final int exponent = target.precision() - target.scale() - 1;
            final BigDecimal unit = BigDecimal.ONE.scaleByPowerOfTen(exponent);
            BigDecimal step = unit;
            for (double factor : new double[]{2, 2.5, 5, 10}) {
                final BigDecimal candidate = unit.multiply(BigDecimal.valueOf(factor));
                if (candidate.subtract(target).abs().compareTo(step.subtract(target).abs()) < 0) {
                    step = candidate;
                }
            }
            final BigDecimal first = low.divide(step, 0, RoundingMode.FLOOR);
            final BigDecimal last = high.divide(step, 0, RoundingMode.CEILING);
            return new WeightAxis(first.multiply(step), step, last.subtract(first).intValueExact());
        }

        BigDecimal tick(int index) {
            return lower.add(step.multiply(BigDecimal.valueOf(index)));
        }

        String label(int index) {
            final BigDecimal weight = tick(index).stripTrailingZeros();
            return weight.scale() < -3 || weight.scale() > 6 ? weight.toString() : weight.toPlainString();
        }

        double fraction(BigDecimal weight) {
            return weight.subtract(lower).divide(step.multiply(BigDecimal.valueOf(intervals)),
                    MathContext.DECIMAL64).doubleValue();
        }
    }

    private record Plot(int left, int top, int width, int height, LocalDate firstDate, long days,
                        WeightAxis axis) {
        int right() {
            return left + width;
        }

        int bottom() {
            return top + height;
        }

        int x(long day) {
            return left + (days == 0 ? width / 2 : (int) Math.round((double) day / days * width));
        }

        int y(BigDecimal weight) {
            return bottom() - (int) Math.round(axis.fraction(weight) * height);
        }
    }
}
