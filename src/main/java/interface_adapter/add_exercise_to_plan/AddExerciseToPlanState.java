package interface_adapter.add_exercise_to_plan;

/**
 * What the Add to plan row shows under its button.
 *
 * @param message what happened, or {@code null} before anything was added
 * @param added   whether the exercise was added; {@code false} for an error
 */
public record AddExerciseToPlanState(String message, boolean added) {

    /**
     * Nothing added yet.
     *
     * @return an empty state
     */
    public static AddExerciseToPlanState empty() {
        return new AddExerciseToPlanState(null, false);
    }
}
