package use_case.build_ai_plan;

import entity.Exercise;
import use_case.plan_common.PlanInputValidator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a draft plan from the user's goals with the plan generator. The draft is checked against the curated
 * exercises and the plan rules, but never saved: the user reviews it in the plan editor and saves it from there.
 */
public class BuildAiPlanInteractor implements BuildAiPlanInputBoundary {
    static final String UNAVAILABLE = "The AI helper isn't set up on this computer. "
            + "You can still build a plan by hand with New plan.";
    static final String NO_GOALS = "Describe your goals so the AI helper knows what to build.";
    static final String UNREACHABLE = "Couldn't get a plan from OpenAI. Check your connection and try again.";
    static final String NOT_ABOUT_TRAINING = "That doesn't look like a fitness goal. Describe what you want to "
            + "improve, how often you train, what equipment you have and how experienced you are.";
    static final String UNUSABLE = "The AI helper couldn't build a usable plan from that. Please try again.";

    private final PlanGeneratorDataAccessInterface generator;
    private final CuratedExercisesDataAccessInterface curatedExercises;
    private final BuildAiPlanOutputBoundary presenter;

    public BuildAiPlanInteractor(PlanGeneratorDataAccessInterface generator,
                                 CuratedExercisesDataAccessInterface curatedExercises,
                                 BuildAiPlanOutputBoundary presenter) {
        this.generator = generator;
        this.curatedExercises = curatedExercises;
        this.presenter = presenter;
    }

    @Override
    public void execute(BuildAiPlanInputData inputData) {
        if (!generator.isAvailable()) {
            presenter.prepareFailView(UNAVAILABLE);
            return;
        }

        final String goals = inputData.goals();
        if (goals == null || goals.isBlank()) {
            presenter.prepareFailView(NO_GOALS);
            return;
        }
        final int length = goals.codePointCount(0, goals.length());
        if (length > AiPlanLimits.MAX_GOALS_LENGTH) {
            presenter.prepareFailView("Keep your description to " + AiPlanLimits.MAX_GOALS_LENGTH
                    + " characters or fewer. It's " + length + " now.");
            return;
        }

        final List<Exercise> exercises = curatedExercises.curatedExercises();
        final GeneratedPlan plan;
        try {
            plan = generator.generate(goals, exercises);
        }
        catch (PlanGenerationException exception) {
            presenter.prepareFailView(switch (exception.getReason()) {
                case UNREACHABLE -> UNREACHABLE;
                case NOT_ABOUT_TRAINING -> NOT_ABOUT_TRAINING;
                case UNREADABLE -> UNUSABLE;
            });
            return;
        }

        final Map<String, Exercise> exercisesById = new HashMap<>();
        for (Exercise exercise : exercises) {
            exercisesById.put(exercise.getExerciseID(), exercise);
        }
        if (!isUsable(plan, exercisesById)) {
            presenter.prepareFailView(UNUSABLE);
            return;
        }

        final List<BuildAiPlanOutputData.ExerciseEntry> draft = new ArrayList<>();
        for (GeneratedPlan.Entry entry : plan.exercises()) {
            draft.add(new BuildAiPlanOutputData.ExerciseEntry(entry.exerciseId(),
                    exercisesById.get(entry.exerciseId()).getName(), entry.sets(), entry.reps(), entry.weight()));
        }
        presenter.prepareSuccessView(new BuildAiPlanOutputData(plan.name().strip(), draft));
    }

    /**
     * A plan is usable when Create Plan would accept it and it stays within the AI limits: only curated exercises,
     * each at most once, and targets no higher than the limits allow.
     */
    private static boolean isUsable(GeneratedPlan plan, Map<String, Exercise> exercisesById) {
        final String name = plan.name() == null ? null : plan.name().strip();
        if (!PlanInputValidator.checkInput(name, plan.exercises()).isBlank()
                || plan.exercises().size() > AiPlanLimits.MAX_EXERCISES) {
            return false;
        }

        final Set<String> seen = new HashSet<>();
        for (GeneratedPlan.Entry entry : plan.exercises()) {
            final boolean withinLimits = entry.sets() <= AiPlanLimits.MAX_SETS
                    && entry.reps() <= AiPlanLimits.MAX_REPS
                    && (entry.weight() == null || entry.weight() <= AiPlanLimits.MAX_WEIGHT_KG);
            if (!exercisesById.containsKey(entry.exerciseId()) || !seen.add(entry.exerciseId()) || !withinLimits) {
                return false;
            }
        }
        return true;
    }
}
