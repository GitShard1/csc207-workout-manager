package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.workout_history.ViewWorkoutHistoryController;
import interface_adapter.workout_history.WorkoutHistoryState;
import interface_adapter.workout_history.WorkoutHistoryViewModel;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.List;

/**
 * The Workout History page (#9). Laid out like the Figma: every workout in a table across the top (newest first),
 * then the picked one's exercises and the best lift per exercise side by side, each in a card like the Dashboard.
 * The cards keep their own height, so a bigger window doesn't stretch them.
 */
public final class WorkoutHistoryView extends JPanel {
    // Same columns as the Dashboard's recent workouts
    private static final String[] WORKOUT_COLUMNS = {"Date", "Workout", "Exercises", "Volume"};
    private static final String[] EXERCISE_COLUMNS = {"Exercise", "Sets"};
    private static final String[] BEST_LIFT_COLUMNS = {"Exercise", "Best"};
    private static final int WORKOUT_ROWS_SHOWN = 6;
    private static final int DETAIL_ROWS_SHOWN = 8;
    private static final int GAP = 14;

    private final JTable workoutTable = PageStyle.readOnlyTable(WORKOUT_COLUMNS, WORKOUT_ROWS_SHOWN,
            120, 320, 80, 100);
    private final JTable exerciseTable = PageStyle.readOnlyTable(EXERCISE_COLUMNS, DETAIL_ROWS_SHOWN, 150, 250);
    private final JTable bestLiftTable = PageStyle.readOnlyTable(BEST_LIFT_COLUMNS, DETAIL_ROWS_SHOWN, 250, 100);
    private final JLabel status = new JLabel(" ");
    private final JLabel workoutsTitle = new JLabel("Workouts");
    private final JLabel picked = new JLabel("Pick a workout to see its sets.");

    // The workouts currently listed, in the same order as the table rows
    private List<WorkoutHistoryState.WorkoutItem> shownWorkouts = List.of();

    private final ViewWorkoutHistoryController controller;
    private final PageResponses responses;
    private final PageCalls calls;

    public WorkoutHistoryView(WorkoutHistoryViewModel viewModel, ViewWorkoutHistoryController controller,
                              ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout());
        this.controller = controller;
        this.responses = responses;

        // Everything goes in one column at the top (NORTH only gets what it needs, so nothing stretches)
        final JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.PAGE_AXIS));
        page.setBorder(new EmptyBorder(20, 24, 20, 24));
        add(page, BorderLayout.NORTH);

        addLeft(page, PageStyle.bigger(new JLabel(WorkoutHistoryViewModel.TITLE)));
        final JLabel subtitle = new JLabel("Every workout you have saved.");
        subtitle.setForeground(PageStyle.MUTED_TEXT);
        addLeft(page, subtitle);
        status.setName("History status");
        status.setBorder(new EmptyBorder(0, 0, GAP - 4, 0));
        addLeft(page, status);

        workoutTable.setName("Workouts");
        workoutTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        exerciseTable.setName("Sets");
        bestLiftTable.setName("Best lifts");
        picked.setName("Picked workout");
        workoutsTitle.setName("Total workouts");

        addLeft(page, card(workoutsTitle, workoutTable));

        // The picked workout next to the best lift per exercise (#9 step 6)
        final JPanel bottom = new JPanel(new GridLayout(1, 2, GAP, 0));
        bottom.setBorder(new EmptyBorder(GAP, 0, 0, 0));
        bottom.add(card(picked, exerciseTable));
        bottom.add(card(new JLabel("Best lifts"), bestLiftTable));
        addLeft(page, bottom);

        // Opening a workout just shows what's already loaded, no second trip to Supabase
        workoutTable.getSelectionModel().addListSelectionListener(event -> showPickedWorkout());

        // Load every time the page opens, and clear it when left so the next account never sees it
        calls = new PageCalls(WorkoutHistoryViewModel.VIEW_NAME, viewManagerModel,
                busy -> workoutTable.setEnabled(!busy),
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

        final DefaultTableModel workoutRows = rows(workoutTable);
        workoutRows.setRowCount(0);
        for (WorkoutHistoryState.WorkoutItem workout : shownWorkouts) {
            workoutRows.addRow(new Object[] {workout.getDate(), workout.getPlanName(), workout.getExerciseCount(),
                workout.getVolume()});
        }

        workoutsTitle.setText(state.getWorkoutsTitle());
        final DefaultTableModel bestLiftRows = rows(bestLiftTable);
        bestLiftRows.setRowCount(0);
        for (WorkoutHistoryState.BestLiftRow bestLift : state.getBestLifts()) {
            bestLiftRows.addRow(new Object[] {bestLift.exercise(), bestLift.best()});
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
        final DefaultTableModel exerciseRows = rows(exerciseTable);
        exerciseRows.setRowCount(0);

        final int index = workoutTable.getSelectedRow();
        if (index < 0 || index >= shownWorkouts.size()) {
            picked.setText("Pick a workout to see its sets.");
            return;
        }

        final WorkoutHistoryState.WorkoutItem workout = shownWorkouts.get(index);
        picked.setText(workout.getPlanName() + " on " + workout.getDate());
        for (WorkoutHistoryState.ExerciseRow exercise : workout.getExercises()) {
            exerciseRows.addRow(new Object[] {exercise.exercise(), exercise.sets()});
        }
    }

    private static DefaultTableModel rows(JTable table) {
        return (DefaultTableModel) table.getModel();
    }

    // A white card (same as the Dashboard's) with a title over a table
    private static JPanel card(JLabel title, JTable table) {
        final JPanel card = new JPanel(new BorderLayout(0, 10));
        PageStyle.makeCard(card, GAP);
        card.add(PageStyle.cardTitle(title), BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    // BoxLayout lines things up by each part's alignment, so keep them all on the left
    private static void addLeft(JPanel parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }
}
