package interface_adapter.plan_sharing;

import use_case.plan_sharing.CopySharedPlanInputData;
import use_case.plan_sharing.GenerateShareCodeInputData;
import use_case.plan_sharing.GetShareStatusInputData;
import use_case.plan_sharing.PlanSharingInputBoundary;
import use_case.plan_sharing.PreviewSharedPlanInputData;
import use_case.plan_sharing.RevokeShareCodeInputData;

import java.util.UUID;

public final class PlanSharingController {
    private final PlanSharingInputBoundary sharing;

    public PlanSharingController(PlanSharingInputBoundary sharing) {
        this.sharing = sharing;
    }

    public void status(UUID planId) {
        sharing.status(new GetShareStatusInputData(planId));
    }

    public void generate(UUID planId) {
        sharing.generate(new GenerateShareCodeInputData(planId));
    }

    public void revoke(UUID planId) {
        sharing.revoke(new RevokeShareCodeInputData(planId));
    }

    public void preview(String code) {
        sharing.preview(new PreviewSharedPlanInputData(code));
    }

    public void copy(String code, String revision, UUID requestId) {
        sharing.copy(new CopySharedPlanInputData(code, revision, requestId));
    }
}
