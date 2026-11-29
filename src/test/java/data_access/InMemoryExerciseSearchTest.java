package data_access;

import java.util.List;

import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.Test;
import use_case.search_exercises.ExerciseSearchQuery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryExerciseSearchTest {
    private final InMemoryExerciseSearch library = new InMemoryExerciseSearch();

    @Test
    void nameMatchIgnoresLetterCaseAndSpaces() {
        List<String> ids = searchIds("  PUSH-up ", null, null);

        assertEquals(List.of("bw-push-up"), ids);
    }

    @Test
    void nameMatchesPartOfTheName() {
        List<String> ids = searchIds("squat", null, null);

        assertEquals(List.of("0024", "0026"), ids);
    }

    @Test
    void allFiltersMustMatchTogether() {
        List<String> ids = searchIds("bench", BodyPart.CHEST, "Barbell");

        assertEquals(List.of("0025", "0047"), ids);
    }

    @Test
    void equipmentAloneIgnoresLetterCase() {
        List<String> ids = searchIds(null, null, "BODY WEIGHT");

        assertEquals(List.of("bw-push-up", "bw-crunch"), ids);
    }

    @Test
    void noMatchGivesAnEmptyList() {
        List<String> ids = searchIds("bench", BodyPart.WAIST, "Body Weight");

        assertTrue(ids.isEmpty());
    }

    @Test
    void findByIdReturnsTheExercise() {
        Exercise found = library.findById("0025");

        assertEquals("Barbell Bench Press", found.getName());
    }

    @Test
    void findByIdReturnsNullForAnUnknownId() {
        assertNull(library.findById("9999"));
        assertNull(library.findById(null));
    }

    private List<String> searchIds(String name, BodyPart bodyPart, String equipment) {
        return library.search(new ExerciseSearchQuery(name, bodyPart, equipment)).stream()
                .map(Exercise::getExerciseID)
                .toList();
    }
}
