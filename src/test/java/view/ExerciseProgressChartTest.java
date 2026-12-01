package view;

import interface_adapter.exercise_progress.ExerciseProgressState.Point;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.onEdt;

class ExerciseProgressChartTest {
    private static final LocalDate FIRST = LocalDate.of(2026, 11, 1);
    private static final int WIDTH = 520;
    private static final int HEIGHT = 290;

    @Test
    void roundsBoundsButPreservesFractionalPositions() {
        final var axis = ExerciseProgressChart.WeightAxis.covering(52.5, 70);
        assertEquals(List.of("50", "55", "60", "65", "70"), java.util.stream.IntStream
                .rangeClosed(0, axis.intervals()).mapToObj(axis::label).toList());
        assertEquals(0.125, axis.fraction(java.math.BigDecimal.valueOf(52.5)));
    }

    @Test
    void emptySeriesHasNoMarks() throws Exception {
        assertTrue(markerCenters(render(List.of(), WIDTH, HEIGHT)).isEmpty());
    }

    @Test
    void singleZeroWeightStillPaintsOneCenteredMarker() throws Exception {
        final List<Integer> markers = markerCenters(render(List.of(new Point(FIRST, 0)), WIDTH, HEIGHT));

        assertEquals(1, markers.size());
        assertTrue(Math.abs(markers.getFirst() - WIDTH / 2) < 36);
    }

    @Test
    void flatSeriesUsesCalendarSpacingRatherThanEvenPointSpacing() throws Exception {
        final List<Integer> markers = markerCenters(render(List.of(new Point(FIRST, 65),
                new Point(FIRST.plusDays(1), 65), new Point(FIRST.plusDays(5), 65)), WIDTH, HEIGHT));

        assertEquals(3, markers.size());
        final double firstGap = markers.get(1) - markers.get(0);
        final double fullSpan = markers.get(2) - markers.get(0);
        assertEquals(0.2, firstGap / fullSpan, 0.02);
    }

    @Test
    void chartSmallerThanItsLabelsPaintsSafely() throws Exception {
        assertTrue(markerCenters(render(List.of(new Point(FIRST, 55)), 32, 24)).isEmpty());
    }

    @Test
    void largestFiniteWeightStillHasAPlottableVerticalRange() throws Exception {
        assertEquals(1, markerCenters(render(List.of(new Point(FIRST, Double.MAX_VALUE)), WIDTH, HEIGHT)).size());
    }

    /** Paint the real component off-screen, with the same Swing font metrics used in the app. */
    private static BufferedImage render(List<Point> points, int width, int height) throws Exception {
        final AtomicReference<BufferedImage> image = new AtomicReference<>();
        onEdt(() -> {
            final ExerciseProgressChart chart = new ExerciseProgressChart();
            chart.setSize(width, height);
            chart.showSeries(points);
            final BufferedImage painted = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            final Graphics2D graphics = painted.createGraphics();
            try {
                chart.paint(graphics);
            } finally {
                graphics.dispose();
            }
            image.set(painted);
        });
        return image.get();
    }

    /** Marker columns are thicker than the line, so each run locates one plotted date. */
    private static List<Integer> markerCenters(BufferedImage image) {
        final List<Integer> centers = new ArrayList<>();
        int start = -1;
        for (int x = 0; x < image.getWidth(); x++) {
            int seriesPixels = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                if (image.getRGB(x, y) == ExerciseProgressChart.SERIES_COLOR.getRGB()) {
                    seriesPixels++;
                }
            }
            if (seriesPixels >= 5 && start < 0) {
                start = x;
            } else if (seriesPixels < 5 && start >= 0) {
                centers.add((start + x - 1) / 2);
                start = -1;
            }
        }
        return centers;
    }
}
