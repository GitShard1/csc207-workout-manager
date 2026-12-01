package use_case.build_ai_plan;

import entity.Exercise;

import java.util.List;

/** The fixed set of exercises an AI-built plan may use. */
public interface CuratedExercisesDataAccessInterface {
    List<Exercise> curatedExercises();
}
