package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.Workout;

import java.util.ArrayList;
import java.util.List;

import static data_access.JsonFields.objects;
import static data_access.JsonFields.requiredArray;
import static data_access.JsonFields.requiredDate;
import static data_access.JsonFields.requiredDouble;
import static data_access.JsonFields.requiredInt;
import static data_access.JsonFields.requiredString;
import static data_access.JsonFields.requiredUuid;

/** Converts workouts to and from rows of the {@code workouts} table. */
final class WorkoutJson {
    private WorkoutJson() { }

    /** The row to insert. owner_id is left out, the database fills it in from the session. */
    static JsonObject toRow(Workout workout) {
        final JsonObject row = new JsonObject();
        row.addProperty("id", workout.getWorkoutID().toString());
        row.addProperty("plan_id", workout.getPlanID().toString());
        row.addProperty("plan_name", workout.getPlanName());
        row.addProperty("performed_on", workout.getDate().toString());

        final JsonArray exercises = new JsonArray();
        for (LoggedExercise logged : workout.getExercises()) {
            final JsonObject exercise = new JsonObject();
            ExerciseJson.writeExercise(logged.getExercise(), exercise);

            final JsonArray sets = new JsonArray();
            for (ExerciseSet set : logged.getCompletedSets()) {
                final JsonObject setJson = new JsonObject();
                setJson.addProperty("weight", set.getWeight());
                setJson.addProperty("reps", set.getReps());
                sets.add(setJson);
            }
            exercise.add("sets", sets);

            exercises.add(exercise);
        }
        row.add("exercises", exercises);

        return row;
    }

    /** Reads a stored row back into a Workout. Throws IllegalArgumentException if the row is broken. */
    static Workout fromRow(JsonObject row) {
        if (row == null) {
            throw new IllegalArgumentException("The workout row is missing.");
        }

        final List<LoggedExercise> logged = new ArrayList<>();
        for (JsonObject exerciseJson : objects(requiredArray(row, "exercises"), "exercise")) {
            final Exercise exercise = ExerciseJson.readExercise(exerciseJson);

            final List<ExerciseSet> sets = new ArrayList<>();
            for (JsonObject setJson : objects(requiredArray(exerciseJson, "sets"), "set")) {
                sets.add(new ExerciseSet(requiredDouble(setJson, "weight"), requiredInt(setJson, "reps")));
            }

            logged.add(new LoggedExercise(exercise, sets));
        }

        return new Workout(requiredUuid(row, "id"), requiredUuid(row, "owner_id"), requiredUuid(row, "plan_id"),
                requiredString(row, "plan_name"), requiredDate(row, "performed_on"), logged);
    }
}
