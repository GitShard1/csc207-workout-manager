package interface_adapter.search_exercises;

import entity.BodyPart;
import interface_adapter.ViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * The View Model for the Search Exercises View. Holds the current {@link SearchExercisesState} and notifies the
 * view whenever the presenter replaces it. Also holds the fixed text the view shows, so the view and the
 * controller read the same labels.
 */
public class SearchExercisesViewModel extends ViewModel<SearchExercisesState> {

    public static final String VIEW_NAME = "Search Exercises";

    // What the user sees
    public static final String TITLE = "Exercise Library";

    /** The dropdown choice meaning "don't filter on this". */
    public static final String ANY = "Any";

    /** The body-part dropdown: {@link #ANY} first, then every body part's label. */
    public static final List<String> BODY_PART_CHOICES = bodyPartChoices();

    /** Starts with nothing searched. */
    public SearchExercisesViewModel() {
        super(VIEW_NAME, SearchExercisesState.empty());
    }

    private static List<String> bodyPartChoices() {
        List<String> choices = new ArrayList<>();
        choices.add(ANY);
        for (BodyPart bodyPart : BodyPart.values()) {
            choices.add(BodyPartLabels.toLabel(bodyPart));
        }
        return List.copyOf(choices);
    }
}
