package interface_adapter.search_exercises;

import entity.BodyPart;
import use_case.search_exercises.SearchExercisesInputBoundary;
import use_case.search_exercises.SearchExercisesInputData;

/**
 * Controller for the Search Exercises Use Case. Turns what the user entered on the screen into
 * {@link SearchExercisesInputData} and starts the search.
 */
public class SearchExercisesController {

    private final SearchExercisesInputBoundary searchExercisesInteractor;

    /**
     * Creates a controller.
     *
     * @param searchExercisesInteractor the use case to run
     */
    public SearchExercisesController(SearchExercisesInputBoundary searchExercisesInteractor) {
        this.searchExercisesInteractor = searchExercisesInteractor;
    }

    /**
     * Runs a search. The result arrives through the presenter, not as a return value.
     *
     * @param nameText       the text in the name box, passed on as typed; may be blank
     * @param bodyPartLabel  the body-part dropdown choice: {@link SearchExercisesViewModel#ANY} or one of
     *                       {@link SearchExercisesViewModel#BODY_PART_CHOICES}
     * @param equipmentLabel the equipment dropdown choice, or {@link SearchExercisesViewModel#ANY}
     * @throws IllegalArgumentException if {@code bodyPartLabel} is not one of the dropdown choices
     */
    public void execute(String nameText, String bodyPartLabel, String equipmentLabel) {
        BodyPart bodyPart = isAny(bodyPartLabel) ? null : BodyPartLabels.toBodyPart(bodyPartLabel);
        String equipment = isAny(equipmentLabel) ? null : equipmentLabel;
        searchExercisesInteractor.execute(new SearchExercisesInputData(nameText, bodyPart, equipment));
    }

    private static boolean isAny(String choice) {
        return choice == null || SearchExercisesViewModel.ANY.equals(choice);
    }
}
