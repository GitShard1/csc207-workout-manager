package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.PlanEditorState;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

/**
 * The View for the plan editor. Used to create a new plan, or to change an existing one. Add exercise opens the
 * exercise search in a dialog, and each picked exercise joins the plan with default targets the user can change.
 */
public class PlanEditorView extends JPanel {
    static final int DEFAULT_SETS = 3;
    static final int DEFAULT_REPS = 10;
    private static final int NUMBER_COLUMN = 0;
    private static final int SETS_COLUMN = 2;
    private static final int REPS_COLUMN = 3;
    private static final int WEIGHT_COLUMN = 4;
    private static final int ID_COLUMN = 5;

    private final PlanEditorViewModel viewModel;
    private final CreatePlanController createPlanController;
    private final EditPlanController editPlanController;
    private final ViewManagerModel viewManagerModel;
    private final PageResponses responses;
    private final PageCalls calls;
    private final SearchExercisesViewModel searchViewModel;
    private final ExerciseSearchPanel searchPanel;
    private final JPanel addExercisePanel;
    private JDialog addExerciseDialog;

    private final JLabel title = new JLabel("New plan");
    private final JTextField nameField = new JTextField(24);
    private final JLabel exercisesHeading = new JLabel("Exercises (0)");
    private final DefaultTableModel exerciseTableModel = new DefaultTableModel(
            new String[] {"#", "Exercise", "Sets", "Reps", "Weight (kg)", "Exercise ID"}, 0) {
        @Override
        public Class<?> getColumnClass(int column) {
            if (column == NUMBER_COLUMN || column == SETS_COLUMN || column == REPS_COLUMN) {
                return Integer.class;
            }
            else if (column == WEIGHT_COLUMN) {
                return Double.class;
            }
            return String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column >= SETS_COLUMN && column <= WEIGHT_COLUMN;
        }
    };
    private final JTable exerciseTable = new JTable(exerciseTableModel);
    private final JButton addExerciseButton = new JButton("Add exercise...");
    private final JButton addToPlanButton = new JButton("Add to plan");
    private final JButton doneAddingButton = new JButton("Done");
    private final JLabel addedStatus = new JLabel(" ");
    private final JButton removeButton = new JButton("Remove");
    private final JButton moveUpButton = new JButton("Move up");
    private final JButton moveDownButton = new JButton("Move down");
    private final JLabel status = new JLabel(" ");
    private final JButton cancelButton = new JButton("Cancel");
    private final JButton saveButton = new JButton("Save plan");

    public PlanEditorView(PlanEditorViewModel viewModel, CreatePlanController createPlanController,
                          EditPlanController editPlanController, ViewManagerModel viewManagerModel) {
        this(viewModel, createPlanController, editPlanController, viewManagerModel, null);
    }

    public PlanEditorView(PlanEditorViewModel viewModel, CreatePlanController createPlanController,
                          EditPlanController editPlanController, ViewManagerModel viewManagerModel,
                          PageResponses responses) {
        this(viewModel, createPlanController, editPlanController, viewManagerModel, responses, null, null);
    }

    /** A null {@code searchController} leaves out Add exercise. Search needs {@code responses} to run. */
    public PlanEditorView(PlanEditorViewModel viewModel, CreatePlanController createPlanController,
                          EditPlanController editPlanController, ViewManagerModel viewManagerModel,
                          PageResponses responses, SearchExercisesViewModel searchViewModel,
                          SearchExercisesController searchController) {
        super(new BorderLayout(0, 14));
        this.viewModel = viewModel;
        this.searchViewModel = searchViewModel;
        if (searchController == null || responses == null) {
            searchPanel = null;
            addExercisePanel = null;
        } else {
            searchPanel = new ExerciseSearchPanel(searchViewModel, searchController, this::runSearch);
            addExercisePanel = buildAddExercisePanel();
        }
        this.createPlanController = createPlanController;
        this.editPlanController = editPlanController;
        this.viewManagerModel = viewManagerModel;
        this.responses = responses;
        calls = responses == null ? null : new PageCalls(PlanEditorViewModel.VIEW_NAME, viewManagerModel,
                this::setBusy, () -> { }, this::clear, () -> { });
        if (calls != null) {
            cancelButton.setText("Back to Workout Plans");
        }
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(title, BorderLayout.NORTH);

        final JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(buildDetailsPanel());
        content.add(buildExercisesPanel());
        add(content, BorderLayout.CENTER);

        add(buildBottomPanel(), BorderLayout.SOUTH);

        addActions();

        viewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> render((PlanEditorState) event.getNewValue())));
        render(viewModel.getState());
        setBusy(false);
    }

    private JPanel buildDetailsPanel() {
        final JPanel details = new JPanel(new GridBagLayout());
        details.setAlignmentX(LEFT_ALIGNMENT);

        final GridBagConstraints constraints = new GridBagConstraints();
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, 8, 8);

        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        details.add(new JLabel("Plan details"), constraints);

        final JLabel nameLabel = new JLabel("Plan name");
        nameLabel.setLabelFor(nameField);
        constraints.gridy = 1;
        constraints.gridwidth = 1;
        details.add(nameLabel, constraints);

        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        details.add(nameField, constraints);

        details.setMaximumSize(new Dimension(Integer.MAX_VALUE, details.getPreferredSize().height));
        return details;
    }

    private JPanel buildExercisesPanel() {
        final JPanel exercises = new JPanel(new BorderLayout(8, 8));
        exercises.setAlignmentX(LEFT_ALIGNMENT);

        exercisesHeading.setName("Exercises heading");
        exercises.add(exercisesHeading, BorderLayout.NORTH);

        exerciseTable.setName("Plan exercises");
        exerciseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        final var renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", true);
        exerciseTable.setDefaultRenderer(String.class, renderer);
        exerciseTable.removeColumn(exerciseTable.getColumnModel().getColumn(ID_COLUMN));
        exercises.add(new JScrollPane(exerciseTable), BorderLayout.CENTER);

        final JPanel rowButtons = new JPanel(new GridLayout(0, 1, 0, 8));
        if (searchPanel != null) {
            rowButtons.add(addExerciseButton);
        }
        rowButtons.add(removeButton);
        rowButtons.add(moveUpButton);
        rowButtons.add(moveDownButton);
        final JPanel rowButtonsWrapper = new JPanel(new BorderLayout());
        rowButtonsWrapper.add(rowButtons, BorderLayout.NORTH);
        exercises.add(rowButtonsWrapper, BorderLayout.EAST);

        return exercises;
    }

    private JPanel buildAddExercisePanel() {
        final JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        panel.add(searchPanel, BorderLayout.CENTER);

        final JPanel bottom = new JPanel(new BorderLayout());
        addedStatus.setName("Add exercise status");
        bottom.add(addedStatus, BorderLayout.CENTER);
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(addToPlanButton);
        actions.add(doneAddingButton);
        bottom.add(actions, BorderLayout.EAST);
        panel.add(bottom, BorderLayout.SOUTH);

        addToPlanButton.setEnabled(false);
        searchPanel.onSelectionChange(() -> addToPlanButton.setEnabled(searchPanel.selectedExercise() != null));
        return panel;
    }

    private JPanel buildBottomPanel() {
        final JPanel bottom = new JPanel(new BorderLayout());

        status.setName("Plan editor status");
        bottom.add(status, BorderLayout.CENTER);

        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancelButton);
        actions.add(saveButton);
        bottom.add(actions, BorderLayout.EAST);

        return bottom;
    }

    private void addActions() {
        addExerciseButton.addActionListener(event -> {
            addedStatus.setText(" ");
            showAddExerciseDialog(addExercisePanel);
            searchPanel.focusNameField();
        });
        addToPlanButton.addActionListener(event -> {
            final SearchExercisesState.ExerciseRow picked = searchPanel.selectedExercise();
            if (picked != null) {
                addExercise(picked);
                addedStatus.setText("Added " + picked.getName() + ".");
            }
        });
        doneAddingButton.addActionListener(event -> hideAddExerciseDialog());
        removeButton.addActionListener(event -> {
            final int row = exerciseTable.getSelectedRow();
            if (row >= 0) {
                exerciseTableModel.removeRow(row);
                renumberRows();
            }
        });
        moveUpButton.addActionListener(event -> {
            final int row = exerciseTable.getSelectedRow();
            if (row > 0) {
                exerciseTableModel.moveRow(row, row, row - 1);
                renumberRows();
                exerciseTable.setRowSelectionInterval(row - 1, row - 1);
            }
        });
        moveDownButton.addActionListener(event -> {
            final int row = exerciseTable.getSelectedRow();
            if (row >= 0 && row < exerciseTableModel.getRowCount() - 1) {
                exerciseTableModel.moveRow(row, row, row + 1);
                renumberRows();
                exerciseTable.setRowSelectionInterval(row + 1, row + 1);
            }
        });
        saveButton.addActionListener(event -> savePlan());
        cancelButton.addActionListener(event -> cancel());
    }

    private void addExercise(SearchExercisesState.ExerciseRow exercise) {
        if (exerciseTable.isEditing()) {
            exerciseTable.getCellEditor().stopCellEditing();
        }
        exerciseTableModel.addRow(new Object[] {0, exercise.getName(), DEFAULT_SETS, DEFAULT_REPS, null,
                exercise.getExerciseId()});
        renumberRows();
        final int row = exerciseTableModel.getRowCount() - 1;
        exerciseTable.setRowSelectionInterval(row, row);
    }

    /** Shows the Add exercise dialog with this content. Tests override it, since a dialog needs a display. */
    void showAddExerciseDialog(JPanel content) {
        if (addExerciseDialog == null) {
            addExerciseDialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Add exercise",
                    Dialog.ModalityType.APPLICATION_MODAL);
            addExerciseDialog.setContentPane(content);
            addExerciseDialog.pack();
        }
        addExerciseDialog.setLocationRelativeTo(this);
        addExerciseDialog.setVisible(true);
    }

    void hideAddExerciseDialog() {
        if (addExerciseDialog != null) {
            addExerciseDialog.setVisible(false);
        }
    }

    private void runSearch(Runnable controllerCall) {
        calls.run(controllerCall, searchPanel::showFailure, responses);
    }

    private void savePlan() {
        if (exerciseTable.isEditing() && !exerciseTable.getCellEditor().stopCellEditing()) {
            status.setText("Error: Sets and reps must be whole numbers, and weight must be a number.");
            return;
        }

        final String name = nameField.getText();
        final ArrayList<String> exerciseIds = new ArrayList<>();
        final ArrayList<Integer> sets = new ArrayList<>();
        final ArrayList<Integer> reps = new ArrayList<>();
        final ArrayList<Double> weights = new ArrayList<>();
        for (int row = 0; row < exerciseTableModel.getRowCount(); row++) {
            exerciseIds.add((String) exerciseTableModel.getValueAt(row, ID_COLUMN));
            sets.add(countAt(row, SETS_COLUMN));
            reps.add(countAt(row, REPS_COLUMN));
            weights.add((Double) exerciseTableModel.getValueAt(row, WEIGHT_COLUMN));
        }

        final PlanEditorState state = viewModel.getState();
        if (state.isNewPlan()) {
            run("Saving plan...", () -> createPlanController.execute(name, exerciseIds, sets, reps, weights));
        }
        else {
            final UUID planId = state.planId();
            run("Saving plan...", () -> editPlanController.execute(planId, name, exerciseIds, sets, reps, weights));
        }
    }

    private Integer countAt(int row, int column) {
        final Integer value = (Integer) exerciseTableModel.getValueAt(row, column);
        if (value == null) {
            return 0;
        }
        return value;
    }

    /**
     * Asked by the sidebar before it leaves this screen, and by Cancel. Leaving clears the editor, so it asks
     * first when there are unsaved changes.
     */
    public boolean confirmLeave() {
        return !hasUnsavedChanges() || confirmDiscard();
    }

    private void cancel() {
        if (!confirmLeave()) {
            return;
        }
        clear();
        viewManagerModel.setState(PlansViewModel.VIEW_NAME);
    }

    /**
     * Whether leaving would lose anything. A new plan isn't saved yet, so anything on it counts, even a draft
     * from Build with AI. An existing plan is compared with how it was opened or last saved.
     */
    private boolean hasUnsavedChanges() {
        // Text that isn't a number is still typed in a cell
        if (exerciseTable.isEditing() && !exerciseTable.getCellEditor().stopCellEditing()) {
            return true;
        }

        final PlanEditorState state = viewModel.getState();
        if (state.isNewPlan()) {
            return !nameField.getText().isBlank() || exerciseTableModel.getRowCount() > 0;
        }
        if (!nameField.getText().equals(state.name())
                || exerciseTableModel.getRowCount() != state.exercises().size()) {
            return true;
        }
        for (int row = 0; row < exerciseTableModel.getRowCount(); row++) {
            final PlanEditorState.ExerciseRow saved = state.exercises().get(row);
            if (!saved.exerciseId().equals(exerciseTableModel.getValueAt(row, ID_COLUMN))
                    || saved.sets() != countAt(row, SETS_COLUMN)
                    || saved.reps() != countAt(row, REPS_COLUMN)
                    || !Objects.equals(saved.weight(), exerciseTableModel.getValueAt(row, WEIGHT_COLUMN))) {
                return true;
            }
        }
        return false;
    }

    private void clear() {
        if (exerciseTable.isEditing()) {
            exerciseTable.getCellEditor().cancelCellEditing();
        }
        hideAddExerciseDialog();
        if (searchViewModel != null) {
            searchViewModel.setState(SearchExercisesState.empty());
        }
        viewModel.setState(PlanEditorState.empty());
    }

    boolean confirmDiscard() {
        final String message;
        if (viewModel.getState().isNewPlan()) {
            message = "Discard this plan? It hasn't been saved.";
        }
        else {
            message = "Discard your changes? They haven't been saved.";
        }
        return JOptionPane.showConfirmDialog(this, message, "Discard plan",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void render(PlanEditorState state) {
        title.setText(state.isNewPlan() ? "New plan" : "Edit plan");

        if (state.error() != null) {
            status.setText("Error: " + state.error());
            return;
        }

        status.setText(calls != null && calls.isBusy() && !state.isNewPlan() ? "Plan saved." : " ");
        nameField.setText(state.name());
        exerciseTableModel.setRowCount(0);
        for (PlanEditorState.ExerciseRow row : state.exercises()) {
            exerciseTableModel.addRow(new Object[] {0, row.exerciseName(), row.sets(), row.reps(), row.weight(),
                    row.exerciseId()});
        }
        renumberRows();
    }

    private void renumberRows() {
        final int rowCount = exerciseTableModel.getRowCount();
        for (int row = 0; row < rowCount; row++) {
            exerciseTableModel.setValueAt(row + 1, row, NUMBER_COLUMN);
        }
        exercisesHeading.setText("Exercises (" + rowCount + ")");
    }

    private void run(String message, Runnable action) {
        status.setText(message);
        final Runnable failure = () -> status.setText("Something went wrong. Please try again.");
        if (calls == null) {
            setBusy(true);
            SwingThreads.inBackground(action, failure, () -> setBusy(false));
        } else {
            calls.run(action, failure, responses);
        }
    }

    private void setBusy(boolean busy) {
        nameField.setEnabled(!busy);
        exerciseTable.setEnabled(!busy);
        addExerciseButton.setEnabled(!busy);
        if (searchPanel != null) {
            searchPanel.setBusy(busy);
            addToPlanButton.setEnabled(!busy && searchPanel.selectedExercise() != null);
        }
        removeButton.setEnabled(!busy);
        moveUpButton.setEnabled(!busy);
        moveDownButton.setEnabled(!busy);
        cancelButton.setEnabled(!busy || calls != null);
        saveButton.setEnabled(!busy);
    }

}
