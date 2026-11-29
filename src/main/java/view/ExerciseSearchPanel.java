package view;

import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Consumer;

/**
 * The exercise search form with its results and the selected exercise's details. Used by the Exercise Library page
 * and by the plan editor's Add exercise dialog, each with its own view model and controller.
 */
final class ExerciseSearchPanel extends JPanel {
    static final String FAILURE_MESSAGE = "Something went wrong. Please try again.";

    private final SearchExercisesViewModel viewModel;
    private final JTextField nameField = new JTextField(18);
    private final JComboBox<String> bodyPartBox =
            new JComboBox<>(SearchExercisesViewModel.BODY_PART_CHOICES.toArray(String[]::new));
    private final JComboBox<String> equipmentBox =
            new JComboBox<>(SearchExercisesViewModel.EQUIPMENT_CHOICES.toArray(String[]::new));
    private final JButton searchButton = new JButton("Search");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel resultsModel = new DefaultTableModel(
            new String[] {"Exercise", "Body part", "Main muscle", "Equipment", "Movement"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable resultsTable = new JTable(resultsModel);
    private final JTextArea details = new JTextArea(8, 28);

    private List<SearchExercisesState.ExerciseRow> shownRows = List.of();
    private boolean rebuilding;
    private Runnable selectionListener = () -> { };

    /** {@code runSearch} runs a controller call; the owning page decides how it runs off the Swing thread. */
    ExerciseSearchPanel(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                        Consumer<Runnable> runSearch) {
        super(new BorderLayout(0, 8));
        this.viewModel = viewModel;

        add(buildForm(), BorderLayout.NORTH);
        add(buildResults(), BorderLayout.CENTER);

        final Runnable search = () -> {
            final String name = nameField.getText();
            final String bodyPart = (String) bodyPartBox.getSelectedItem();
            final String equipment = (String) equipmentBox.getSelectedItem();
            status.setText("Searching...");
            runSearch.accept(() -> controller.execute(name, bodyPart, equipment));
        };
        searchButton.addActionListener(event -> search.run());
        nameField.addActionListener(event -> search.run());
        resultsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!rebuilding && !event.getValueIsAdjusting()) {
                selectRow(resultsTable.getSelectedRow());
            }
        });

        viewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> render((SearchExercisesState) event.getNewValue())));
        render(viewModel.getState());
    }

    private JPanel buildForm() {
        final JPanel form = new JPanel(new BorderLayout(0, 4));
        final JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        fields.add(labelFor("Name", nameField));
        fields.add(nameField);
        fields.add(labelFor("Body part", bodyPartBox));
        fields.add(bodyPartBox);
        fields.add(labelFor("Equipment", equipmentBox));
        fields.add(equipmentBox);
        fields.add(searchButton);
        form.add(fields, BorderLayout.NORTH);

        status.setName("Search status");
        form.add(status, BorderLayout.SOUTH);
        return form;
    }

    private static JLabel labelFor(String text, Component field) {
        final JLabel label = new JLabel(text);
        label.setLabelFor(field);
        return label;
    }

    private JSplitPane buildResults() {
        resultsTable.setName("Exercise results");
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        final DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", true);
        resultsTable.setDefaultRenderer(Object.class, renderer);
        final JScrollPane resultsScroll = new JScrollPane(resultsTable);
        resultsScroll.setPreferredSize(new Dimension(460, 240));

        details.setName("Exercise details");
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        final JScrollPane detailsScroll = new JScrollPane(details);
        detailsScroll.setBorder(BorderFactory.createTitledBorder("Details"));

        final JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, resultsScroll, detailsScroll);
        split.setResizeWeight(0.65);
        return split;
    }

    /** The exercise picked in the results, or null when none is. */
    SearchExercisesState.ExerciseRow selectedExercise() {
        final String selectedId = viewModel.getState().getSelectedExerciseId();
        for (SearchExercisesState.ExerciseRow row : shownRows) {
            if (row.getExerciseId().equals(selectedId)) {
                return row;
            }
        }
        return null;
    }

    /** Runs whenever the picked exercise changes, including to none. */
    void onSelectionChange(Runnable listener) {
        selectionListener = listener;
    }

    void setBusy(boolean busy) {
        nameField.setEnabled(!busy);
        bodyPartBox.setEnabled(!busy);
        equipmentBox.setEnabled(!busy);
        searchButton.setEnabled(!busy);
        resultsTable.setEnabled(!busy);
    }

    void showFailure() {
        status.setText(FAILURE_MESSAGE);
    }

    void focusNameField() {
        nameField.requestFocusInWindow();
    }

    private void selectRow(int index) {
        final String id = index < 0 || index >= shownRows.size() ? null : shownRows.get(index).getExerciseId();
        final SearchExercisesState state = viewModel.getState();
        if (id == null ? state.getSelectedExerciseId() != null : !id.equals(state.getSelectedExerciseId())) {
            viewModel.setState(state.withSelectedExerciseId(id));
        }
    }

    private void render(SearchExercisesState state) {
        if (!state.getRows().equals(shownRows)) {
            rebuilding = true;
            shownRows = state.getRows();
            resultsModel.setRowCount(0);
            for (SearchExercisesState.ExerciseRow row : shownRows) {
                resultsModel.addRow(new Object[] {row.getName(), row.getBodyPart(), row.getTarget(),
                        row.getEquipment(), row.getMechanic()});
            }
            rebuilding = false;
        }

        if (state.getError() != null) {
            status.setText(state.getError());
        } else if (state.getNotice() != null) {
            status.setText(state.getNotice());
        } else if (shownRows.isEmpty()) {
            status.setText(" ");
        } else {
            status.setText(shownRows.size() == 1 ? "1 exercise found." : shownRows.size() + " exercises found.");
        }

        final SearchExercisesState.ExerciseRow selected = selectedExercise();
        final int selectedIndex = selected == null ? -1 : shownRows.indexOf(selected);
        rebuilding = true;
        if (selectedIndex < 0) {
            resultsTable.clearSelection();
        } else if (resultsTable.getSelectedRow() != selectedIndex) {
            resultsTable.setRowSelectionInterval(selectedIndex, selectedIndex);
        }
        rebuilding = false;
        details.setText(selected == null ? "" : describe(selected));
        details.setCaretPosition(0);
        selectionListener.run();
    }

    private static String describe(SearchExercisesState.ExerciseRow row) {
        final StringBuilder text = new StringBuilder(row.getName()).append('\n');
        appendLine(text, "Body part", row.getBodyPart());
        appendLine(text, "Main muscle", row.getTarget());
        appendLine(text, "Secondary muscles", String.join(", ", row.getSecondaryMuscles()));
        appendLine(text, "Equipment", row.getEquipment());
        appendLine(text, "Movement", row.getMechanic());
        if (!row.getInstructions().isEmpty()) {
            text.append("\nInstructions\n");
            int step = 1;
            for (String instruction : row.getInstructions()) {
                text.append(step).append(". ").append(instruction).append('\n');
                step++;
            }
        }
        return text.toString();
    }

    private static void appendLine(StringBuilder text, String label, String value) {
        if (value != null && !value.isBlank()) {
            text.append(label).append(": ").append(value).append('\n');
        }
    }
}
