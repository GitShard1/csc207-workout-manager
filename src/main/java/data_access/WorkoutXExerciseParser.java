package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import entity.BodyPart;
import entity.Exercise;

import static data_access.JsonFields.objects;
import static data_access.JsonFields.optionalString;
import static data_access.JsonFields.requiredArray;
import static data_access.JsonFields.requiredString;
import static data_access.JsonFields.stringList;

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
     * @throws IllegalArgumentException if the text is not JSON of that shape, an exercise lacks its ID, name or
     *                                  body part, or a body part is one {@link BodyPart} doesn't know
     */
    List<Exercise> parse(String json) {
        List<Exercise> exercises = new ArrayList<>();
        for (JsonObject item : objects(requiredArray(root(json), "data"), "exercise")) {
            exercises.add(toExercise(item));
        }
        return exercises;
    }

    private static JsonObject root(String json) {
        final JsonElement root;
        try {
            root = JsonParser.parseString(json);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("WorkoutX response is not JSON", e);
        }
        if (!root.isJsonObject()) {
            throw new IllegalArgumentException("WorkoutX response is not a JSON object");
        }
        return root.getAsJsonObject();
    }

    private static Exercise toExercise(JsonObject item) {
        return new Exercise(requiredString(item, "id"), requiredString(item, "name"),
                optionalString(item, "description"), toBodyPart(requiredString(item, "bodyPart")),
                optionalString(item, "target"), stringList(item, "secondaryMuscles"),
                optionalString(item, "equipment"), optionalString(item, "mechanic"),
                stringList(item, "instructions"));
    }

    /** "Chest" becomes CHEST and "Upper Legs" becomes UPPER_LEGS; an unknown name throws IllegalArgumentException. */
    private static BodyPart toBodyPart(String bodyPart) {
        return BodyPart.valueOf(bodyPart.toUpperCase(Locale.ROOT).replace(' ', '_'));
    }
}
