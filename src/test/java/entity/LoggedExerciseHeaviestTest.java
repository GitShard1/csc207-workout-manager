package entity;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoggedExerciseHeaviestTest {
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());

    @Test
    void heaviestSetWinsNotTheLastOneTest() {
        LoggedExercise squat = new LoggedExercise(SQUAT,
                List.of(new ExerciseSet(80, 8), new ExerciseSet(100, 5), new ExerciseSet(60, 10)));

        assertEquals(100, squat.getHeaviestWeight());
    }

    @Test
    void bodyweightAtZeroKgIsStillASetTest() {
        assertEquals(0, new LoggedExercise(SQUAT, List.of(new ExerciseSet(0, 12))).getHeaviestWeight());
    }

    @Test
    void noSetsIsMinusOneTest() {
        assertEquals(-1, new LoggedExercise(SQUAT, List.of()).getHeaviestWeight());
    }
}
