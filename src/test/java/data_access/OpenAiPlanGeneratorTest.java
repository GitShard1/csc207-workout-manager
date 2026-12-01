package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.build_ai_plan.AiPlanLimits;
import use_case.build_ai_plan.GeneratedPlan;
import use_case.build_ai_plan.PlanGenerationException;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the OpenAI requests and answers against a loopback server, so no real request is sent. */
final class OpenAiPlanGeneratorTest {
    private static final String KEY = "sk-test-key";
    private static final String GOALS = "Build muscle, 3 days a week, dumbbells only.";
    private static final List<Exercise> EXERCISES = List.of(
            new Exercise("0289", "Dumbbell Bench Press", null, BodyPart.CHEST, "Pectorals", List.of(),
                    "Dumbbell", "compound", List.of()),
            new Exercise("0662", "Push-up", null, BodyPart.CHEST, "Pectorals", List.of(),
                    "Body Weight", "compound", List.of()));
    private static final String PLAN = """
            {"about_training":true,"plan_name":"Dumbbell Push","exercises":[
            {"exercise_id":"0289","sets":4,"reps":10,"weight_kg":12.5},
            {"exercise_id":"0662","sets":3,"reps":15,"weight_kg":null}]}""";

    private LoopbackSupabase server;
    private OpenAiPlanGenerator generator;

    @BeforeEach
    void setUp() throws IOException {
        server = new LoopbackSupabase();
        generator = generatorWithTimeout(Duration.ofSeconds(3));
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private OpenAiPlanGenerator generatorWithTimeout(Duration timeout) {
        return new OpenAiPlanGenerator(server.origin(), KEY, Duration.ofSeconds(2), timeout);
    }

    /** A completed Responses API answer whose message holds this content part. */
    private static String answer(JsonObject contentPart) {
        final JsonArray content = new JsonArray();
        content.add(contentPart);
        final JsonObject message = new JsonObject();
        message.addProperty("type", "message");
        message.addProperty("role", "assistant");
        message.add("content", content);
        final JsonObject reasoning = new JsonObject();
        reasoning.addProperty("type", "reasoning");
        final JsonArray output = new JsonArray();
        output.add(reasoning);
        output.add(message);

        final JsonObject response = new JsonObject();
        response.addProperty("object", "response");
        response.addProperty("status", "completed");
        response.add("output", output);
        return response.toString();
    }

    private static String textAnswer(String text) {
        final JsonObject part = new JsonObject();
        part.addProperty("type", "output_text");
        part.addProperty("text", text);
        return answer(part);
    }

    private PlanGenerationException.Reason failureReason() {
        return assertThrows(PlanGenerationException.class, () -> generator.generate(GOALS, EXERCISES)).getReason();
    }

    @Test
    void sendsOnlyTheGoalsAndExercisesWithASchemaLimitedToThem() throws Exception {
        server.enqueue(200, textAnswer(PLAN));

        generator.generate(GOALS, EXERCISES);

        final LoopbackSupabase.Call call = server.takeCall();
        assertEquals("POST", call.method());
        assertEquals("/v1/responses", call.path());
        assertEquals("Bearer " + KEY, call.authorization());
        assertEquals("application/json", call.contentType());

        final JsonObject body = JsonParser.parseString(call.body()).getAsJsonObject();
        assertEquals(OpenAiPlanGenerator.MODEL, body.get("model").getAsString());
        assertFalse(body.get("store").getAsBoolean());
        assertEquals(GOALS, body.get("input").getAsString());
        final String instructions = body.get("instructions").getAsString();
        assertTrue(instructions.contains("0289: Dumbbell Bench Press; chest; Dumbbell; Pectorals"), instructions);
        assertTrue(instructions.contains("0662: Push-up; chest; Body Weight; Pectorals"), instructions);

        final JsonObject format = body.getAsJsonObject("text").getAsJsonObject("format");
        assertEquals("json_schema", format.get("type").getAsString());
        assertTrue(format.get("strict").getAsBoolean());
        final JsonObject schema = format.getAsJsonObject("schema");
        assertFalse(schema.get("additionalProperties").getAsBoolean());
        final JsonObject exercises = schema.getAsJsonObject("properties").getAsJsonObject("exercises");
        assertEquals(AiPlanLimits.MAX_EXERCISES, exercises.get("maxItems").getAsInt());
        final JsonObject item = exercises.getAsJsonObject("items");
        assertEquals(4, item.getAsJsonArray("required").size());
        final JsonObject itemProperties = item.getAsJsonObject("properties");
        assertEquals(JsonParser.parseString("[\"0289\",\"0662\"]"),
                itemProperties.getAsJsonObject("exercise_id").get("enum"));
        assertEquals(AiPlanLimits.MAX_SETS, itemProperties.getAsJsonObject("sets").get("maximum").getAsInt());
        assertEquals(AiPlanLimits.MAX_REPS, itemProperties.getAsJsonObject("reps").get("maximum").getAsInt());
        assertEquals(JsonParser.parseString("[\"number\",\"null\"]"),
                itemProperties.getAsJsonObject("weight_kg").get("type"));
    }

    @Test
    void readsThePlanFromTheMessageText() throws Exception {
        server.enqueue(200, textAnswer(PLAN));

        final GeneratedPlan plan = generator.generate(GOALS, EXERCISES);

        assertEquals("Dumbbell Push", plan.name());
        assertEquals(List.of(new GeneratedPlan.Entry("0289", 4, 10, 12.5),
                new GeneratedPlan.Entry("0662", 3, 15, null)), plan.exercises());
    }

    @Test
    void aRefusalMeansTheModelWontHelpWithThisDescription() {
        final JsonObject refusal = new JsonObject();
        refusal.addProperty("type", "refusal");
        refusal.addProperty("refusal", "I can't help with that.");
        server.enqueue(200, answer(refusal));

        assertEquals(PlanGenerationException.Reason.NOT_ABOUT_TRAINING, failureReason());
    }

    @Test
    void aDescriptionTheModelSaysIsntAboutTrainingIsReportedAsSuch() {
        server.enqueue(200, textAnswer("{\"about_training\":false,\"plan_name\":\"\",\"exercises\":[]}"));

        assertEquals(PlanGenerationException.Reason.NOT_ABOUT_TRAINING, failureReason());
    }

    @Test
    void aContentFilteredAnswerIsTreatedAsARefusal() {
        server.enqueue(200, "{\"status\":\"incomplete\",\"incomplete_details\":{\"reason\":\"content_filter\"},"
                + "\"output\":[]}");

        assertEquals(PlanGenerationException.Reason.NOT_ABOUT_TRAINING, failureReason());
    }

    @Test
    void anAnswerCutOffByTheTokenLimitIsUnreadable() {
        server.enqueue(200, "{\"status\":\"incomplete\",\"incomplete_details\":{\"reason\":\"max_output_tokens\"},"
                + "\"output\":[]}");

        assertEquals(PlanGenerationException.Reason.UNREADABLE, failureReason());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "not json",
        "{\"about_training\":true,\"plan_name\":\"Plan\"}",
        "{\"about_training\":true,\"plan_name\":\"Plan\",\"exercises\":[{\"exercise_id\":\"0289\",\"sets\":3.5,"
                + "\"reps\":10,\"weight_kg\":null}]}",
        "{\"plan_name\":\"Plan\",\"exercises\":[]}"
    })
    void plannedTextThatDoesntMatchTheSchemaIsUnreadable(String text) {
        server.enqueue(200, textAnswer(text));

        assertEquals(PlanGenerationException.Reason.UNREADABLE, failureReason());
    }

    @Test
    void anAnswerWithNoMessageIsUnreadable() {
        server.enqueue(200, "{\"status\":\"completed\",\"output\":[{\"type\":\"reasoning\"}]}");

        assertEquals(PlanGenerationException.Reason.UNREADABLE, failureReason());
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 429, 500, 503})
    void aRejectedRequestIsUnreachable(int status) {
        server.enqueue(status, "{\"error\":{\"message\":\"nope\"}}");

        assertEquals(PlanGenerationException.Reason.UNREACHABLE, failureReason());
    }

    @Test
    void aStalledAnswerTimesOutAsUnreachable() {
        generator = generatorWithTimeout(Duration.ofMillis(300));
        server.stallBody(200, textAnswer(PLAN));

        assertEquals(PlanGenerationException.Reason.UNREACHABLE, failureReason());
    }

    @Test
    void aServerThatIsDownIsUnreachable() throws IOException {
        final LoopbackSupabase stopped = new LoopbackSupabase();
        final var origin = stopped.origin();
        stopped.close();
        generator = new OpenAiPlanGenerator(origin, KEY, Duration.ofSeconds(1), Duration.ofSeconds(2));

        assertEquals(PlanGenerationException.Reason.UNREACHABLE, failureReason());
    }

    @Test
    void withoutAKeyItIsUnavailableAndSendsNothing() throws Exception {
        for (String missing : new String[] {null, "", "  "}) {
            final OpenAiPlanGenerator unconfigured =
                    new OpenAiPlanGenerator(server.origin(), missing, Duration.ofSeconds(1), Duration.ofSeconds(1));
            assertFalse(unconfigured.isAvailable());
            assertThrows(PlanGenerationException.class, () -> unconfigured.generate(GOALS, EXERCISES));
        }
        assertNull(server.unexpectedCall());
        assertTrue(generator.isAvailable());
    }
}
