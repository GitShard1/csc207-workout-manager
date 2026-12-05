package use_case.add_exercise_to_plan;

import entity.Exercise;
import entity.PlannedExercise;
import entity.User;
import entity.WorkoutPlan;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.plan_common.ExerciseLookupDataAccessInterface;
import use_case.plan_common.PlanAccessValidator;
import use_case.plan_common.PlanStorageUnavailableException;

import java.util.ArrayList;
import java.util.List;

/**
 * Add Exercise to Plan: puts an exercise found in the library at the end of one of the user's plans, with starting
 * targets the user can change later in the plan editor. The plan's other exercises are kept as they are.
 */
public class AddExerciseToPlanInteractor implements AddExerciseToPlanInputBoundary {
    // The same starting targets as the plan editor's Add exercise
    static final int DEFAULT_SETS = 3;
    static final int DEFAULT_REPS = 10;
    static final String NOT_SIGNED_IN = "No user is logged in.";
    static final String NO_PLAN = "Choose a plan first.";
    static final String NO_EXERCISE = "Pick an exercise first.";
    static final String UNKNOWN_EXERCISE = "That exercise can't be found any more. Search again.";
    static final String PLANS_UNREACHABLE = "Couldn't reach your plans right now. Please try again.";
    static final String NOT_SAVED = "The exercise wasn't added. Please try again.";

    private final AddExerciseToPlanDataAccessInterface plans;
    private final ExerciseLookupDataAccessInterface exerciseLookup;
    private final CurrentUserDataAccessInterface currentUser;
    private final AddExerciseToPlanOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param plans          where plans are read and saved
     * @param exerciseLookup turns the picked exercise's ID back into an exercise
     * @param currentUser    who is signed in
     * @param presenter      where the result goes
     */
    public AddExerciseToPlanInteractor(AddExerciseToPlanDataAccessInterface plans,
                                       ExerciseLookupDataAccessInterface exerciseLookup,
                                       CurrentUserDataAccessInterface currentUser,
                                       AddExerciseToPlanOutputBoundary presenter) {
        this.plans = plans;
        this.exerciseLookup = exerciseLookup;
        this.currentUser = currentUser;
        this.presenter = presenter;
    }

    /**
     * Adds the exercise, or reports why not: signed out, nothing chosen, an exercise the library no longer knows,
     * a plan that isn't the user's (or a starter plan), an exercise already in the plan, or storage failing. Nothing
     * is saved unless every check passes.
     *
     * @param inputData which exercise and which plan
     */
    @Override
    public void execute(AddExerciseToPlanInputData inputData) {
        final User user = currentUser.currentUser().orElse(null);
        if (user == null) {
            presenter.prepareFailView(NOT_SIGNED_IN);
            return;
        }
        if (inputData.planId() == null) {
            presenter.prepareFailView(NO_PLAN);
            return;
        }
        if (inputData.exerciseId() == null || inputData.exerciseId().isBlank()) {
            presenter.prepareFailView(NO_EXERCISE);
            return;
        }
        final Exercise exercise = exerciseLookup.findById(inputData.exerciseId());
        if (exercise == null) {
            presenter.prepareFailView(UNKNOWN_EXERCISE);
            return;
        }

        final WorkoutPlan plan;
        try {
            plan = plans.getById(inputData.planId());
        } catch (PlanStorageUnavailableException e) {
            presenter.prepareFailView(PLANS_UNREACHABLE);
            return;
        }
        final String accessCheck = PlanAccessValidator.checkEditable(user, plan);
        if (!accessCheck.isBlank()) {
            presenter.prepareFailView(accessCheck);
            return;
        }
        if (contains(plan, exercise)) {
            presenter.prepareFailView(exercise.getName() + " is already in " + plan.getName() + ".");
            return;
        }

        final List<PlannedExercise> exercises = new ArrayList<>(plan.getExercises());
        exercises.add(new PlannedExercise(exercise, DEFAULT_SETS, DEFAULT_REPS, null));
        final WorkoutPlan changed = new WorkoutPlan(plan.getWorkoutPlanID(), plan.getName(), plan.getUserOwnerID(),
                exercises, plan.isWorkoutCompleted(), plan.isPreset(), plan.getCopiedFromUserID());
        try {
            plans.update(changed);
        } catch (PlanStorageUnavailableException e) {
            presenter.prepareFailView(NOT_SAVED);
            return;
        }
        presenter.prepareSuccessView(new AddExerciseToPlanOutputData(changed.getWorkoutPlanID(), changed.getName(),
                exercise.getName(), exercises.size()));
    }

    private static boolean contains(WorkoutPlan plan, Exercise exercise) {
        return plan.getExercises().stream()
                .anyMatch(planned -> planned.getExercise().getExerciseID().equals(exercise.getExerciseID()));
    }
}
