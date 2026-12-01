package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.exercise_progress.ExerciseProgressController;
import interface_adapter.exercise_progress.ExerciseProgressState;
import interface_adapter.exercise_progress.ExerciseProgressState.Point;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import interface_adapter.exercise_progress.ExerciseProgressState.Status;
import interface_adapter.exercise_progress.ExerciseProgressViewModel;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/** Signed-in card for browsing daily heaviest sets from saved workouts. */
public final class ExerciseProgressView extends JPanel {
    private final ExerciseProgressViewModel viewModel;
    private final ExerciseProgressController controller;
    private final PageResponses responses;
    private final PageCalls calls;
    private final JComboBox<Series> exercise = new JComboBox<>();
    private final JButton refresh = new JButton("Refresh");
    private final JLabel status = new JLabel(" ");
    private final ExerciseProgressChart chart = new ExerciseProgressChart();
    private final DailyWeights weights = new DailyWeights();
    private String selectedExerciseId;

    public ExerciseProgressView(ExerciseProgressViewModel viewModel, ExerciseProgressController controller,
                                ViewManagerModel navigation, PageResponses responses) {
        super(new BorderLayout(0, 8));
        this.viewModel = viewModel;
        this.controller = controller;
        this.responses = responses;
        setBorder(new EmptyBorder(16, 20, 16, 20));

        final JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        final JLabel exerciseLabel = new JLabel("Exercise");
        exerciseLabel.setLabelFor(exercise);
        controls.add(exerciseLabel);
        controls.add(exercise);
        controls.add(refresh);
        status.setName("Exercise progress status");
        add(controls, BorderLayout.NORTH);
        add(chart, BorderLayout.CENTER);
        final JTable table = new JTable(weights);
        table.getAccessibleContext().setAccessibleName("Daily heaviest sets");
        table.setPreferredScrollableViewportSize(new Dimension(400, 4 * table.getRowHeight()));
        final JPanel details = new JPanel(new BorderLayout(0, 4));
        details.add(new JScrollPane(table), BorderLayout.CENTER);
        details.add(status, BorderLayout.SOUTH);
        add(details, BorderLayout.SOUTH);

        exercise.addActionListener(event -> showSelectedExercise());
        refresh.addActionListener(event -> load());
        calls = new PageCalls(viewModel.getViewName(), navigation, busy -> updateRefreshButton(),
                this::load, this::clear, viewModel::clear);
        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                render((ExerciseProgressState) event.getNewValue());
            }
        }));

        render(viewModel.getState());
        if (viewModel.getViewName().equals(navigation.getState())) {
            SwingThreads.onEdt(this::load);
        }
    }

    private void clear() {
        selectedExerciseId = null;
        viewModel.clear();
    }

    private void load() {
        final Series selected = (Series) exercise.getSelectedItem();
        if (selected != null) {
            selectedExerciseId = selected.exerciseId();
        }
        calls.load(() -> {
            viewModel.beginLoad();
            calls.run(controller::load, () -> viewModel.showFailure("Something went wrong. Try again."), responses);
        });
    }

    private void render(ExerciseProgressState state) {
        final DefaultComboBoxModel<Series> options = new DefaultComboBoxModel<>(state.series().toArray(Series[]::new));
        state.series().stream().filter(series -> series.exerciseId().equals(selectedExerciseId))
                .findFirst().ifPresent(options::setSelectedItem);
        exercise.setModel(options);
        exercise.setEnabled(!state.series().isEmpty());
        updateRefreshButton();
        refresh.setText(state.status() == Status.FAILED ? "Retry" : "Refresh");

        if (state.status() == Status.LOADED && state.series().isEmpty()) {
            status.setText("No exercise progress yet. Finish a workout to see your results here.");
        } else {
            status.setText(state.message().isEmpty() ? " " : state.message());
        }
        showSelectedExercise();
    }

    private void updateRefreshButton() {
        final Status current = viewModel.getState().status();
        refresh.setEnabled(!calls.isBusy() && (current == Status.LOADED || current == Status.FAILED));
    }

    private void showSelectedExercise() {
        final Series selected = (Series) exercise.getSelectedItem();
        final List<Point> points = selected == null ? List.of() : selected.points();
        chart.showSeries(points);
        weights.points = points;
        weights.fireTableDataChanged();
    }

    private static final class DailyWeights extends AbstractTableModel {
        private List<Point> points = List.of();

        @Override
        public int getRowCount() {
            return points.size();
        }

        @Override
        public int getColumnCount() {
            return 2;
        }

        @Override
        public String getColumnName(int column) {
            return column == 0 ? "Workout date" : "Heaviest set (kg)";
        }

        @Override
        public Object getValueAt(int row, int column) {
            final Point point = points.get(row);
            return column == 0 ? point.date() : point.kilograms();
        }
    }
}
