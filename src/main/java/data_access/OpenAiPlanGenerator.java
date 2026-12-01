package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import entity.Exercise;
import use_case.build_ai_plan.AiPlanLimits;
import use_case.build_ai_plan.GeneratedPlan;
import use_case.build_ai_plan.PlanGenerationException;
import use_case.build_ai_plan.PlanGeneratorDataAccessInterface;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static data_access.JsonFields.objects;
import static data_access.JsonFields.optionalString;
import static data_access.JsonFields.requiredArray;
import static data_access.JsonFields.requiredDouble;
import static data_access.JsonFields.requiredInt;
import static data_access.JsonFields.requiredString;
import static use_case.build_ai_plan.PlanGenerationException.Reason.NOT_ABOUT_TRAINING;
import static use_case.build_ai_plan.PlanGenerationException.Reason.UNREACHABLE;
import static use_case.build_ai_plan.PlanGenerationException.Reason.UNREADABLE;

/**
 * Builds plans with the OpenAI Responses API. Structured Outputs holds the answer to a JSON schema whose exercise
 * IDs are an enum of the given exercises and whose targets are bounded by {@link AiPlanLimits}, so the model can
 * only pick exercises the app has. Requests are sent with {@code store: false} and carry only the user's goals
 * and the exercise list.
 */
public final class OpenAiPlanGenerator implements PlanGeneratorDataAccessInterface {
    static final String MODEL = "gpt-6-luna";
    static final String RESPONSES_PATH = "/v1/responses";
    static final String SCHEMA_NAME = "workout_plan";
    private static final URI OPENAI_ORIGIN = URI.create("https://api.openai.com");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    // Reasoning models can take a while on the first request with a new schema
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
    private static final int MAX_OUTPUT_TOKENS = 4000;
    private static final int HTTP_OK = 200;

    private final URI origin;
    private final String apiKey;
    private final HttpClient http;
    private final Duration requestTimeout;

    /**
     * Creates a generator that talks to OpenAI.
     *
     * @param apiKey the OpenAI API key from the environment; {@code null} or blank leaves the generator unavailable
     */
    public OpenAiPlanGenerator(String apiKey) {
        this(OPENAI_ORIGIN, apiKey, CONNECT_TIMEOUT, REQUEST_TIMEOUT);
    }

    /** Creates a generator that sends its requests to {@code origin}. Tests point it at a loopback server. */
    OpenAiPlanGenerator(URI origin, String apiKey, Duration connectTimeout, Duration requestTimeout) {
        this.origin = origin;
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.requestTimeout = requestTimeout;
        this.http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public boolean isAvailable() {
        return !apiKey.isEmpty();
    }

    @Override
    public GeneratedPlan generate(String goals, List<Exercise> exercises) throws PlanGenerationException {
        if (!isAvailable()) {
            throw new PlanGenerationException(UNREACHABLE, "No OpenAI API key is set.", null);
        }

        final HttpResponse<String> response = send(HttpRequest.newBuilder(origin.resolve(RESPONSES_PATH))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody(goals, exercises).toString()))
                .build());
        if (response.statusCode() != HTTP_OK) {
            throw new PlanGenerationException(UNREACHABLE, "OpenAI answered HTTP " + response.statusCode(), null);
        }

        try {
            return readResponse(JsonParser.parseString(response.body()).getAsJsonObject());
        } catch (JsonParseException | IllegalArgumentException | IllegalStateException exception) {
            throw new PlanGenerationException(UNREADABLE, "OpenAI's answer couldn't be read.", exception);
        }
    }

    static JsonObject requestBody(String goals, List<Exercise> exercises) {
        final JsonObject format = new JsonObject();
        format.addProperty("type", "json_schema");
        format.addProperty("name", SCHEMA_NAME);
        format.addProperty("strict", true);
        format.add("schema", schema(exercises));
        final JsonObject text = new JsonObject();
        text.add("format", format);

        final JsonObject body = new JsonObject();
        body.addProperty("model", MODEL);
        body.addProperty("store", false);
        body.addProperty("max_output_tokens", MAX_OUTPUT_TOKENS);
        body.addProperty("instructions", instructions(exercises));
        body.addProperty("input", goals);
        body.add("text", text);
        return body;
    }

    private static String instructions(List<Exercise> exercises) {
        final StringBuilder prompt = new StringBuilder("""
                You build one workout plan for a workout tracking app from the user's description of their goals.
                Use only exercises from the list below, by ID, and each one at most once. Choose 3 to 8 that suit \
                the user's goals, schedule, equipment and experience, in the order they should be done.
                Give target sets and reps for each. For timed holds such as a plank, reps are seconds held.
                Give a target weight in kilograms only when the description says enough to pick a sensible one; \
                otherwise, and for body-weight exercises, use null.
                Name the plan in at most 40 characters.
                If the description isn't about exercise or fitness, set about_training to false, plan_name to an \
                empty string and exercises to an empty array.

                Exercises (ID: name; body part; equipment; main muscle):
                """);
        for (Exercise exercise : exercises) {
            prompt.append(exercise.getExerciseID()).append(": ").append(exercise.getName()).append("; ")
                    .append(exercise.getBodyPart().name().toLowerCase(Locale.ROOT).replace('_', ' ')).append("; ")
                    .append(exercise.getEquipment()).append("; ")
                    .append(exercise.getTarget()).append('\n');
        }
        return prompt.toString();
    }

    private static JsonObject schema(List<Exercise> exercises) {
        final JsonArray ids = new JsonArray();
        for (Exercise exercise : exercises) {
            ids.add(exercise.getExerciseID());
        }
        final JsonObject exerciseId = typed("string");
        exerciseId.add("enum", ids);

        final JsonArray numberOrNull = new JsonArray();
        numberOrNull.add("number");
        numberOrNull.add("null");
        final JsonObject weight = bounded(new JsonObject(), 0, AiPlanLimits.MAX_WEIGHT_KG);
        weight.add("type", numberOrNull);

        final JsonObject exercise = new JsonObject();
        exercise.add("exercise_id", exerciseId);
        exercise.add("sets", bounded(typed("integer"), 1, AiPlanLimits.MAX_SETS));
        exercise.add("reps", bounded(typed("integer"), 1, AiPlanLimits.MAX_REPS));
        exercise.add("weight_kg", weight);

        final JsonObject exerciseList = typed("array");
        exerciseList.addProperty("maxItems", AiPlanLimits.MAX_EXERCISES);
        exerciseList.add("items", strictObject(exercise));

        final JsonObject plan = new JsonObject();
        plan.add("about_training", typed("boolean"));
        plan.add("plan_name", typed("string"));
        plan.add("exercises", exerciseList);
        return strictObject(plan);
    }

    /** A strict-mode object schema: every property is required and no others are allowed. */
    private static JsonObject strictObject(JsonObject properties) {
        final JsonArray required = new JsonArray();
        properties.keySet().forEach(required::add);

        final JsonObject object = typed("object");
        object.add("properties", properties);
        object.add("required", required);
        object.addProperty("additionalProperties", false);
        return object;
    }

    private static JsonObject typed(String type) {
        final JsonObject property = new JsonObject();
        property.addProperty("type", type);
        return property;
    }

    private static JsonObject bounded(JsonObject property, Number minimum, Number maximum) {
        property.addProperty("minimum", minimum);
        property.addProperty("maximum", maximum);
        return property;
    }

    private HttpResponse<String> send(HttpRequest request) throws PlanGenerationException {
        // The deadline covers the whole exchange, including a body that stalls after the headers
        final var exchange = http.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        try {
            return exchange.get(requestTimeout.toNanos(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException exception) {
            throw new PlanGenerationException(UNREACHABLE, "OpenAI didn't answer in time.", exception);
        } catch (ExecutionException exception) {
            throw new PlanGenerationException(UNREACHABLE, "Could not reach OpenAI.", exception.getCause());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PlanGenerationException(UNREACHABLE, "The OpenAI request was interrupted.", exception);
        } finally {
            exchange.cancel(true);
        }
    }

    /**
     * Reads a Responses API answer. A refusal or a content-filtered answer means the model wouldn't help with this
     * description; any other incomplete or malformed answer is unreadable.
     */
    private static GeneratedPlan readResponse(JsonObject response) throws PlanGenerationException {
        final String status = optionalString(response, "status");
        if ("incomplete".equals(status)) {
            final JsonElement details = response.get("incomplete_details");
            final boolean filtered = details != null && details.isJsonObject()
                    && "content_filter".equals(optionalString(details.getAsJsonObject(), "reason"));
            throw new PlanGenerationException(filtered ? NOT_ABOUT_TRAINING : UNREADABLE,
                    "OpenAI's answer was incomplete.", null);
        }
        if (!"completed".equals(status)) {
            throw new PlanGenerationException(UNREADABLE, "OpenAI's answer has status " + status + ".", null);
        }

        for (JsonObject item : objects(requiredArray(response, "output"), "output item")) {
            if (!"message".equals(optionalString(item, "type"))) {
                continue;
            }
            for (JsonObject part : objects(requiredArray(item, "content"), "content part")) {
                final String type = optionalString(part, "type");
                if ("refusal".equals(type)) {
                    throw new PlanGenerationException(NOT_ABOUT_TRAINING, "The model refused.", null);
                }
                if ("output_text".equals(type)) {
                    return readPlan(JsonParser.parseString(requiredString(part, "text")).getAsJsonObject());
                }
            }
        }
        throw new PlanGenerationException(UNREADABLE, "OpenAI's answer has no text.", null);
    }

    private static GeneratedPlan readPlan(JsonObject plan) throws PlanGenerationException {
        final JsonElement aboutTraining = plan.get("about_training");
        if (aboutTraining == null || !aboutTraining.isJsonPrimitive()
                || !aboutTraining.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("about_training must be a boolean.");
        }
        if (!aboutTraining.getAsBoolean()) {
            throw new PlanGenerationException(NOT_ABOUT_TRAINING, "The description isn't about training.", null);
        }

        final List<GeneratedPlan.Entry> entries = new ArrayList<>();
        for (JsonObject entry : objects(requiredArray(plan, "exercises"), "exercise")) {
            final JsonElement weight = entry.get("weight_kg");
            entries.add(new GeneratedPlan.Entry(requiredString(entry, "exercise_id"), requiredInt(entry, "sets"),
                    requiredInt(entry, "reps"),
                    weight == null || weight.isJsonNull() ? null : requiredDouble(entry, "weight_kg")));
        }
        return new GeneratedPlan(optionalString(plan, "plan_name"), entries);
    }
}
