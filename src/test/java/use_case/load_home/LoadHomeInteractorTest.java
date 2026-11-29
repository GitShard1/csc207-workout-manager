package use_case.load_home;

import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import org.junit.jupiter.api.Test;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadHomeInteractorTest {
    private static final User USER = new User(UUID.randomUUID(), "jirat", "Jirat");
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());

    private final FakeUserDataAccessObject userDataAccessObject = new FakeUserDataAccessObject();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private CurrentUserDataAccessInterface currentUserDataAccessObject = () -> Optional.of(USER);

    // "Today" for every test unless one changes it
    private LocalDate today = LocalDate.of(2026, 11, 28);

    private void run() {
        Clock clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        new LoadHomeInteractor(userDataAccessObject, currentUserDataAccessObject, presenter, clock).execute();
    }

    /** A workout with one squat set, so its volume is weight x reps. */
    private static Workout workout(LocalDate date, double weight, int reps) {
        List<LoggedExercise> exercises = List.of(new LoggedExercise(SQUAT, List.of(new ExerciseSet(weight, reps))));
        return new Workout(UUID.randomUUID(), USER.getUserID(), UUID.randomUUID(), "Leg day", date, exercises);
    }

    @Test
    void countsThisMonthAndLastMonthSeparatelyTest() {
        userDataAccessObject.workouts = List.of(
                workout(LocalDate.of(2026, 11, 27), 100, 5),
                workout(LocalDate.of(2026, 11, 1), 50, 10),
                workout(LocalDate.of(2026, 10, 31), 80, 5),
                workout(LocalDate.of(2026, 9, 30), 999, 9));

        run();

        assertEquals(USER.getUserID(), userDataAccessObject.ownerAsked);
        LoadHomeOutputData output = presenter.output;
        assertEquals(2, output.getWorkoutsThisMonth());
        assertEquals(1000, output.getVolumeThisMonth());
        assertEquals(1, output.getWorkoutsLastMonth());
        assertEquals(400, output.getVolumeLastMonth());
        assertNull(presenter.error);
    }

    @Test
    void januaryComparesWithDecemberOfLastYearTest() {
        today = LocalDate.of(2027, 1, 5);
        userDataAccessObject.workouts = List.of(
                workout(LocalDate.of(2027, 1, 2), 100, 1),
                workout(LocalDate.of(2026, 12, 30), 60, 1),
                workout(LocalDate.of(2026, 1, 3), 999, 1));

        run();

        assertEquals(1, presenter.output.getWorkoutsThisMonth());
        assertEquals(1, presenter.output.getWorkoutsLastMonth());
        assertEquals(60, presenter.output.getVolumeLastMonth());
    }

    @Test
    void recentWorkoutsAreTheNewestFiveTest() {
        List<Workout> newestFirst = new ArrayList<>();
        for (int day = 20; day >= 14; day--) {
            newestFirst.add(workout(LocalDate.of(2026, 11, day), 100, day));
        }
        userDataAccessObject.workouts = newestFirst;

        run();

        List<LoadHomeOutputData.RecentWorkout> recent = presenter.output.getRecentWorkouts();
        assertEquals(5, recent.size());
        assertEquals(LocalDate.of(2026, 11, 20), recent.get(0).getDate());
        assertEquals("Leg day", recent.get(0).getPlanName());
        assertEquals(1, recent.get(0).getExerciseCount());
        assertEquals(2000, recent.get(0).getVolume());
        assertEquals(LocalDate.of(2026, 11, 16), recent.get(4).getDate());

        // The totals still count all seven, not just the five shown
        assertEquals(7, presenter.output.getWorkoutsThisMonth());
    }

    @Test
    void noWorkoutsIsStillASuccessTest() {
        run();

        assertEquals(0, presenter.output.getWorkoutsThisMonth());
        assertEquals(0, presenter.output.getVolumeThisMonth());
        assertTrue(presenter.output.getRecentWorkouts().isEmpty());
        assertNull(presenter.error);
    }

    @Test
    void notLoggedInFailsTest() {
        currentUserDataAccessObject = Optional::empty;

        run();

        assertEquals("You need to be logged in to see your dashboard.", presenter.error);
        assertFalse(userDataAccessObject.called);
    }

    @Test
    void storageUnreachableFailsTest() {
        userDataAccessObject.unreachable = true;

        run();

        assertEquals("Couldn't load your dashboard right now. Please try again.", presenter.error);
        assertNull(presenter.output);
    }

    private static class FakeUserDataAccessObject implements LoadHomeUserDataAccessInterface {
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

    private static class RecordingPresenter implements LoadHomeOutputBoundary {
        LoadHomeOutputData output;
        String error;

        @Override
        public void prepareSuccessView(LoadHomeOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
