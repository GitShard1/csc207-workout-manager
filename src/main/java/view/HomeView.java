package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeState;
import interface_adapter.home.HomeViewModel;
import interface_adapter.home.LoadHomeController;
import interface_adapter.logout.LogOutController;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public final class HomeView extends JPanel {
    private static final String[] RECENT_COLUMNS = {"Date", "Workout", "Exercises", "Volume"};

    private final JLabel signedInAs = new JLabel();
    private final JLabel handle = new JLabel();
    private final JButton logOut = new JButton("Log Out");

    // Dashboard summary (Load Home, #42)
    private final JLabel error = new JLabel(" ");
    private final JLabel workoutsThisMonth = new JLabel();
    private final JLabel workoutsChange = new JLabel();
    private final JLabel volumeThisMonth = new JLabel();
    private final JLabel volumeChange = new JLabel();
    private final JLabel noWorkouts = new JLabel("No workouts yet. Finish one and it shows up here.");
    private final DefaultTableModel recentRows = new DefaultTableModel(RECENT_COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final HomeViewModel viewModel;
    private PageCalls calls;

    /** Just who's signed in + Log Out, no summary (for tests that don't need it). */
    public HomeView(HomeViewModel viewModel, LogOutController controller) {
        this(viewModel, controller, null, null, null);
    }

    public HomeView(HomeViewModel viewModel, LogOutController controller, LoadHomeController loadHomeController,
                    ViewManagerModel viewManagerModel, PageResponses responses) {
        this.viewModel = viewModel;
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        setBorder(new EmptyBorder(16, 20, 16, 20));
        addLeft(new JLabel(HomeViewModel.TITLE));
        signedInAs.setName("Signed in as");
        addLeft(signedInAs);
        handle.setName("Handle");
        addLeft(handle);

        error.setName("Dashboard error");
        addLeft(error);

        // This month next to last month, like the Figma's stat panels
        final JPanel stats = new JPanel(new GridLayout(1, 2, 12, 0));
        stats.add(statPanel("Workouts this month", workoutsThisMonth, workoutsChange));
        stats.add(statPanel("Volume this month", volumeThisMonth, volumeChange));
        addLeft(stats);

        addLeft(new JLabel("Recent workouts"));
        final JTable recentTable = new JTable(recentRows);
        recentTable.setName("Recent workouts");
        final JScrollPane recentScroll = new JScrollPane(recentTable);
        recentScroll.setPreferredSize(new Dimension(420, 120));
        addLeft(recentScroll);
        noWorkouts.setName("No workouts");
        addLeft(noWorkouts);

        addLeft(logOut);

        logOut.addActionListener(event -> {
            logOut.setEnabled(false);
            SwingThreads.inBackground(controller::logOut, () -> { }, () -> logOut.setEnabled(true));
        });
        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls == null || calls.acceptsResults()) {
                render((HomeState) event.getNewValue());
            }
        }));
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                if (getRootPane() != null) {
                    getRootPane().setDefaultButton(null);
                }
                logOut.requestFocusInWindow();
            }
        });

        // Load the summary every time the Dashboard opens, and clear it when left so the next account never sees it
        if (loadHomeController != null) {
            calls = new PageCalls(HomeViewModel.VIEW_NAME, viewManagerModel, busy -> { },
                    () -> calls.load(() -> calls.run(loadHomeController::execute,
                            () -> error.setText("Something went wrong. Please try again."), responses)),
                    this::clearSummary,
                    this::clearSummary);
        }
        render(viewModel.getState());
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

        recentRows.setRowCount(0);
        for (HomeState.RecentWorkoutRow row : summary.recentWorkouts()) {
            recentRows.addRow(new Object[] {row.date(), row.workout(), row.exercises(), row.volume()});
        }

        // Only say "no workouts" once the summary has actually loaded
        final boolean summaryLoaded = !summary.workoutsThisMonth().isEmpty();
        noWorkouts.setVisible(summaryLoaded && summary.recentWorkouts().isEmpty());
    }

    private static JPanel statPanel(String title, JLabel value, JLabel change) {
        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
        panel.add(new JLabel(title));
        value.setName(title);
        panel.add(value);
        change.setName(title + " change");
        panel.add(change);
        return panel;
    }

    // BoxLayout lines things up by each part's alignment, so keep them all on the left
    private void addLeft(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(component);
    }
}
