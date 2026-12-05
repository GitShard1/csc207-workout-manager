package interface_adapter.search_exercises;

import entity.BodyPart;
import org.junit.jupiter.api.Test;
import use_case.search_exercises.SearchExercisesOutputData;
import use_case.search_exercises.SearchExercisesOutputData.ExerciseResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchExercisesPresenterTest {
    private final SearchExercisesViewModel viewModel = new SearchExercisesViewModel();
    private final SearchExercisesPresenter presenter = new SearchExercisesPresenter(viewModel);

    @Test
    void successTurnsEachResultIntoARowTest() {
        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of(
                result("0025", "Barbell Bench Press", BodyPart.CHEST),
                result("0043", "Barbell Full Squat", BodyPart.UPPER_LEGS))));

        List<SearchExercisesState.ExerciseRow> rows = viewModel.getState().getRows();
        assertEquals(2, rows.size());
        assertEquals("0025", rows.get(0).getExerciseId());
        assertEquals("Barbell Bench Press", rows.get(0).getName());
        assertEquals("Chest", rows.get(0).getBodyPart());
        assertEquals("Upper Legs", rows.get(1).getBodyPart());
        assertEquals(List.of("Triceps"), rows.get(0).getSecondaryMuscles());
        assertEquals("Compound", rows.get(0).getMechanic());
        assertEquals(List.of("Step one", "Step two"), rows.get(0).getInstructions());
        assertNull(viewModel.getState().getError());
    }

    @Test
    void emptySuccessSaysNothingMatchedWithoutAnErrorTest() {
        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of()));

        assertTrue(viewModel.getState().getRows().isEmpty());
        assertNull(viewModel.getState().getError());
        assertEquals(SearchExercisesPresenter.NO_MATCHES_MESSAGE, viewModel.getState().getNotice());
    }

    @Test
    void newResultsClearTheNoMatchesNoticeTest() {
        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of()));

        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of(
                result("0025", "Barbell Bench Press", BodyPart.CHEST))));

        assertNull(viewModel.getState().getNotice());
    }

    @Test
    void newSearchClearsTheSelectionTest() {
        viewModel.setState(viewModel.getState().withSelectedExerciseId("0025"));

        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of(
                result("0025", "Barbell Bench Press", BodyPart.CHEST))));

        assertNull(viewModel.getState().getSelectedExerciseId());
    }

    @Test
    void failShowsTheErrorAndClearsOldResultsTest() {
        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of(
                result("0025", "Barbell Bench Press", BodyPart.CHEST))));

        presenter.prepareFailView("The exercise library is unavailable. Please try again.");

        assertEquals("The exercise library is unavailable. Please try again.", viewModel.getState().getError());
        assertTrue(viewModel.getState().getRows().isEmpty());
    }

    @Test
    void successNotifiesTheViewOnceTest() {
        int[] count = {0};
        viewModel.addPropertyChangeListener(event -> count[0]++);

        presenter.prepareSuccessView(new SearchExercisesOutputData(List.of()));

        assertEquals(1, count[0]);
    }

    private static ExerciseResult result(String id, String name, BodyPart bodyPart) {
        return new ExerciseResult(id, name, bodyPart, "Pectorals", List.of("Triceps"), "Barbell", "compound",
                List.of("Step one", "Step two"));
    }
}
