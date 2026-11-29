package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.exercise_progress.ExerciseProgressController;
import interface_adapter.exercise_progress.ExerciseProgressState;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import interface_adapter.exercise_progress.ExerciseProgressState.Status;
import interface_adapter.exercise_progress.ExerciseProgressViewModel;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/** Signed-in card for browsing daily heaviest sets from saved workouts. */
public final class ExerciseProgressView extends JPanel {
    private final ExerciseProgressViewModel viewModel;
    private final ExerciseProgressController controller;
    private final PageResponses responses;
    private final JComboBox<Series> exercise = new JComboBox<>();
    private final JButton refresh = new JButton("Refresh");
    private final JLabel status = new JLabel(" ");
    private final ExerciseProgressChart chart = new ExerciseProgressChart();
    private boolean active;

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
        add(status, BorderLayout.SOUTH);

        exercise.addActionListener(event -> showSelectedExercise());
        refresh.addActionListener(event -> load());
        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            final ExerciseProgressState state = (ExerciseProgressState) event.getNewValue();
            // A worker may have queued a render before the user left or started a fresh load.
            if (active && state == viewModel.getState()) {
                render(state);
            }
        }));
        // Sign-out goes through the same navigation model as the sidebar, so it also invalidates the load.
        navigation.addPropertyChangeListener(event -> SwingThreads.onEdt(() ->
                changePage(viewModel.getViewName().equals(event.getNewValue()))));

        render(viewModel.getState());
        changePage(viewModel.getViewName().equals(navigation.getState()));
    }

    private void changePage(boolean entering) {
        if (active != entering) {
            active = entering;
            if (entering) {
                load();
            } else {
                viewModel.clear();
                render(viewModel.getState());
            }
        }
    }

    private void load() {
        final long generation = responses.generation();
        final long requestId = viewModel.beginLoad();
        SwingThreads.inBackground(() -> {
            final Runnable publication = responses.capture(generation, () -> controller.load(requestId));
            SwingThreads.onEdt(() -> {
                if (responses.generation() == generation) {
                    publication.run();
                }
            });
        }, () -> {
            if (responses.generation() == generation) {
                viewModel.showFailure(requestId, "Something went wrong. Try again.");
            }
        }, () -> { });
    }

    private void render(ExerciseProgressState state) {
        exercise.setModel(new DefaultComboBoxModel<>(state.series().toArray(Series[]::new)));
        exercise.setEnabled(!state.series().isEmpty());
        refresh.setEnabled(active && state.status() != Status.LOADING);
        refresh.setText(state.status() == Status.FAILED ? "Retry" : "Refresh");

        if (state.status() == Status.LOADED && state.series().isEmpty()) {
            status.setText("No exercise progress yet. Finish a workout to see your results here.");
        } else {
            status.setText(state.message().isEmpty() ? " " : state.message());
        }
        showSelectedExercise();
    }

    private void showSelectedExercise() {
        final Series selected = (Series) exercise.getSelectedItem();
        chart.showSeries(selected == null ? List.of() : selected.points());
    }
}
