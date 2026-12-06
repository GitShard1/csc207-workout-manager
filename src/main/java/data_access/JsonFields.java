package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reads typed fields out of JSON, and says exactly which field is wrong when one is.
 * Shared by the stored-row converters (ExerciseJson, PlanJson, WorkoutJson) and WorkoutXExerciseParser.
 * Strict on purpose, unlike SupabaseJson, which reads Supabase replies leniently (anything bad reads as null).
 */
final class JsonFields {
    private JsonFields() { }

    static String requiredString(JsonObject json, String property) {
        final String value = optionalString(json, property);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(property + " must be a non-blank string.");
        }

        return value;
    }

    static String optionalString(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || value.isJsonNull()) {
            return null;
        }

        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(property + " must be a string.");
        }

        return value.getAsString();
    }

    static UUID requiredUuid(JsonObject json, String property) {
        try {
            return UUID.fromString(requiredString(json, property));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(property + " must be a UUID.", exception);
        }
    }

    /** A UUID, or null when the field is missing or null. */
    static UUID optionalUuid(JsonObject json, String property) {
        final String value = optionalString(json, property);
        if (value == null) {
            return null;
        }

        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(property + " must be a UUID.", exception);
        }
    }

    static LocalDate requiredDate(JsonObject json, String property) {
        try {
            return LocalDate.parse(requiredString(json, property));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(property + " must be a date like 2026-11-28.", exception);
        }
    }

    static int requiredInt(JsonObject json, String property) {
        final JsonElement value = requiredNumber(json, property);
        try {
            return value.getAsBigDecimal().intValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(property + " must be an integer.", exception);
        }
    }

    static double requiredDouble(JsonObject json, String property) {
        return requiredNumber(json, property).getAsDouble();
    }

    /** A number, or null when the field is missing or null. */
    static Double optionalDouble(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || value.isJsonNull()) {
            return null;
        }

        return requiredDouble(json, property);
    }

    static boolean requiredBoolean(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(property + " must be a boolean.");
        }

        return value.getAsBoolean();
    }

    static JsonArray requiredArray(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || !value.isJsonArray()) {
            throw new IllegalArgumentException(property + " must be an array.");
        }

        return value.getAsJsonArray();
    }

    /** Each element of the array as an object (errors if one isn't). */
    static List<JsonObject> objects(JsonArray array, String what) {
        final List<JsonObject> objects = new ArrayList<>();
        for (JsonElement element : array) {
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("Each " + what + " must be an object.");
            }
            objects.add(element.getAsJsonObject());
        }

        return objects;
    }

    /** A list of strings, or an empty list when the field is missing. */
    static List<String> stringList(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || value.isJsonNull()) {
            return List.of();
        }

        if (!value.isJsonArray()) {
            throw new IllegalArgumentException(property + " must be an array.");
        }

        final List<String> strings = new ArrayList<>();
        for (JsonElement element : value.getAsJsonArray()) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(property + " must contain only strings.");
            }
            strings.add(element.getAsString());
        }

        return strings;
    }

    static JsonArray stringsToJson(List<String> values) {
        final JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }

        return array;
    }

    private static JsonElement requiredNumber(JsonObject json, String property) {
        final JsonElement value = json.get(property);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(property + " must be a number.");
        }

        return value;
    }
}
