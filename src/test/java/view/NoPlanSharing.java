package view;

import use_case.plan_sharing.CopySharedPlanInputData;
import use_case.plan_sharing.GenerateShareCodeInputData;
import use_case.plan_sharing.GetShareStatusInputData;
import use_case.plan_sharing.PlanSharingInputBoundary;
import use_case.plan_sharing.PreviewSharedPlanInputData;
import use_case.plan_sharing.RevokeShareCodeInputData;

/** Plan Sharing that does nothing, for Workout Plans tests that aren't about sharing. */
final class NoPlanSharing implements PlanSharingInputBoundary {
    @Override
    public void status(GetShareStatusInputData input) { }

    @Override
    public void generate(GenerateShareCodeInputData input) { }

    @Override
    public void revoke(RevokeShareCodeInputData input) { }

    @Override
    public void preview(PreviewSharedPlanInputData input) { }

    @Override
    public void copy(CopySharedPlanInputData input) { }
}
