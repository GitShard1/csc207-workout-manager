package use_case.plan_sharing;

import use_case.plan_sharing.PlanSharingGateway.CopyResult;
import use_case.plan_sharing.PlanSharingGateway.GeneratedCode;
import use_case.plan_sharing.PlanSharingGateway.Preview;

public interface PlanSharingOutputBoundary {
    void statusFailed(PlanSharingException.Reason reason);

    void showStatus(PlanSharingGateway.ShareStatus status);

    void showGenerated(GeneratedCode code);

    void showRevoked();

    void showPreview(Preview preview);

    void showSaved(CopyResult copy);

    void showFailure(PlanSharingException.Reason reason);
}
