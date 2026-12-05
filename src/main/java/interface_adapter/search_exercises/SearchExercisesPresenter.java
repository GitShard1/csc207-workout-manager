package interface_adapter.search_exercises;

import use_case.search_exercises.SearchExercisesOutputBoundary;
import use_case.search_exercises.SearchExercisesOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Presenter for the Search Exercises Use Case. Turns the use case's results into display-ready rows and puts
 * them, or the error, into a new {@link SearchExercisesState}. It never touches the view directly.
 */
public class SearchExercisesPresenter implements SearchExercisesOutputBoundary {

    static final String NO_MATCHES_MESSAGE = "No exercises match your search. Try changing it.";

    private final SearchExercisesViewModel viewModel;

    // Runs each state change; the app passes SwingUtilities::invokeLater, tests use the default.
    private final Consumer<Runnable> publish;

    /**
     * Creates a presenter that updates the state on the calling thread.
     *
     * @param viewModel the view model to update
     */
    public SearchExercisesPresenter(SearchExercisesViewModel viewModel) {
        this(viewModel, Runnable::run);
    }

    /**
     * Creates a presenter that hands each state change to {@code publish}, for example to run it on the Swing
     * event dispatch thread when the search ran in the background.
     *
     * @param viewModel the view model to update
     * @param publish   runs each state change
     */
    public SearchExercisesPresenter(SearchExercisesViewModel viewModel, Consumer<Runnable> publish) {
        this.viewModel = viewModel;
        this.publish = publish;
    }

    /**
     * Shows the results, replacing any earlier rows, messages and selection. No results gives an empty table
     * with a notice rather than an error, since no match is not a failure.
     *
     * @param outputData the exercises found
     */
    @Override
    public void prepareSuccessView(SearchExercisesOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(SearchExercisesOutputData outputData) {
        List<SearchExercisesState.ExerciseRow> rows = new ArrayList<>();
        for (SearchExercisesOutputData.ExerciseResult result : outputData.results()) {
            rows.add(toRow(result));
        }
        String notice = rows.isEmpty() ? NO_MATCHES_MESSAGE : null;
        // The old selection may not be among the new results, so a new search starts with none.
        viewModel.setState(new SearchExercisesState(rows, null, notice, null));
    }

    /**
     * Shows the error and clears the table, so results of an earlier search aren't mistaken for this one's.
     *
     * @param errorMessage a message to show the user
     */
    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    private void applyFail(String errorMessage) {
        viewModel.setState(new SearchExercisesState(List.of(), errorMessage, null, null));
    }

    private static SearchExercisesState.ExerciseRow toRow(SearchExercisesOutputData.ExerciseResult result) {
        return new SearchExercisesState.ExerciseRow(result.exerciseID(), result.name(),
                BodyPartLabels.toLabel(result.bodyPart()), result.target(), result.secondaryMuscles(),
                result.equipment(), capitalize(result.mechanic()), result.instructions());
    }

    // WorkoutX sends "compound"; the Type column shows "Compound"
    private static String capitalize(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }
}
