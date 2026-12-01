package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** The View for Find an Exercise: search the exercise library and read about any result. */
public final class ExerciseLibraryView extends JPanel {
    static final String SUBTITLE = "Search exercises by muscle group and equipment · data from WorkoutX";

    private final ExerciseSearchPanel search;
    private final PageCalls calls;
    private final PageResponses responses;

    /** The Search Exercises presenter should publish through {@code responses}, like the other signed-in pages. */
    public ExerciseLibraryView(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                               ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout(0, 14));
        this.responses = responses;
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(buildHeader(), BorderLayout.NORTH);

        search = new ExerciseSearchPanel(viewModel, controller, this::runSearch);
        add(search, BorderLayout.CENTER);

        // Results are cleared when the page is left, so the next account starts from an empty search
        final Runnable reset = () -> viewModel.setState(SearchExercisesState.empty());
        calls = new PageCalls(SearchExercisesViewModel.VIEW_NAME, viewManagerModel, search::setBusy,
                search::focusNameField, reset, reset);
    }

    private static JPanel buildHeader() {
        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        final JLabel title = new JLabel(SearchExercisesViewModel.TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 8));
        final JLabel subtitle = new JLabel(SUBTITLE);
        subtitle.setForeground(Color.GRAY);
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        return header;
    }

    private void runSearch(Runnable controllerCall) {
        calls.run(controllerCall, search::showFailure, responses);
    }
}
