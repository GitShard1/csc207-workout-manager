package use_case.plan_sharing;

public interface PlanSharingInputBoundary {
    void status(GetShareStatusInputData input);

    void generate(GenerateShareCodeInputData input);

    void revoke(RevokeShareCodeInputData input);

    void preview(PreviewSharedPlanInputData input);

    void copy(CopySharedPlanInputData input);
}
