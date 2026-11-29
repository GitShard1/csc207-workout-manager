package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import entity.BodyPart;
import entity.Exercise;

/**
 * Turns a WorkoutX exercise-list response into {@link Exercise} objects. It only reads JSON text:
 * sending the request is someone else's job, so the same parser works on a live response and on a saved test file.
 */
final class WorkoutXExerciseParser {

    /**
     * Reads every exercise in the response's {@code data} array.
     *
     * <p>Only {@code id}, {@code name} and {@code bodyPart} are required. A missing text field becomes {@code null},
     * and a missing list becomes an empty list, because WorkoutX leaves some fields out of some exercises.
     *
     * @param json the response body, shaped like {@code {"total": 9, "count": 9, "data": [ ... ]}}
     * @return the exercises, in the order WorkoutX sent them; empty if {@code data} is empty
     * @throws IllegalArgumentException if the text is not that shape, an exercise lacks its ID, name or body part,
     *                                  or a body part is one {@link BodyPart} doesn't know
     */
    List<Exercise> parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray data = root.getAsJsonArray("data");
        if (data == null) {
            throw new IllegalArgumentException("WorkoutX response has no \"data\" array");
        }

        List<Exercise> exercises = new ArrayList<>();
        for (JsonElement element : data) {
            exercises.add(toExercise(element.getAsJsonObject()));
        }
        return exercises;
    }

    private Exercise toExercise(JsonObject item) {
        String exerciseID = requiredString(item, "id");
        String exerciseName = requiredString(item, "name");
        BodyPart bodyPart = toBodyPart(requiredString(item, "bodyPart"));
        String description = optionalString(item, "description");
        String target = optionalString(item, "target");
        String equipment = optionalString(item, "equipment");
        String mechanic = optionalString(item, "mechanic");
        List<String> secondaryMuscles = toStringList(item.getAsJsonArray("secondaryMuscles"));
        List<String> instructions = toStringList(item.getAsJsonArray("instructions"));

        return new Exercise(exerciseID, exerciseName, description, bodyPart, target,
                secondaryMuscles, equipment, mechanic, instructions);
    }

    private static String requiredString(JsonObject item, String field) {
        String value = optionalString(item, field);
        if (value == null) {
            throw new IllegalArgumentException("WorkoutX exercise is missing \"" + field + "\"");
        }
        return value;
    }

    private static String optionalString(JsonObject item, String field) {
        JsonElement value = item.get(field);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        return value.getAsString();
    }

    /** "Chest" becomes CHEST and "Upper Legs" becomes UPPER_LEGS; an unknown name throws IllegalArgumentException. */
    private static BodyPart toBodyPart(String bodyPart) {
        return BodyPart.valueOf(bodyPart.toUpperCase(Locale.ROOT).replace(' ', '_'));
    }

    private static List<String> toStringList(JsonArray array) {
        List<String> strings = new ArrayList<>();
        if (array == null) {
            return strings;
        }
        for (JsonElement element : array) {
            strings.add(element.getAsString());
        }
        return strings;
    }
}
