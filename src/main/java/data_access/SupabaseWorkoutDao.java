package data_access;

import com.google.gson.JsonElement;
import entity.Workout;
import use_case.finish_workout.FinishWorkoutDataAccessInterface;
import use_case.load_home.LoadHomeWorkoutHistoryDataAccessInterface;
import use_case.start_workout.StartWorkoutHistoryDataAccessInterface;
import use_case.view_exercise_progress.ExerciseProgressHistoryDataAccessInterface;
import use_case.view_workout_history.ViewWorkoutHistoryUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static data_access.SupabaseJson.object;
import static data_access.SupabaseJson.parse;

/**
 * Stores finished workouts in the {@code workouts} table, one row per workout with its exercises and sets copied in.
 * Used by Log Workout: Finish Workout saves and reads history, Start Workout reads history.
 * Dashboard, Workout History, and Progress History read the same saved workouts.
 */
public final class SupabaseWorkoutDao implements FinishWorkoutDataAccessInterface,
        StartWorkoutHistoryDataAccessInterface, LoadHomeWorkoutHistoryDataAccessInterface,
        ViewWorkoutHistoryUserDataAccessInterface, ExerciseProgressHistoryDataAccessInterface {
    private static final String COLUMNS = "id,owner_id,plan_id,plan_name,performed_on,exercises";

    // Newest first: by day, then by when it was saved (two workouts on the same day)
    private static final String NEWEST_FIRST = "&order=performed_on.desc,created_at.desc";

    private final SupabaseClient client;
    private final InMemorySessionStore session;

    public SupabaseWorkoutDao(SupabaseClient client, InMemorySessionStore session) {
        this.client = client;
        this.session = session;
    }

    @Override
    public List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException {
        final String token = session.accessTokenFor(ownerId).orElseThrow(SupabaseWorkoutDao::noSession);
        final String path = "/rest/v1/workouts?select=" + COLUMNS + "&owner_id=eq." + ownerId + NEWEST_FIRST;
        final HttpResponse<String> response = send(() -> client.get(path, token));
        final JsonElement rows = parse(response.body());
        if (response.statusCode() != 200 || rows == null || !rows.isJsonArray()) {
            throw new WorkoutStorageUnavailableException("The workouts could not be loaded.", null);
        }

        final List<Workout> workouts = new ArrayList<>();
        try {
            for (JsonElement row : rows.getAsJsonArray()) {
                workouts.add(WorkoutJson.fromRow(object(row)));
            }
        } catch (IllegalArgumentException exception) {
            throw new WorkoutStorageUnavailableException("A stored workout could not be read.", exception);
        }

        return workouts;
    }

    @Override
    public void save(Workout workout) throws WorkoutStorageUnavailableException {
        final String token = session.accessTokenFor(workout.getUserOwnerID())
                .orElseThrow(SupabaseWorkoutDao::noSession);
        final HttpResponse<String> response =
                send(() -> client.post("/rest/v1/workouts", WorkoutJson.toRow(workout), token));
        if (response.statusCode() != 201) {
            throw new WorkoutStorageUnavailableException("The workout could not be saved.", null);
        }
    }

    // Network problems become the use case's own exception, so it never sees HTTP types
    private static HttpResponse<String> send(SupabaseRequests.Request request)
            throws WorkoutStorageUnavailableException {
        return SupabaseRequests.send(request,
                cause -> new WorkoutStorageUnavailableException("Workouts could not be reached.", cause));
    }

    private static WorkoutStorageUnavailableException noSession() {
        return new WorkoutStorageUnavailableException("No signed-in session.", null);
    }
}
