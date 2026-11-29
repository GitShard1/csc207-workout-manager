package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.workout_history.ViewWorkoutHistoryController;
import interface_adapter.workout_history.WorkoutHistoryState;
import interface_adapter.workout_history.WorkoutHistoryViewModel;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

/**
 * The Workout History page (#9): past workouts on the left, newest first, the picked one's sets in the middle,
 * and total workouts + best lift per exercise on the right.
 */
public final class WorkoutHistoryView extends JPanel {
    private final DefaultListModel<String> workoutRows = new DefaultListModel<>();
    private final JList<String> workoutList = new JList<>(workoutRows);
    private final DefaultListModel<String> exerciseRows = new DefaultListModel<>();
    private final JList<String> exerciseList = new JList<>(exerciseRows);
    private final JLabel status = new JLabel(" ");
    private final JLabel picked = new JLabel("Pick a workout to see its sets.");
    private final DefaultListModel<String> bestLiftRows = new DefaultListModel<>();
    private final JList<String> bestLiftList = new JList<>(bestLiftRows);
    private final JLabel totalWorkouts = new JLabel(" ");

    // The workouts currently listed, in the same order as the list rows
    private List<WorkoutHistoryState.WorkoutItem> shownWorkouts = List.of();

    private final ViewWorkoutHistoryController controller;
    private final PageResponses responses;
    private final PageCalls calls;

    public WorkoutHistoryView(WorkoutHistoryViewModel viewModel, ViewWorkoutHistoryController controller,
                              ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.responses = responses;
        setBorder(new EmptyBorder(16, 20, 16, 20));

        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        header.add(new JLabel(WorkoutHistoryViewModel.TITLE));
        status.setName("History status");
        header.add(status);
        add(header, BorderLayout.NORTH);

        workoutList.setName("Workouts");
        workoutList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        exerciseList.setName("Sets");
        picked.setName("Picked workout");
        bestLiftList.setName("Best lifts");
        totalWorkouts.setName("Total workouts");

        final JPanel setsPanel = new JPanel(new BorderLayout(0, 4));
        setsPanel.add(picked, BorderLayout.NORTH);
        setsPanel.add(new JScrollPane(exerciseList), BorderLayout.CENTER);

        // #9 step 6: total workouts + heaviest weight per exercise
        final JPanel bestLiftsPanel = new JPanel(new BorderLayout(0, 4));
        bestLiftsPanel.add(totalWorkouts, BorderLayout.NORTH);
        bestLiftsPanel.add(new JScrollPane(bestLiftList), BorderLayout.CENTER);

        final JPanel content = new JPanel(new GridLayout(1, 3, 12, 0));
        content.add(new JScrollPane(workoutList));
        content.add(setsPanel);
        content.add(bestLiftsPanel);
        content.setPreferredSize(new Dimension(760, 260));
        add(content, BorderLayout.CENTER);

        // Opening a workout just shows what's already loaded, no second trip to Supabase
        workoutList.addListSelectionListener(event -> showPickedWorkout());

        // Load every time the page opens, and clear it when left so the next account never sees it
        calls = new PageCalls(WorkoutHistoryViewModel.VIEW_NAME, viewManagerModel,
                busy -> workoutList.setEnabled(!busy),
                this::loadHistory,
                () -> viewModel.setState(WorkoutHistoryState.empty()),
                () -> viewModel.setState(WorkoutHistoryState.empty()));

        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                render((WorkoutHistoryState) event.getNewValue());
            }
        }));
        render(viewModel.getState());
    }

    private void loadHistory() {
        calls.load(() -> calls.run(controller::execute,
                () -> status.setText("Something went wrong. Please try again."), responses));
    }

    private void render(WorkoutHistoryState state) {
        shownWorkouts = state.getWorkouts();

        workoutRows.clear();
        for (WorkoutHistoryState.WorkoutItem workout : shownWorkouts) {
            workoutRows.addElement(workout.getDate() + " - " + workout.getPlanName());
        }

        totalWorkouts.setText(state.getTotalWorkouts().isEmpty() ? " " : state.getTotalWorkouts() + ", best lifts:");
        bestLiftRows.clear();
        for (String bestLift : state.getBestLifts()) {
            bestLiftRows.addElement(bestLift);
        }

        // #9 extension 2a: no history yet, so point them at where workouts start
        final boolean noWorkoutsYet = state.isLoaded() && shownWorkouts.isEmpty();
        if (state.getError() != null) {
            status.setText(state.getError());

        } else if (noWorkoutsYet) {
            status.setText("No workouts yet. Start one from Workout Plans.");

        } else {
            status.setText(" ");
        }

        showPickedWorkout();
    }

    private void showPickedWorkout() {
        exerciseRows.clear();

        final int index = workoutList.getSelectedIndex();
        if (index < 0 || index >= shownWorkouts.size()) {
            picked.setText("Pick a workout to see its sets.");
            return;
        }

        final WorkoutHistoryState.WorkoutItem workout = shownWorkouts.get(index);
        picked.setText(workout.getPlanName() + " on " + workout.getDate());
        for (String line : workout.getExerciseLines()) {
            exerciseRows.addElement(line);
        }
    }
}
