package interface_adapter.plan_sharing;

import interface_adapter.PageResponses;
import use_case.plan_sharing.PlanSharingException;
import use_case.plan_sharing.PlanSharingGateway;
import use_case.plan_sharing.PlanSharingOutputBoundary;

public final class PlanSharingPresenter implements PlanSharingOutputBoundary {
    private final PlanSharingViewModel model;
    private final PageResponses responses;

    public PlanSharingPresenter(PlanSharingViewModel model, PageResponses responses) {
        this.model = model;
        this.responses = responses;
    }

    @Override
    public void statusFailed(PlanSharingException.Reason reason) {
        show(new PlanSharingState.StatusFailed());
    }

    @Override
    public void showStatus(PlanSharingGateway.ShareStatus status) {
        show(new PlanSharingState.Status(status.expiresAt()));
    }

    @Override
    public void showGenerated(PlanSharingGateway.GeneratedCode code) {
        show(new PlanSharingState.Generated(code.code(), code.expiresAt()));
    }

    @Override
    public void showRevoked() {
        show(new PlanSharingState.Revoked());
    }

    @Override
    public void showPreview(PlanSharingGateway.Preview preview) {
        final var rows = preview.exercises().stream()
                .map(row -> new PlanSharingState.Exercise(row.name(), row.sets(), row.reps(), row.weight()))
                .toList();
        show(new PlanSharingState.Preview(preview.name(), rows, preview.revision()));
    }

    @Override
    public void showSaved(PlanSharingGateway.CopyResult copy) {
        show(new PlanSharingState.Saved(copy.id(), copy.name()));
    }

    @Override
    public void showFailure(PlanSharingException.Reason reason) {
        final String message = switch (reason) {
            case SIGN_IN_REQUIRED -> "Sign in to use Workout Plans.";
            case INVALID_CODE, UNAVAILABLE, DELETED -> "This plan or code is unavailable.";
            case STALE -> "The shared plan changed. Preview it again.";
            case INVALID_REQUEST -> "Check the request and try again.";
            case REQUEST_FAILED -> "Couldn't complete the request. Please try again.";
        };
        show(new PlanSharingState.Failure(message, reason != PlanSharingException.Reason.REQUEST_FAILED));
    }

    private void show(PlanSharingState state) {
        responses.publish(() -> model.setState(state));
    }
}
