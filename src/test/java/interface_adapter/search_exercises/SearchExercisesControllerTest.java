package interface_adapter.search_exercises;

import entity.BodyPart;
import org.junit.jupiter.api.Test;
import use_case.search_exercises.SearchExercisesInputData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SearchExercisesControllerTest {
    // A fake interactor: it only remembers what the controller sent it.
    private SearchExercisesInputData received;
    private final SearchExercisesController controller =
            new SearchExercisesController(inputData -> received = inputData);

    @Test
    void dropdownLabelsBecomeUseCaseValuesTest() {
        controller.execute("press", "Upper Legs", "barbell");

        assertEquals("press", received.name());
        assertEquals(BodyPart.UPPER_LEGS, received.bodyPart());
        assertEquals("barbell", received.equipment());
    }

    @Test
    void anyMeansNoFilterTest() {
        controller.execute("", SearchExercisesViewModel.ANY, SearchExercisesViewModel.ANY);

        assertNull(received.bodyPart());
        assertNull(received.equipment());
    }

    @Test
    void everyBodyPartChoiceMapsBackToItsBodyPartTest() {
        for (BodyPart bodyPart : BodyPart.values()) {
            controller.execute("", BodyPartLabels.toLabel(bodyPart), SearchExercisesViewModel.ANY);

            assertEquals(bodyPart, received.bodyPart());
        }
    }
}
