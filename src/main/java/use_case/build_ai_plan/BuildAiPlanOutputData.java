package use_case.build_ai_plan;

import java.util.List;

/** An unsaved draft plan, in the order the exercises should be done. {@code weight} is null when there is none. */
public record BuildAiPlanOutputData(String planName, List<ExerciseEntry> exercises) {
    public BuildAiPlanOutputData {
        exercises = List.copyOf(exercises);
    }

    public record ExerciseEntry(String exerciseId, String exerciseName, int sets, int reps, Double weight) {
    }
}
