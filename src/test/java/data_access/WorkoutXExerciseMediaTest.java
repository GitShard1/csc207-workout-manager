package data_access;

import org.junit.jupiter.api.Test;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uses a fake transport, so no request reaches WorkoutX. */
class WorkoutXExerciseMediaTest {
    private static final byte[] GIF = {71, 73, 70, 56, 57, 97};

    private final List<HttpRequest> sent = new ArrayList<>();

    private WorkoutXExerciseMedia answering(int status, byte[] body) {
        return new WorkoutXExerciseMedia("test-key", request -> {
            sent.add(request);
            return new WorkoutXExerciseMedia.Response(status, body);
        });
    }

    @Test
    void downloadsTheGifWithTheKey() throws Exception {
        assertArrayEquals(GIF, answering(200, GIF).fetchAnimation("0025"));

        assertEquals("https://api.workoutxapp.com/v1/gifs/0025.gif", sent.get(0).uri().toString());
        assertEquals("test-key", sent.get(0).headers().firstValue("X-WorkoutX-Key").orElseThrow());
    }

    @Test
    void refusedRequestIsUnavailable() {
        for (int status : new int[] {401, 404, 429}) {
            assertThrows(ExerciseMediaUnavailableException.class,
                    () -> answering(status, new byte[0]).fetchAnimation("0025"));
        }
    }

    @Test
    void idsThatArentWorkoutXIdsSendNoRequest() {
        for (String id : new String[] {null, "", "bw-crunch", "../exercises", "0025?x=1"}) {
            assertThrows(ExerciseMediaUnavailableException.class, () -> answering(200, GIF).fetchAnimation(id));
        }
        assertTrue(sent.isEmpty());
    }

    @Test
    void noNetworkIsUnavailable() {
        final WorkoutXExerciseMedia offline = new WorkoutXExerciseMedia("test-key", request -> {
            throw new IOException("offline");
        });

        assertThrows(ExerciseMediaUnavailableException.class, () -> offline.fetchAnimation("0025"));
    }

    @Test
    void blankKeyIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new WorkoutXExerciseMedia(" "));
    }
}
