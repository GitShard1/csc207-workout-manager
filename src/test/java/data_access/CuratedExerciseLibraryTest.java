package data_access;

import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuratedExerciseLibraryTest {
    private final CuratedExerciseLibrary library = CuratedExerciseLibrary.bundled();
    private final List<Exercise> exercises = library.curatedExercises();

    @Test
    void theBundledSetHasBetweenTwentyAndThirtyUniqueExercises() {
        final Set<String> ids = new HashSet<>();
        exercises.forEach(exercise -> ids.add(exercise.getExerciseID()));

        assertTrue(exercises.size() >= 20 && exercises.size() <= 30, "size was " + exercises.size());
        assertEquals(exercises.size(), ids.size());
    }

    @Test
    void everyBodyPartAndTheCommonEquipmentAreCovered() {
        final Set<BodyPart> bodyParts = EnumSet.noneOf(BodyPart.class);
        final Set<String> equipment = new HashSet<>();
        for (Exercise exercise : exercises) {
            bodyParts.add(exercise.getBodyPart());
            equipment.add(exercise.getEquipment());
        }

        assertEquals(EnumSet.allOf(BodyPart.class), bodyParts);
        assertTrue(equipment.containsAll(Set.of("Body Weight", "Dumbbell", "Barbell", "Cable", "Leverage Machine")),
                "equipment was " + equipment);
    }

    @Test
    void everyExerciseKeepsItsFullWorkoutXMetadata() {
        for (Exercise exercise : exercises) {
            final String id = exercise.getExerciseID();
            assertFalse(exercise.getInstructions().isEmpty(), id + " has no instructions");
            assertFalse(exercise.getDescription() == null || exercise.getDescription().isBlank(), id);
            assertFalse(exercise.getTarget() == null || exercise.getTarget().isBlank(), id);
            assertFalse(exercise.getMechanic() == null || exercise.getMechanic().isBlank(), id);
        }
    }

    @Test
    void findByIdReturnsTheCuratedExerciseOrNull() {
        final Exercise benchPress = library.findById("0025");

        assertEquals("Barbell Bench Press", benchPress.getName());
        assertSame(benchPress, exercises.get(0));
        assertNull(library.findById("0047"));
        assertNull(library.findById(null));
    }
}
