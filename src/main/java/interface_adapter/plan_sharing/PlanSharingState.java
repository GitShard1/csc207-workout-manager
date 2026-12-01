package interface_adapter.plan_sharing;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public sealed interface PlanSharingState {
    record Empty() implements PlanSharingState { }

    record StatusFailed() implements PlanSharingState { }

    record Status(Instant expiresAt) implements PlanSharingState { }

    record Generated(String code, Instant expiresAt) implements PlanSharingState { }

    record Revoked() implements PlanSharingState { }

    record Preview(String name, List<Exercise> exercises, String revision) implements PlanSharingState {
        public Preview {
            exercises = List.copyOf(exercises);
        }
    }

    record Exercise(String name, int sets, int reps, Double weight) { }

    record Saved(UUID id, String name) implements PlanSharingState { }

    record Failure(String message, boolean clearPreview) implements PlanSharingState { }
}
