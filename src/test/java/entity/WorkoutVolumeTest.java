package entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkoutVolumeTest {
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body weight", null, List.of());

    private static Workout workout(List<LoggedExercise> exercises) {
        return new Workout(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Leg day",
                LocalDate.of(2026, 11, 28), exercises);
    }

    @Test
    void addsUpWeightTimesRepsOverEverySetTest() {
        Workout workout = workout(List.of(
                new LoggedExercise(SQUAT, List.of(new ExerciseSet(100, 5), new ExerciseSet(80, 8))),
                new LoggedExercise(PULL_UP, List.of(new ExerciseSet(10, 6)))));

        // 100 x 5 + 80 x 8 + 10 x 6
        assertEquals(1200, workout.getVolume());
    }

    @Test
    void noSetsIsZeroTest() {
        assertEquals(0, workout(List.of()).getVolume());
        assertEquals(0, workout(List.of(new LoggedExercise(SQUAT, List.of()))).getVolume());
    }
}
