package data_access;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkoutXExerciseParserTest {
    private final WorkoutXExerciseParser parser = new WorkoutXExerciseParser();

    @Test
    void readsEveryFieldOfARealResponse() throws IOException {
        List<Exercise> exercises = parser.parse(fixture("search-chest-barbell-press.json"));

        assertEquals(9, exercises.size());
        Exercise first = exercises.get(0);
        assertEquals("0025", first.getExerciseID());
        assertEquals("Barbell Bench Press", first.getName());
        assertEquals(BodyPart.CHEST, first.getBodyPart());
        assertEquals("Pectorals", first.getTarget());
        assertEquals(List.of("Triceps", "Shoulders"), first.getSecondaryMuscles());
        assertEquals("Barbell", first.getEquipment());
        assertEquals("compound", first.getMechanic());
        assertEquals(7, first.getInstructions().size());
    }

    @Test
    void turnsTwoWordBodyPartsIntoTheEnum() throws IOException {
        List<Exercise> exercises = parser.parse(fixture("search-name-bench.json"));

        assertEquals(BodyPart.UPPER_LEGS, exercises.get(0).getBodyPart());
    }

    @Test
    void emptyDataGivesAnEmptyList() throws IOException {
        assertTrue(parser.parse(fixture("search-no-results.json")).isEmpty());
    }

    @Test
    void missingOptionalFieldsBecomeNullOrEmpty() {
        Exercise exercise = parser.parse("{\"data\": [{\"id\": \"1\", \"name\": \"Crunch\", \"bodyPart\": \"Waist\"}]}")
                .get(0);

        assertNull(exercise.getTarget());
        assertTrue(exercise.getInstructions().isEmpty());
    }

    @Test
    void errorResponseIsRejected() throws IOException {
        String json = fixture("error-401-missing-key.json");

        assertThrows(IllegalArgumentException.class, () -> parser.parse(json));
    }

    @Test
    void textThatIsNotJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("<html>Service down</html>"));
    }

    @Test
    void unknownBodyPartIsRejected() {
        String json = "{\"data\": [{\"id\": \"1\", \"name\": \"Wag\", \"bodyPart\": \"Tail\"}]}";

        assertThrows(IllegalArgumentException.class, () -> parser.parse(json));
    }

    private static String fixture(String fileName) throws IOException {
        try (InputStream in = WorkoutXExerciseParserTest.class.getResourceAsStream("/workoutx/" + fileName)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
