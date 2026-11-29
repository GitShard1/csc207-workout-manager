package use_case.view_workout_history;

import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import org.junit.jupiter.api.Test;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewWorkoutHistoryInteractorTest {
    private static final User USER = new User(UUID.randomUUID(), "jirat", "Jirat");
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body weight", null, List.of());

    private final FakeUserDataAccessObject userDataAccessObject = new FakeUserDataAccessObject();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private CurrentUserDataAccessInterface currentUserDataAccessObject = () -> Optional.of(USER);

    private void run() {
        new ViewWorkoutHistoryInteractor(userDataAccessObject, currentUserDataAccessObject, presenter).execute();
    }

    private static Workout workout(LocalDate date, String planName, List<LoggedExercise> exercises) {
        return new Workout(UUID.randomUUID(), USER.getUserID(), UUID.randomUUID(), planName, date, exercises);
    }

    @Test
    void listsEveryWorkoutNewestFirstWithItsSetsTest() {
        Workout legDay = workout(LocalDate.of(2026, 11, 27), "Leg day", List.of(
                new LoggedExercise(SQUAT, List.of(new ExerciseSet(100, 5), new ExerciseSet(80, 8)))));
        Workout backDay = workout(LocalDate.of(2026, 11, 20), "Back day", List.of(
                new LoggedExercise(PULL_UP, List.of(new ExerciseSet(0, 10)))));
        userDataAccessObject.workouts = List.of(legDay, backDay);

        run();

        assertEquals(USER.getUserID(), userDataAccessObject.ownerAsked);
        List<ViewWorkoutHistoryOutputData.PastWorkout> listed = presenter.output.getWorkouts();
        assertEquals(2, listed.size());

        // Same order the storage gave (newest first)
        ViewWorkoutHistoryOutputData.PastWorkout first = listed.get(0);
        assertEquals(legDay.getWorkoutID(), first.getWorkoutId());
        assertEquals(LocalDate.of(2026, 11, 27), first.getDate());
        assertEquals("Leg day", first.getPlanName());
        assertEquals("Back day", listed.get(1).getPlanName());

        // Every set comes along, in order
        ViewWorkoutHistoryOutputData.DoneExercise squat = first.getExercises().get(0);
        assertEquals("Squat", squat.getName());
        assertEquals(2, squat.getSets().size());
        assertEquals(100, squat.getSets().get(0).getWeight());
        assertEquals(5, squat.getSets().get(0).getReps());
        assertEquals(80, squat.getSets().get(1).getWeight());
        assertNull(presenter.error);
    }

    @Test
    void noWorkoutsIsStillASuccessTest() {
        run();

        assertTrue(presenter.output.getWorkouts().isEmpty());
        assertNull(presenter.error);
    }

    @Test
    void notLoggedInFailsTest() {
        currentUserDataAccessObject = Optional::empty;

        run();

        assertEquals("You need to be logged in to see your workout history.", presenter.error);
        assertFalse(userDataAccessObject.called);
    }

    @Test
    void storageUnreachableFailsTest() {
        userDataAccessObject.unreachable = true;

        run();

        assertEquals("Couldn't reach your workouts right now. Please try again.", presenter.error);
        assertNull(presenter.output);
    }

    private static class FakeUserDataAccessObject implements ViewWorkoutHistoryUserDataAccessInterface {
        List<Workout> workouts = List.of();
        boolean unreachable;
        boolean called;
        UUID ownerAsked;

        @Override
        public List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException {
            called = true;
            ownerAsked = ownerId;
            if (unreachable) {
                throw new WorkoutStorageUnavailableException("offline", null);
            }

            return workouts;
        }
    }

    private static class RecordingPresenter implements ViewWorkoutHistoryOutputBoundary {
        ViewWorkoutHistoryOutputData output;
        String error;

        @Override
        public void prepareSuccessView(ViewWorkoutHistoryOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
