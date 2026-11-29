package app;

import data_access.CachingExerciseSearch;
import data_access.InMemoryExerciseSearch;
import data_access.WorkoutXExerciseSearch;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class ExerciseLibraryTest {
    @Test
    void withoutAKeyTheBuiltInExercisesServeSearchAndLookup() {
        for (String missing : new String[] {null, "", "   "}) {
            final WorkoutManagerApp.ExerciseLibrary library =
                    WorkoutManagerApp.ExerciseLibrary.fromEnvironment(missing);
            assertInstanceOf(InMemoryExerciseSearch.class, library.search());
            assertSame(library.search(), library.lookup());
        }
    }

    @Test
    void withAKeySearchesGoThroughTheCacheAndLookupsReachWorkoutX() {
        final WorkoutManagerApp.ExerciseLibrary library = WorkoutManagerApp.ExerciseLibrary.fromEnvironment("key");
        assertInstanceOf(CachingExerciseSearch.class, library.search());
        assertInstanceOf(WorkoutXExerciseSearch.class, library.lookup());
    }
}
