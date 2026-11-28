package interface_adapter.plan_sharing;

import use_case.plan_sharing.PlanSharingInputBoundary;

import java.util.UUID;

public final class PlanSharingController {
    private final PlanSharingInputBoundary sharing;

    public PlanSharingController(PlanSharingInputBoundary sharing) {
        this.sharing = sharing;
    }

    public void generate(UUID viewer, UUID planId) {
        sharing.generate(viewer, planId);
    }

    public void revoke(UUID viewer, UUID planId) {
        sharing.revoke(viewer, planId);
    }

    public void preview(UUID viewer, String code) {
        sharing.preview(viewer, code);
    }

    public void copy(UUID viewer, String code, String revision, UUID requestId) {
        sharing.copy(viewer, code, revision, requestId);
    }
}
