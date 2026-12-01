package app;

import data_access.CachingExerciseMedia;
import data_access.CachingExerciseSearch;
import data_access.InMemoryExerciseSearch;
import org.junit.jupiter.api.Test;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExerciseLibraryTest {
    // Run is curated but not built in; the crunch is built in but not curated
    private static final String CURATED_ONLY = "0685";
    private static final String BUILT_IN_ONLY = "bw-crunch";

    @Test
    void withoutAKeyTheBuiltInExercisesServeSearchAndLookupAfterTheCuratedOnes() {
        for (String missing : new String[] {null, "", "   "}) {
            final WorkoutManagerApp.ExerciseLibrary library =
                    WorkoutManagerApp.ExerciseLibrary.fromEnvironment(missing);
            assertInstanceOf(InMemoryExerciseSearch.class, library.search());
            assertSame(library.curated().findById(CURATED_ONLY), library.lookup().findById(CURATED_ONLY));
            assertEquals("Crunch", library.lookup().findById(BUILT_IN_ONLY).getName());
            assertNull(library.lookup().findById("unknown"));
            assertThrows(ExerciseMediaUnavailableException.class, () -> library.media().fetchAnimation("0025"));
        }
    }

    @Test
    void withAKeySearchesGoThroughTheCacheAndCuratedExercisesNeedNoRequest() {
        final WorkoutManagerApp.ExerciseLibrary library = WorkoutManagerApp.ExerciseLibrary.fromEnvironment("key");
        assertInstanceOf(CachingExerciseSearch.class, library.search());
        assertInstanceOf(CachingExerciseMedia.class, library.media());
        assertSame(library.curated().findById(CURATED_ONLY), library.lookup().findById(CURATED_ONLY));
        assertNull(library.lookup().findById(BUILT_IN_ONLY));
    }
}
