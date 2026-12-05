package use_case.add_exercise_to_plan;

import entity.BodyPart;
import entity.Exercise;
import entity.PlannedExercise;
import entity.User;
import entity.WorkoutPlan;
import org.junit.jupiter.api.Test;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.plan_common.ExerciseLookupDataAccessInterface;
import use_case.plan_common.PlanStorageUnavailableException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddExerciseToPlanInteractorTest {
    private static final User USER = new User(UUID.randomUUID(), "hung", "Hung");
    private static final Exercise BENCH_PRESS = new Exercise("0025", "Barbell Bench Press", "A chest press.",
            BodyPart.CHEST, "Pectorals", List.of(), "Barbell", "compound", List.of());
    private static final Exercise SQUAT = new Exercise("0043", "Barbell Squat", "A leg exercise.",
            BodyPart.UPPER_LEGS, "Quads", List.of(), "Barbell", "compound", List.of());

    private final WorkoutPlan pushDay = new WorkoutPlan(UUID.randomUUID(), "Push Day", USER.getUserID(),
            List.of(new PlannedExercise(BENCH_PRESS, 4, 6, 80.0)), false, false, null);
    private final FakePlans plans = new FakePlans();
    private final ExerciseLookupDataAccessInterface lookup =
            id -> Map.of("0025", BENCH_PRESS, "0043", SQUAT).get(id);
    private CurrentUserDataAccessInterface currentUser = () -> Optional.of(USER);
    private final RecordingPresenter presenter = new RecordingPresenter();

    private void add(UUID planId, String exerciseId) {
        new AddExerciseToPlanInteractor(plans, lookup, currentUser, presenter)
                .execute(new AddExerciseToPlanInputData(planId, exerciseId));
    }

    @Test
    void addsTheExerciseAtTheEndWithStartingTargetsAndKeepsTheRest() {
        plans.byId.put(pushDay.getWorkoutPlanID(), pushDay);

        add(pushDay.getWorkoutPlanID(), "0043");

        final List<PlannedExercise> saved = plans.saved.get(0).getExercises();
        assertEquals(2, saved.size());
        assertEquals(4, saved.get(0).getTargetSets());
        assertEquals(80.0, saved.get(0).getTargetWeight());
        assertEquals("0043", saved.get(1).getExercise().getExerciseID());
        assertEquals(AddExerciseToPlanInteractor.DEFAULT_SETS, saved.get(1).getTargetSets());
        assertEquals(AddExerciseToPlanInteractor.DEFAULT_REPS, saved.get(1).getTargetReps());
        assertNull(saved.get(1).getTargetWeight());
        assertEquals("Push Day", plans.saved.get(0).getName());
        assertEquals(new AddExerciseToPlanOutputData(pushDay.getWorkoutPlanID(), "Push Day", "Barbell Squat", 2),
                presenter.output);
    }

    @Test
    void exerciseAlreadyInThePlanIsNotAddedTwice() {
        plans.byId.put(pushDay.getWorkoutPlanID(), pushDay);

        add(pushDay.getWorkoutPlanID(), "0025");

        assertEquals("Barbell Bench Press is already in Push Day.", presenter.error);
        assertTrue(plans.saved.isEmpty());
    }

    @Test
    void someoneElsesPlanOrAStarterPlanIsNotChanged() {
        final WorkoutPlan friends = new WorkoutPlan(UUID.randomUUID(), "Pull Day", UUID.randomUUID(),
                List.of(), false, false, null);
        final WorkoutPlan starter = new WorkoutPlan(UUID.randomUUID(), "Full Body", USER.getUserID(),
                List.of(), false, true, null);
        plans.byId.put(friends.getWorkoutPlanID(), friends);
        plans.byId.put(starter.getWorkoutPlanID(), starter);

        add(friends.getWorkoutPlanID(), "0043");
        assertEquals("You can only edit your own plans.", presenter.error);
        add(starter.getWorkoutPlanID(), "0043");
        assertEquals("Starter plans can't be edited.", presenter.error);
        add(UUID.randomUUID(), "0043");
        assertEquals("Plan not found.", presenter.error);
        assertTrue(plans.saved.isEmpty());
    }

    @Test
    void missingChoicesAndUnknownExercisesAreReported() {
        plans.byId.put(pushDay.getWorkoutPlanID(), pushDay);

        add(null, "0043");
        assertEquals(AddExerciseToPlanInteractor.NO_PLAN, presenter.error);
        add(pushDay.getWorkoutPlanID(), " ");
        assertEquals(AddExerciseToPlanInteractor.NO_EXERCISE, presenter.error);
        add(pushDay.getWorkoutPlanID(), "9999");
        assertEquals(AddExerciseToPlanInteractor.UNKNOWN_EXERCISE, presenter.error);
        currentUser = Optional::empty;
        add(pushDay.getWorkoutPlanID(), "0043");
        assertEquals(AddExerciseToPlanInteractor.NOT_SIGNED_IN, presenter.error);
        assertTrue(plans.saved.isEmpty());
    }

    @Test
    void storageFailuresAreReported() {
        plans.byId.put(pushDay.getWorkoutPlanID(), pushDay);

        plans.failReads = true;
        add(pushDay.getWorkoutPlanID(), "0043");
        assertEquals(AddExerciseToPlanInteractor.PLANS_UNREACHABLE, presenter.error);

        plans.failReads = false;
        plans.failWrites = true;
        add(pushDay.getWorkoutPlanID(), "0043");
        assertEquals(AddExerciseToPlanInteractor.NOT_SAVED, presenter.error);
        assertNull(presenter.output);
    }

    /** Plans kept in a map; can be told to fail reads or writes. */
    private static final class FakePlans implements AddExerciseToPlanDataAccessInterface {
        private final Map<UUID, WorkoutPlan> byId = new HashMap<>();
        private final List<WorkoutPlan> saved = new ArrayList<>();
        private boolean failReads;
        private boolean failWrites;

        @Override
        public WorkoutPlan getById(UUID planId) throws PlanStorageUnavailableException {
            if (failReads) {
                throw new PlanStorageUnavailableException("offline", null);
            }
            return byId.get(planId);
        }

        @Override
        public void update(WorkoutPlan workoutPlan) throws PlanStorageUnavailableException {
            if (failWrites) {
                throw new PlanStorageUnavailableException("offline", null);
            }
            saved.add(workoutPlan);
        }
    }

    /** Remembers the last thing the interactor reported. */
    private static final class RecordingPresenter implements AddExerciseToPlanOutputBoundary {
        private AddExerciseToPlanOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(AddExerciseToPlanOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
