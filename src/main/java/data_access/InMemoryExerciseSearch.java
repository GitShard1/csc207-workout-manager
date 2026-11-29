package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import entity.BodyPart;
import entity.Exercise;
import use_case.plan_common.ExerciseLookupDataAccessInterface;
import use_case.search_exercises.ExerciseSearchDataAccessInterface;
import use_case.search_exercises.ExerciseSearchQuery;

/**
 * A small exercise library kept in memory, with no network access. The app uses it when no WorkoutX API key is set,
 * so the Exercise Library screen still works offline and costs no API requests. It also lets the plan use cases
 * turn a chosen exercise ID back into an {@link Exercise}.
 *
 * <p>The barbell exercises copy their IDs and muscles from real WorkoutX data; the two body-weight ones are
 * made up here (their IDs start with "bw-"), so they have no WorkoutX picture or animation.
 */
public class InMemoryExerciseSearch implements ExerciseSearchDataAccessInterface, ExerciseLookupDataAccessInterface {

    private static final List<Exercise> EXERCISES = List.of(
            exercise("0025", "Barbell Bench Press", BodyPart.CHEST, "Pectorals",
                    List.of("Triceps", "Shoulders"), "Barbell", "compound"),
            exercise("0047", "Barbell Incline Bench Press", BodyPart.CHEST, "Pectorals",
                    List.of("Shoulders", "Triceps"), "Barbell", "compound"),
            exercise("0030", "Barbell Close-grip Bench Press", BodyPart.UPPER_ARMS, "Triceps",
                    List.of("Chest", "Shoulders"), "Barbell", "compound"),
            exercise("0024", "Barbell Bench Front Squat", BodyPart.UPPER_LEGS, "Quads",
                    List.of("Hamstrings", "Glutes", "Calves"), "Barbell", "compound"),
            exercise("0026", "Barbell Bench Squat", BodyPart.UPPER_LEGS, "Quads",
                    List.of("Glutes", "Hamstrings", "Calves"), "Barbell", "compound"),
            exercise("0083", "Barbell Rollerout From Bench", BodyPart.WAIST, "Abs",
                    List.of("Shoulders", "Triceps"), "Barbell", "isolation"),
            exercise("bw-push-up", "Push-up", BodyPart.CHEST, "Pectorals",
                    List.of("Triceps", "Shoulders"), "Body Weight", "compound"),
            exercise("bw-crunch", "Crunch", BodyPart.WAIST, "Abs",
                    List.of(), "Body Weight", "isolation")
    );

    /**
     * Finds the built-in exercises that match every part of the query. Name matching is "contains", and name and
     * equipment ignore letter case; a part the query leaves out ({@code null}) matches everything.
     *
     * <p>It never throws {@code ExerciseLibraryUnavailableException}: the data is always here.
     *
     * @param query what to search for
     * @return the matching exercises, in the order they are listed; empty if none match
     */
    @Override
    public List<Exercise> search(ExerciseSearchQuery query) {
        List<Exercise> matches = new ArrayList<>();
        for (Exercise exercise : EXERCISES) {
            if (matchesName(exercise, query.name())
                    && matchesBodyPart(exercise, query.bodyPart())
                    && matchesEquipment(exercise, query.equipment())) {
                matches.add(exercise);
            }
        }
        return matches;
    }

    /**
     * Finds the built-in exercise with this ID.
     *
     * @param exerciseId the exercise's ID, such as "0025"; letter case matters
     * @return the exercise, or {@code null} if none has this ID (including a {@code null} ID)
     */
    @Override
    public Exercise findById(String exerciseId) {
        for (Exercise exercise : EXERCISES) {
            if (exercise.getExerciseID().equals(exerciseId)) {
                return exercise;
            }
        }
        return null;
    }

    private static Exercise exercise(String id, String name, BodyPart bodyPart, String target,
                                     List<String> secondaryMuscles, String equipment, String mechanic) {
        String description = name + " works the " + target.toLowerCase(Locale.ROOT) + ".";
        return new Exercise(id, name, description, bodyPart, target, secondaryMuscles, equipment, mechanic,
                List.of());
    }

    // ExerciseSearchQuery has already stripped and lower-cased the query's text, so only the exercise's side
    // needs lower-casing.
    private static boolean matchesName(Exercise exercise, String name) {
        return name == null || exercise.getName().toLowerCase(Locale.ROOT).contains(name);
    }

    private static boolean matchesBodyPart(Exercise exercise, BodyPart bodyPart) {
        return bodyPart == null || exercise.getBodyPart() == bodyPart;
    }

    private static boolean matchesEquipment(Exercise exercise, String equipment) {
        return equipment == null || equipment.equalsIgnoreCase(exercise.getEquipment());
    }
}
