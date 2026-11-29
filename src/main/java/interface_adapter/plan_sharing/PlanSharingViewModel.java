package interface_adapter.plan_sharing;

import interface_adapter.ViewModel;

public final class PlanSharingViewModel extends ViewModel<PlanSharingState> {
    public PlanSharingViewModel() {
        super("Plan sharing", new PlanSharingState.Empty());
    }
}
