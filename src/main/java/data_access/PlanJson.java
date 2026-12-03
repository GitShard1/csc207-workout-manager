package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import entity.PlannedExercise;
import entity.WorkoutPlan;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static data_access.JsonFields.objects;
import static data_access.JsonFields.optionalDouble;
import static data_access.JsonFields.optionalUuid;
import static data_access.JsonFields.requiredArray;
import static data_access.JsonFields.requiredBoolean;
import static data_access.JsonFields.requiredInt;
import static data_access.JsonFields.requiredString;
import static data_access.JsonFields.requiredUuid;

/** Converts plans to and from the JSON stored in the {@code workout_plans} table. */
final class PlanJson {
    private PlanJson() { }

    static JsonArray exercisesToJson(List<PlannedExercise> plannedExercises) {
        final JsonArray exercises = new JsonArray();
        for (PlannedExercise plannedExercise : plannedExercises) {
            final JsonObject json = new JsonObject();
            ExerciseJson.writeExercise(plannedExercise.getExercise(), json);
            json.addProperty("sets", plannedExercise.getTargetSets());
            json.addProperty("reps", plannedExercise.getTargetReps());
            json.addProperty("weight", plannedExercise.getTargetWeight());
            exercises.add(json);
        }
        return exercises;
    }

    static WorkoutPlan planFromRow(JsonObject row) {
        if (row == null) {
            throw new IllegalArgumentException("The plan row is missing.");
        }
        final UUID id = requiredUuid(row, "id");
        final UUID ownerId = requiredUuid(row, "owner_id");
        final String name = requiredString(row, "name");
        final boolean workoutCompleted = requiredBoolean(row, "workout_completed");
        final boolean isPreset = requiredBoolean(row, "is_preset");
        final UUID copiedFromUserId = optionalUuid(row, "copied_from_user_id");

        final List<PlannedExercise> plannedExercises = new ArrayList<>();
        for (JsonObject json : objects(requiredArray(row, "exercises"), "exercise")) {
            plannedExercises.add(new PlannedExercise(ExerciseJson.readExercise(json), requiredInt(json, "sets"),
                    requiredInt(json, "reps"), optionalDouble(json, "weight")));
        }
        return new WorkoutPlan(id, name, ownerId, plannedExercises, workoutCompleted, isPreset, copiedFromUserId);
    }
}
