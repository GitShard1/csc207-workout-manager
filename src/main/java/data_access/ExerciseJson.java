package data_access;

import com.google.gson.JsonObject;
import entity.BodyPart;
import entity.Exercise;

import static data_access.JsonFields.optionalString;
import static data_access.JsonFields.requiredString;
import static data_access.JsonFields.stringList;
import static data_access.JsonFields.stringsToJson;

/**
 * Converts one Exercise to and from the JSON stored inside a row (a plan's or a workout's exercises).
 * Stored rows keep a full copy of each exercise, so loading them never needs the exercise library.
 * Same fields as PlanJson writes, so the two stay readable by each other.
 */
final class ExerciseJson {
    private ExerciseJson() { }

    /** Writes the exercise's fields into json (which may already hold other fields, like a plan's sets). */
    static void writeExercise(Exercise exercise, JsonObject json) {
        json.addProperty("exercise_id", exercise.getExerciseID());
        json.addProperty("name", exercise.getName());
        json.addProperty("description", exercise.getDescription());
        json.addProperty("body_part", exercise.getBodyPart().name());
        json.addProperty("target", exercise.getTarget());
        json.add("secondary_muscles", stringsToJson(exercise.getSecondaryMuscles()));
        json.addProperty("equipment", exercise.getEquipment());
        json.addProperty("mechanic", exercise.getMechanic());
        json.add("instructions", stringsToJson(exercise.getInstructions()));
    }

    static Exercise readExercise(JsonObject json) {
        final BodyPart bodyPart;
        try {
            bodyPart = BodyPart.valueOf(requiredString(json, "body_part"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("body_part is not a known body part.", exception);
        }

        return new Exercise(requiredString(json, "exercise_id"), requiredString(json, "name"),
                optionalString(json, "description"), bodyPart, optionalString(json, "target"),
                stringList(json, "secondary_muscles"), optionalString(json, "equipment"),
                optionalString(json, "mechanic"), stringList(json, "instructions"));
    }
}
