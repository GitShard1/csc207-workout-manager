package entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkoutHeaviestWeightTest {
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body weight", null, List.of());

    private static Workout workout(LoggedExercise... exercises) {
        return new Workout(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Leg day",
                LocalDate.of(2026, 11, 27), List.of(exercises));
    }

    @Test
    void heaviestOverEveryEntryOfThatExerciseTest() {
        // Squat done twice in the same workout, the heavier entry wins
        Workout workout = workout(new LoggedExercise(SQUAT, List.of(new ExerciseSet(80, 8))),
                new LoggedExercise(PULL_UP, List.of(new ExerciseSet(20, 5))),
                new LoggedExercise(SQUAT, List.of(new ExerciseSet(100, 3))));

        assertEquals(100, workout.getHeaviestWeight("0043"));
    }

    @Test
    void bodyweightAtZeroKgStillCountsTest() {
        assertEquals(0, workout(new LoggedExercise(PULL_UP, List.of(new ExerciseSet(0, 10))))
                .getHeaviestWeight("0652"));
    }

    @Test
    void exerciseNotInTheWorkoutIsMinusOneTest() {
        assertEquals(-1, workout(new LoggedExercise(SQUAT, List.of(new ExerciseSet(100, 5))))
                .getHeaviestWeight("0652"));
    }
}
