package use_case.show_exercise_media;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowExerciseMediaInteractorTest {
    private static final byte[] GIF = {71, 73, 70};

    private final List<String> fetched = new ArrayList<>();
    private final RecordingPresenter presenter = new RecordingPresenter();

    @Test
    void foundAnimationIsShownForThatExercise() {
        new ShowExerciseMediaInteractor(id -> {
            fetched.add(id);
            return GIF;
        }, presenter).execute(new ShowExerciseMediaInputData("0025"));

        assertEquals(List.of("0025"), fetched);
        assertEquals("0025", presenter.output.exerciseId());
        assertArrayEquals(GIF, presenter.output.animation());
        assertNull(presenter.error);
    }

    @Test
    void unavailableAnimationGivesAMessageForThatExercise() {
        new ShowExerciseMediaInteractor(id -> {
            throw new ExerciseMediaUnavailableException("offline", null);
        }, presenter).execute(new ShowExerciseMediaInputData("0025"));

        assertEquals("0025", presenter.errorFor);
        assertEquals(ShowExerciseMediaInteractor.UNAVAILABLE_MESSAGE, presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void blankIdSendsNoRequest() {
        final ShowExerciseMediaInteractor interactor = new ShowExerciseMediaInteractor(id -> {
            fetched.add(id);
            return GIF;
        }, presenter);

        interactor.execute(new ShowExerciseMediaInputData(" "));

        assertTrue(fetched.isEmpty());
        assertEquals(ShowExerciseMediaInteractor.NO_EXERCISE_MESSAGE, presenter.error);
    }

    /** Remembers what the interactor reported. */
    private static final class RecordingPresenter implements ShowExerciseMediaOutputBoundary {
        private ShowExerciseMediaOutputData output;
        private String errorFor;
        private String error;

        @Override
        public void prepareSuccessView(ShowExerciseMediaOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String exerciseId, String errorMessage) {
            errorFor = exerciseId;
            error = errorMessage;
        }
    }
}
