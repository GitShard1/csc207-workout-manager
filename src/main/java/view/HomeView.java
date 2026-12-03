package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeState;
import interface_adapter.home.HomeViewModel;
import interface_adapter.home.LoadHomeController;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.LayoutManager;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * The Dashboard. Laid out like the Figma: header, two stat cards, a personal records card across the row,
 * then the recent workouts card. Everything sits at the top and keeps its own height, so a bigger window
 * doesn't stretch any of it.
 */
public final class HomeView extends JPanel {
    private static final String[] RECENT_COLUMNS = {"Date", "Workout", "Exercises", "Volume"};

    // Load Home sends at most 5 recent workouts, so the table is exactly that tall
    private static final int RECENT_ROWS_SHOWN = 5;
    private static final int GAP = 14;

    private final JLabel signedInAs = new JLabel();
    private final JLabel handle = new JLabel();

    // Dashboard summary (Load Home, #42)
    private final JLabel error = new JLabel(" ");
    private final JLabel workoutsThisMonth = new JLabel();
    private final JLabel workoutsChange = new JLabel();
    private final JLabel volumeThisMonth = new JLabel();
    private final JLabel volumeChange = new JLabel();
    private final JLabel recordsTitle = new JLabel();
    private final JPanel recordColumns = new JPanel(new GridLayout(1, 0, GAP, 0));
    private final JLabel noRecords = new JLabel("No new personal records this month yet.");
    private final JLabel noWorkouts = new JLabel("No workouts yet. Finish one and it shows up here.");
    private final DefaultTableModel recentRows = new DefaultTableModel(RECENT_COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final HomeViewModel viewModel;
    private final LoadHomeController loadHomeController;
    private final PageResponses responses;
    private final PageCalls calls;

    public HomeView(HomeViewModel viewModel, LoadHomeController loadHomeController,
                    ViewManagerModel viewManagerModel, PageResponses responses) {
        this.viewModel = viewModel;
        this.loadHomeController = loadHomeController;
        this.responses = responses;
        // Everything goes in one column at the top (NORTH only gets what it needs, so nothing stretches)
        setLayout(new BorderLayout());
        final JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.PAGE_AXIS));
        page.setBorder(new EmptyBorder(20, 24, 20, 24));
        add(page, BorderLayout.NORTH);

        // Header: title, then who's signed in on one line
        addLeft(page, bigger(new JLabel(HomeViewModel.TITLE)));
        signedInAs.setName("Signed in as");
        handle.setName("Handle");
        final JPanel who = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        who.add(signedInAs);
        who.add(Box.createHorizontalStrut(8));
        who.add(handle);
        addLeft(page, who);
        error.setName("Dashboard error");
        addLeft(page, error);
        page.add(Box.createVerticalStrut(GAP - 4));

        // This month next to last month, like the Figma's stat cards
        final JPanel stats = new JPanel(new GridLayout(1, 2, GAP, 0));
        stats.add(statCard("Workouts this month", workoutsThisMonth, workoutsChange));
        stats.add(statCard("Volume this month", volumeThisMonth, volumeChange));
        addLeft(page, stats);
        page.add(Box.createVerticalStrut(GAP));

        // Personal records get the whole row, one column per record
        final JPanel records = card(new BorderLayout(0, 10));
        recordsTitle.setName("Personal records");
        records.add(recordsTitle, BorderLayout.NORTH);
        recordColumns.setOpaque(false);
        records.add(recordColumns, BorderLayout.CENTER);
        noRecords.setName("No personal records");
        addLeft(page, records);
        page.add(Box.createVerticalStrut(GAP));

        final JPanel recent = card(new BorderLayout(0, 10));
        recent.add(new JLabel("Recent workouts"), BorderLayout.NORTH);
        final JTable recentTable = new JTable(recentRows);
        recentTable.setName("Recent workouts");
        recentTable.setPreferredScrollableViewportSize(
                new Dimension(400, recentTable.getRowHeight() * RECENT_ROWS_SHOWN));
        recent.add(new JScrollPane(recentTable), BorderLayout.CENTER);
        noWorkouts.setName("No workouts");
        recent.add(noWorkouts, BorderLayout.SOUTH);
        addLeft(page, recent);

        // Load the summary every time the Dashboard opens, and clear it when left so the next account never sees it
        calls = new PageCalls(HomeViewModel.VIEW_NAME, viewManagerModel, busy -> { },
                this::loadSummary, this::clearSummary, this::clearSummary);
        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                render((HomeState) event.getNewValue());
            }
        }));
        // No buttons here, so Enter shouldn't press the last page's button (like Change Password)
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                if (getRootPane() != null) {
                    getRootPane().setDefaultButton(null);
                }
            }
        });
        render(viewModel.getState());
    }

    private void loadSummary() {
        calls.load(() -> calls.run(loadHomeController::execute,
                () -> error.setText("Something went wrong. Please try again."), responses));
    }

    private void clearSummary() {
        viewModel.setState(viewModel.getState().withSummary(HomeState.Summary.empty()));
    }

    private void render(HomeState state) {
        signedInAs.setText(state.signedInAs());
        handle.setText(state.handle());

        // Keeps its height when there's no error, so the page doesn't jump
        final boolean hasError = state.error() != null;
        error.setText(hasError ? state.error() : " ");

        final HomeState.Summary summary = state.summary();
        workoutsThisMonth.setText(summary.workoutsThisMonth());
        workoutsChange.setText(summary.workoutsChange());
        volumeThisMonth.setText(summary.volumeThisMonth());
        volumeChange.setText(summary.volumeChange());

        // How many records there are changes, so the columns are made again each time
        recordsTitle.setText(summary.personalRecordsTitle());
        recordColumns.removeAll();
        for (HomeState.PersonalRecordCard record : summary.personalRecords()) {
            recordColumns.add(recordColumn(record));
        }
        if (summary.loaded() && summary.personalRecords().isEmpty()) {
            recordColumns.add(noRecords);
        }
        recordColumns.revalidate();
        recordColumns.repaint();

        recentRows.setRowCount(0);
        for (HomeState.RecentWorkoutRow row : summary.recentWorkouts()) {
            recentRows.addRow(new Object[] {row.date(), row.workout(), row.exercises(), row.volume()});
        }

        noWorkouts.setVisible(summary.loaded() && summary.recentWorkouts().isEmpty());
    }

    private static JPanel statCard(String title, JLabel value, JLabel change) {
        final JPanel card = card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.PAGE_AXIS));
        addLeft(card, new JLabel(title));
        value.setName(title);
        addLeft(card, bigger(value));
        change.setName(title + " change");
        addLeft(card, lowered(change));
        return card;
    }

    // "Squat" / "100 kg" / "was 95 kg, Nov 7", same shape as a stat card
    private static JPanel recordColumn(HomeState.PersonalRecordCard record) {
        final JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.PAGE_AXIS));
        addLeft(column, new JLabel(record.exercise()));
        addLeft(column, bigger(new JLabel(record.best())));
        addLeft(column, lowered(new JLabel(record.previousBest())));
        return column;
    }

    // White box with a thin grey line, like the Figma's cards
    private static JPanel card(LayoutManager layout) {
        final JPanel card = layout == null ? new JPanel() : new JPanel(layout);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD4D4D4)), new EmptyBorder(GAP, GAP, GAP, GAP)));
        return card;
    }

    // Titles and the numbers that matter, a bit bigger (not bold)
    private static JLabel bigger(JLabel label) {
        label.setFont(label.getFont().deriveFont(label.getFont().getSize2D() + 6));
        return label;
    }

    // The line under a number sits a little lower, so it reads as a separate line
    private static JLabel lowered(JLabel label) {
        label.setBorder(new EmptyBorder(4, 0, 0, 0));
        return label;
    }

    // BoxLayout lines things up by each part's alignment, so keep them all on the left
    private static void addLeft(JComponent parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }
}
