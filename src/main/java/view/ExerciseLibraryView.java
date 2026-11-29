package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/** The View for Find an Exercise: search the exercise library and read about any result. */
public final class ExerciseLibraryView extends JPanel {
    private final ExerciseSearchPanel search;
    private final PageCalls calls;
    private final PageResponses responses;

    /** The Search Exercises presenter should publish through {@code responses}, like the other signed-in pages. */
    public ExerciseLibraryView(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                               ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout(0, 8));
        this.responses = responses;
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(new JLabel(SearchExercisesViewModel.TITLE), BorderLayout.NORTH);

        search = new ExerciseSearchPanel(viewModel, controller, this::runSearch);
        add(search, BorderLayout.CENTER);

        // Results are cleared when the page is left, so the next account starts from an empty search
        final Runnable reset = () -> viewModel.setState(SearchExercisesState.empty());
        calls = new PageCalls(SearchExercisesViewModel.VIEW_NAME, viewManagerModel, search::setBusy,
                search::focusNameField, reset, reset);
    }

    private void runSearch(Runnable controllerCall) {
        calls.run(controllerCall, search::showFailure, responses);
    }
}
