package view;

import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;

/**
 * The exercise search form with its results and the selected exercise's details. Used by the Exercise Library page
 * and by the plan editor's Add exercise dialog, each with its own view model and controller. The page can put its
 * own controls above and below the details (the exercise's picture, Add to plan).
 */
final class ExerciseSearchPanel extends JPanel {
    static final String FAILURE_MESSAGE = "Something went wrong. Please try again.";
    static final String NOTHING_PICKED = "Pick an exercise to see how to do it.";
    static final String NO_STEPS = "No steps listed for this exercise.";

    private static final Color CARD_BORDER = new Color(0xD9DDD9);
    private static final Color PICKED_ROW = new Color(0xD3E6D7);
    private static final Color MUTED_TEXT = new Color(0x6B6F6B);
    // Of the width beyond each card's preferred size, the share the results get; the details get the rest
    private static final double RESULTS_SHARE = 0.55;
    private static final int NAME_COLUMN_WIDTH = 240;
    private static final int SHORT_COLUMN_MIN_WIDTH = 70;
    private static final int SHORT_COLUMN_WIDTH = 100;
    private static final int SHORT_COLUMN_MAX_WIDTH = 140;

    private final SearchExercisesViewModel viewModel;
    private final JTextField nameField = new JTextField(18);
    private final JComboBox<String> bodyPartBox =
            new JComboBox<>(SearchExercisesViewModel.BODY_PART_CHOICES.toArray(String[]::new));
    private final JComboBox<String> equipmentBox =
            new JComboBox<>(SearchExercisesViewModel.EQUIPMENT_CHOICES.toArray(String[]::new));
    private final JButton searchButton = new JButton("Search");
    private final JLabel status = new JLabel(" ");
    private final JLabel resultsHeading = new JLabel();
    private final DefaultTableModel resultsModel = new DefaultTableModel(
            new String[] {"Name", "Body part", "Equipment", "Type"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable resultsTable = new JTable(resultsModel);

    private final JPanel detailsCard = new JPanel(new BorderLayout(0, 10));
    // A text area so long names wrap instead of being cut off
    private final JTextArea detailsTitle = new JTextArea(NOTHING_PICKED);
    private final JLabel detailsSummary = new JLabel(" ");
    private final JLabel primaryMuscle = new JLabel(" ");
    private final JLabel secondaryMuscles = new JLabel(" ");
    private final JLabel howToHeading = new JLabel("How to");
    private final JTextArea details = new JTextArea(3, 24);

    private List<SearchExercisesState.ExerciseRow> shownRows = List.of();
    private boolean rebuilding;
    private Runnable selectionListener = () -> { };

    /** {@code runSearch} runs a controller call; the owning page decides how it runs off the Swing thread. */
    ExerciseSearchPanel(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                        Consumer<Runnable> runSearch) {
        super(new BorderLayout(0, 12));
        this.viewModel = viewModel;

        add(buildForm(), BorderLayout.NORTH);
        add(buildResultsAndDetails(), BorderLayout.CENTER);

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

    /** A white box with a thin border, the look of each section on the page. */
    static JPanel card(JPanel content) {
        content.setOpaque(true);
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        return content;
    }

    private JPanel buildForm() {
        final JPanel form = new JPanel(new BorderLayout(0, 4));
        form.setOpaque(false);
        final JPanel fields = card(new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0)));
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

    private JPanel buildResultsAndDetails() {
        // Both cards grow with the window, so the details (with the steps) get a fair share of a wide screen
        final JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        final GridBagConstraints cell = new GridBagConstraints();
        cell.fill = GridBagConstraints.BOTH;
        cell.weighty = 1;
        cell.weightx = RESULTS_SHARE;
        cell.insets = new Insets(0, 0, 0, 12);
        columns.add(buildResults(), cell);
        cell.weightx = 1 - RESULTS_SHARE;
        cell.insets = new Insets(0, 0, 0, 0);
        columns.add(buildDetails(), cell);
        return columns;
    }

    private JPanel buildResults() {
        final JPanel results = card(new JPanel(new BorderLayout(0, 8)));
        resultsHeading.setName("Results heading");
        resultsHeading.setFont(resultsHeading.getFont().deriveFont(Font.BOLD));
        results.add(resultsHeading, BorderLayout.NORTH);

        resultsTable.setName("Exercise results");
        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.setSelectionBackground(PICKED_ROW);
        resultsTable.setSelectionForeground(resultsTable.getForeground());
        resultsTable.setRowHeight(resultsTable.getRowHeight() + 8);
        resultsTable.setShowVerticalLines(false);
        final DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", true);
        resultsTable.setDefaultRenderer(Object.class, renderer);
        sizeColumns();
        final JScrollPane resultsScroll = new JScrollPane(resultsTable);
        resultsScroll.getViewport().setBackground(Color.WHITE);
        resultsScroll.setPreferredSize(new Dimension(440, 260));
        results.setMinimumSize(new Dimension(320, 200));
        results.add(resultsScroll, BorderLayout.CENTER);
        return results;
    }

    private JPanel buildDetails() {
        card(detailsCard);
        detailsCard.setPreferredSize(new Dimension(300, 260));
        detailsCard.setMinimumSize(new Dimension(260, 200));

        // Fixed lines on top; the steps take the rest of the height
        final JPanel text = new JPanel(new BorderLayout(0, 4));
        text.setOpaque(false);
        final JPanel lines = new JPanel();
        lines.setOpaque(false);
        lines.setLayout(new BoxLayout(lines, BoxLayout.PAGE_AXIS));
        detailsTitle.setName("Exercise name");
        detailsTitle.setFont(primaryMuscle.getFont().deriveFont(Font.BOLD, primaryMuscle.getFont().getSize2D() + 5));
        detailsTitle.setEditable(false);
        detailsTitle.setFocusable(false);
        detailsTitle.setOpaque(false);
        detailsTitle.setBorder(null);
        detailsTitle.setLineWrap(true);
        detailsTitle.setWrapStyleWord(true);
        detailsSummary.setName("Exercise summary");
        detailsSummary.setForeground(MUTED_TEXT);
        primaryMuscle.setName("Primary muscle");
        secondaryMuscles.setName("Secondary muscles");
        howToHeading.setFont(howToHeading.getFont().deriveFont(Font.BOLD));
        for (JComponent line : List.of(detailsTitle, detailsSummary, primaryMuscle, secondaryMuscles)) {
            line.setAlignmentX(LEFT_ALIGNMENT);
            lines.add(line);
            lines.add(Box.createVerticalStrut(4));
        }
        lines.add(Box.createVerticalStrut(6));
        howToHeading.setAlignmentX(LEFT_ALIGNMENT);
        lines.add(howToHeading);
        text.add(lines, BorderLayout.NORTH);

        details.setName("Exercise details");
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        // Text areas default to a monospaced font; the steps read better in the page's font
        details.setFont(primaryMuscle.getFont());
        details.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        text.add(new JScrollPane(details), BorderLayout.CENTER);

        detailsCard.add(text, BorderLayout.CENTER);
        return detailsCard;
    }

    // Muscle, Equipment and Type hold short words, so they stop growing early and Name (long names) takes the rest
    private void sizeColumns() {
        final TableColumnModel columns = resultsTable.getColumnModel();
        columns.getColumn(0).setPreferredWidth(NAME_COLUMN_WIDTH);
        for (int column = 1; column < columns.getColumnCount(); column++) {
            columns.getColumn(column).setMinWidth(SHORT_COLUMN_MIN_WIDTH);
            columns.getColumn(column).setPreferredWidth(SHORT_COLUMN_WIDTH);
            columns.getColumn(column).setMaxWidth(SHORT_COLUMN_MAX_WIDTH);
        }
    }

    /** Puts a component above the exercise's name, such as its picture. */
    void setDetailsHeader(JComponent header) {
        detailsCard.add(header, BorderLayout.NORTH);
    }

    /** Puts a component at the bottom of the details, such as Add to plan. */
    void setDetailsFooter(JComponent footer) {
        detailsCard.add(footer, BorderLayout.SOUTH);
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
                resultsModel.addRow(new Object[] {row.getName(), row.getBodyPart(), row.getEquipment(),
                    row.getMechanic()});
            }
            rebuilding = false;
        }
        resultsHeading.setText("Results (" + shownRows.size() + ")");

        if (state.getError() != null) {
            status.setText(state.getError());
        } else if (state.getNotice() != null) {
            status.setText(state.getNotice());
        } else {
            status.setText(" ");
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
        showDetails(selected);
        selectionListener.run();
    }

    private void showDetails(SearchExercisesState.ExerciseRow row) {
        final boolean picked = row != null;
        detailsTitle.setText(picked ? row.getName() : NOTHING_PICKED);
        detailsSummary.setText(picked ? joinPresent(" · ", row.getBodyPart(), row.getEquipment(),
                row.getMechanic()) : " ");
        primaryMuscle.setText(picked && present(row.getTarget()) ? "Primary: " + row.getTarget() : " ");
        secondaryMuscles.setText(picked && !row.getSecondaryMuscles().isEmpty()
                ? "Secondary: " + String.join(", ", row.getSecondaryMuscles()) : " ");
        howToHeading.setVisible(picked);
        details.setText(picked ? numberedSteps(row.getInstructions()) : "");
        details.setCaretPosition(0);
    }

    private static String numberedSteps(List<String> instructions) {
        if (instructions.isEmpty()) {
            return NO_STEPS;
        }
        final StringBuilder text = new StringBuilder();
        int step = 1;
        for (String instruction : instructions) {
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(step).append(". ").append(instruction);
            step++;
        }
        return text.toString();
    }

    private static String joinPresent(String separator, String... values) {
        final StringBuilder text = new StringBuilder();
        for (String value : values) {
            if (present(value)) {
                if (!text.isEmpty()) {
                    text.append(separator);
                }
                text.append(value);
            }
        }
        return text.toString();
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}
