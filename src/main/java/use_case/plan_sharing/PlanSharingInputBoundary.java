package use_case.plan_sharing;

import java.util.UUID;

public interface PlanSharingInputBoundary {
    void generate(UUID viewer, UUID planId);

    void revoke(UUID viewer, UUID planId);

    void preview(UUID viewer, String code);

    void copy(UUID viewer, String code, String revision, UUID requestId);
}
