package use_case.plan_sharing;

import entity.User;
import use_case.account.CurrentUserDataAccessInterface;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_CODE;
import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_REQUEST;
import static use_case.plan_sharing.PlanSharingException.Reason.SIGN_IN_REQUIRED;

public final class PlanSharingInteractor implements PlanSharingInputBoundary {
    private static final Pattern CODE_FORMAT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern REVISION_FORMAT = Pattern.compile("[0-9a-f]{64}");
    private final PlanSharingGateway plans;
    private final CurrentUserDataAccessInterface currentUser;
    private final PlanSharingOutputBoundary presenter;

    public PlanSharingInteractor(PlanSharingGateway plans, CurrentUserDataAccessInterface currentUser,
                                 PlanSharingOutputBoundary presenter) {
        this.plans = plans;
        this.currentUser = currentUser;
        this.presenter = presenter;
    }

    @Override
    public void status(GetShareStatusInputData input) {
        run(viewer -> presenter.showStatus(plans.status(viewer, requireId(input.planId()))), presenter::statusFailed);
    }

    @Override
    public void generate(GenerateShareCodeInputData input) {
        run(viewer -> presenter.showGenerated(plans.generate(viewer, requireId(input.planId()))));
    }

    @Override
    public void revoke(RevokeShareCodeInputData input) {
        run(viewer -> {
            plans.revoke(viewer, requireId(input.planId()));
            presenter.showRevoked();
        });
    }

    @Override
    public void preview(PreviewSharedPlanInputData input) {
        run(viewer -> presenter.showPreview(plans.preview(viewer, normalizeCode(input.code()))));
    }

    @Override
    public void copy(CopySharedPlanInputData input) {
        run(viewer -> {
            final String code = normalizeCode(input.code());
            final String revision = input.revision();
            if (revision == null || !REVISION_FORMAT.matcher(revision).matches()) {
                throw new PlanSharingException(INVALID_REQUEST);
            }
            presenter.showSaved(plans.copy(viewer, code, revision, requireId(input.requestId())));
        });
    }

    private void run(SharingOperation operation) {
        run(operation, presenter::showFailure);
    }

    private void run(SharingOperation operation, Consumer<PlanSharingException.Reason> onFailure) {
        try {
            final UUID viewer = currentUser.currentUser().map(User::getUserID)
                    .orElseThrow(() -> new PlanSharingException(SIGN_IN_REQUIRED));
            operation.execute(viewer);
        } catch (PlanSharingException failure) {
            onFailure.accept(failure.reason());
        }
    }

    private static UUID requireId(UUID id) throws PlanSharingException {
        if (id == null) {
            throw new PlanSharingException(INVALID_REQUEST);
        }
        return id;
    }

    private static String normalizeCode(String rawCode) throws PlanSharingException {
        final String code = rawCode == null ? "" : rawCode.strip().toLowerCase(Locale.ROOT);
        if (!CODE_FORMAT.matcher(code).matches()) {
            throw new PlanSharingException(INVALID_CODE);
        }
        return code;
    }

    @FunctionalInterface
    private interface SharingOperation {
        void execute(UUID viewer) throws PlanSharingException;
    }
}
