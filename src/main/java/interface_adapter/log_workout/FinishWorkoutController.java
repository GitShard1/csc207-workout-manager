package interface_adapter.log_workout;

import use_case.finish_workout.FinishWorkoutInputBoundary;
import use_case.finish_workout.FinishWorkoutInputData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FinishWorkoutController {
    private final FinishWorkoutInputBoundary interactor;

    public FinishWorkoutController(FinishWorkoutInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Sends the workout to be saved. {@code weights} and {@code reps} have one list per exercise, with one entry per
     * set row on screen, in order. A row that wasn't ticked has a null weight and reps and isn't sent.
     */
    public void execute(UUID planId, List<String> exerciseIds, List<List<Double>> weights,
                        List<List<Integer>> reps) {
        final ArrayList<FinishWorkoutInputData.ExerciseEntry> exerciseEntries = new ArrayList<>();
        int listSize = 0;

        if (exerciseIds != null) {
            listSize = exerciseIds.size();
        }

        for (int i = 0; i < listSize; i++) {
            final ArrayList<FinishWorkoutInputData.CompletedSet> completedSets = new ArrayList<>();
            final List<Double> exerciseWeights = weights.get(i);
            final List<Integer> exerciseReps = reps.get(i);
            for (int j = 0; j < exerciseWeights.size(); j++) {
                final Double weight = exerciseWeights.get(j);
                if (weight != null) {
                    completedSets.add(new FinishWorkoutInputData.CompletedSet(j + 1, weight, exerciseReps.get(j)));
                }
            }
            exerciseEntries.add(new FinishWorkoutInputData.ExerciseEntry(exerciseIds.get(i), completedSets));
        }

        interactor.execute(new FinishWorkoutInputData(planId, exerciseEntries));
    }
}
