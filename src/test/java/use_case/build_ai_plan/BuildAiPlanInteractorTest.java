package use_case.build_ai_plan;

import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BuildAiPlanInteractorTest {
    private static final Exercise BENCH_PRESS = new Exercise("0025", "Barbell Bench Press", null, BodyPart.CHEST,
            "Pectorals", List.of(), "Barbell", "compound", List.of());
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body Weight", "compound", List.of());
    private static final List<Exercise> CURATED = List.of(BENCH_PRESS, PULL_UP);
    private static final String GOALS = "Get stronger, 3 days a week, full gym, beginner.";

    private final FakeGenerator generator = new FakeGenerator();
    private final RecordingPresenter presenter = new RecordingPresenter();

    private void build(String goals) {
        new BuildAiPlanInteractor(generator, () -> CURATED, presenter).execute(new BuildAiPlanInputData(goals));
    }

    private static GeneratedPlan.Entry entry(String exerciseId, int sets, int reps, Double weight) {
        return new GeneratedPlan.Entry(exerciseId, sets, reps, weight);
    }

    @Test
    void aValidPlanBecomesADraftWithExerciseNamesInOrder() {
        generator.plan = new GeneratedPlan("  Strength Starter ", List.of(entry("0652", 3, 8, null),
                entry("0025", 5, 5, 40.0)));

        build(GOALS);

        assertEquals(GOALS, generator.receivedGoals);
        assertEquals(CURATED, generator.receivedExercises);
        assertNull(presenter.error);
        assertEquals("Strength Starter", presenter.success.planName());
        assertEquals(List.of(
                new BuildAiPlanOutputData.ExerciseEntry("0652", "Pull-up", 3, 8, null),
                new BuildAiPlanOutputData.ExerciseEntry("0025", "Barbell Bench Press", 5, 5, 40.0)),
                presenter.success.exercises());
    }

    @Test
    void withoutAGeneratorNothingIsSentAndTheUserCanBuildByHand() {
        generator.available = false;

        build(GOALS);

        assertEquals(0, generator.calls);
        assertEquals(BuildAiPlanInteractor.UNAVAILABLE, presenter.error);
    }

    @Test
    void anEmptyDescriptionIsRejectedBeforeAnythingIsSent() {
        build("");

        assertEquals(0, generator.calls);
        assertEquals(BuildAiPlanInteractor.NO_GOALS, presenter.error);
    }

    @Test
    void aDescriptionOfExactlyTheLimitIsSent() {
        generator.plan = new GeneratedPlan("Plan", List.of(entry("0025", 3, 10, null)));

        build("a".repeat(AiPlanLimits.MAX_GOALS_LENGTH));

        assertEquals(1, generator.calls);
        assertNotNull(presenter.success);
    }

    @Test
    void aDescriptionOverTheLimitIsRejectedWithItsLength() {
        build("a".repeat(AiPlanLimits.MAX_GOALS_LENGTH + 1));

        assertEquals(0, generator.calls);
        assertEquals("Keep your description to 1000 characters or fewer. It's 1001 now.", presenter.error);
    }

    @Test
    void lengthIsCountedInCharactersNotUtf16Units() {
        generator.plan = new GeneratedPlan("Plan", List.of(entry("0025", 3, 10, null)));

        // Each emoji is two UTF-16 units but one character
        build("💪".repeat(AiPlanLimits.MAX_GOALS_LENGTH));

        assertNotNull(presenter.success);
    }

    @ParameterizedTest
    @EnumSource(PlanGenerationException.Reason.class)
    void eachGeneratorFailureHasItsOwnMessage(PlanGenerationException.Reason reason) {
        generator.failure = new PlanGenerationException(reason, "test", null);

        build(GOALS);

        assertNull(presenter.success);
        assertEquals(switch (reason) {
            case UNREACHABLE -> BuildAiPlanInteractor.UNREACHABLE;
            case NOT_ABOUT_TRAINING -> BuildAiPlanInteractor.NOT_ABOUT_TRAINING;
            case UNREADABLE -> BuildAiPlanInteractor.UNUSABLE;
        }, presenter.error);
    }

    static Stream<GeneratedPlan> unusablePlans() {
        return Stream.of(
                new GeneratedPlan("Plan", List.of()),
                new GeneratedPlan("Plan", null),
                new GeneratedPlan("Plan", List.of(entry("9999", 3, 10, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", 3, 10, null), entry("0025", 4, 8, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", 0, 10, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", AiPlanLimits.MAX_SETS + 1, 10, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", 3, 0, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", 3, AiPlanLimits.MAX_REPS + 1, null))),
                new GeneratedPlan("Plan", List.of(entry("0025", 3, 10, -5.0))),
                new GeneratedPlan("Plan", List.of(entry("0025", 3, 10, AiPlanLimits.MAX_WEIGHT_KG + 1))),
                new GeneratedPlan(" ", List.of(entry("0025", 3, 10, null))),
                new GeneratedPlan(null, List.of(entry("0025", 3, 10, null))),
                new GeneratedPlan("a".repeat(51), List.of(entry("0025", 3, 10, null))));
    }

    @ParameterizedTest
    @MethodSource("unusablePlans")
    void aPlanThatBreaksTheRulesOpensNothing(GeneratedPlan plan) {
        generator.plan = plan;

        build(GOALS);

        assertNull(presenter.success);
        assertEquals(BuildAiPlanInteractor.UNUSABLE, presenter.error);
    }

    @Test
    void targetsAtTheLimitsAreAccepted() {
        generator.plan = new GeneratedPlan("Max", List.of(
                entry("0025", AiPlanLimits.MAX_SETS, AiPlanLimits.MAX_REPS, AiPlanLimits.MAX_WEIGHT_KG),
                entry("0652", 1, 1, 0.0)));

        build(GOALS);

        assertNull(presenter.error);
        assertEquals(2, presenter.success.exercises().size());
    }

    @Test
    void moreExercisesThanTheLimitOpensNothing() {
        final List<Exercise> manyExercises = new ArrayList<>();
        final List<GeneratedPlan.Entry> entries = new ArrayList<>();
        for (int index = 0; index <= AiPlanLimits.MAX_EXERCISES; index++) {
            manyExercises.add(new Exercise("id-" + index, "Exercise " + index, null, BodyPart.CHEST, null,
                    List.of(), null, null, List.of()));
            entries.add(entry("id-" + index, 3, 10, null));
        }
        generator.plan = new GeneratedPlan("Plan", entries);

        new BuildAiPlanInteractor(generator, () -> manyExercises, presenter).execute(new BuildAiPlanInputData(GOALS));

        assertEquals(BuildAiPlanInteractor.UNUSABLE, presenter.error);
    }

    private static final class FakeGenerator implements PlanGeneratorDataAccessInterface {
        private boolean available = true;
        private GeneratedPlan plan;
        private PlanGenerationException failure;
        private int calls;
        private String receivedGoals;
        private List<Exercise> receivedExercises;

        @Override
        public boolean isAvailable() {
            return available;
        }

        @Override
        public GeneratedPlan generate(String goals, List<Exercise> exercises) throws PlanGenerationException {
            calls++;
            receivedGoals = goals;
            receivedExercises = new ArrayList<>(exercises);
            if (failure != null) {
                throw failure;
            }
            return plan;
        }
    }

    private static final class RecordingPresenter implements BuildAiPlanOutputBoundary {
        private BuildAiPlanOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(BuildAiPlanOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
