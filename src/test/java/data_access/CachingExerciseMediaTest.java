package data_access;

import org.junit.jupiter.api.Test;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CachingExerciseMediaTest {
    private static final byte[] GIF = {71, 73, 70};

    private final List<String> asked = new ArrayList<>();

    @Test
    void repeatedPickAsksOnce() throws Exception {
        final CachingExerciseMedia cache = new CachingExerciseMedia(id -> {
            asked.add(id);
            return GIF;
        });

        cache.fetchAnimation("0025");
        assertArrayEquals(GIF, cache.fetchAnimation("0025"));
        cache.fetchAnimation("0047");

        assertEquals(List.of("0025", "0047"), asked);
    }

    @Test
    void failuresAreNotRemembered() throws Exception {
        final boolean[] online = {false};
        final CachingExerciseMedia cache = new CachingExerciseMedia(id -> {
            asked.add(id);
            if (!online[0]) {
                throw new ExerciseMediaUnavailableException("offline", null);
            }
            return GIF;
        });

        assertThrows(ExerciseMediaUnavailableException.class, () -> cache.fetchAnimation("0025"));
        online[0] = true;
        assertArrayEquals(GIF, cache.fetchAnimation("0025"));

        assertEquals(List.of("0025", "0025"), asked);
    }
}
