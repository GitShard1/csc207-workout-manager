package use_case.plan_sharing;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_CODE;
import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_REQUEST;
import static use_case.plan_sharing.PlanSharingException.Reason.SIGN_IN_REQUIRED;

public final class PlanSharingInteractor implements PlanSharingInputBoundary {
    private static final Pattern CODE_FORMAT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final Pattern REVISION_FORMAT = Pattern.compile("[0-9a-f]{64}");
    private final PlanSharingGateway plans;
    private final PlanSharingOutputBoundary presenter;

    public PlanSharingInteractor(PlanSharingGateway plans, PlanSharingOutputBoundary presenter) {
        this.plans = plans;
        this.presenter = presenter;
    }

    @Override
    public void generate(UUID viewer, UUID planId) {
        run(() -> presenter.showGenerated(plans.generate(requireViewer(viewer), requireId(planId))));
    }

    @Override
    public void revoke(UUID viewer, UUID planId) {
        run(() -> {
            plans.revoke(requireViewer(viewer), requireId(planId));
            presenter.showRevoked();
        });
    }

    @Override
    public void preview(UUID viewer, String rawCode) {
        run(() -> presenter.showPreview(plans.preview(requireViewer(viewer), normalizeCode(rawCode))));
    }

    @Override
    public void copy(UUID viewer, String rawCode, String revision, UUID requestId) {
        run(() -> {
            requireViewer(viewer);
            final String code = normalizeCode(rawCode);
            if (revision == null || !REVISION_FORMAT.matcher(revision).matches()) {
                throw new PlanSharingException(INVALID_REQUEST);
            }
            presenter.showSaved(plans.copy(viewer, code, revision, requireId(requestId)));
        });
    }

    private void run(SharingOperation operation) {
        try {
            operation.execute();
        } catch (PlanSharingException failure) {
            presenter.showFailure(failure.reason());
        }
    }

    private static UUID requireViewer(UUID viewer) throws PlanSharingException {
        if (viewer == null) {
            throw new PlanSharingException(SIGN_IN_REQUIRED);
        }
        return viewer;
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
        void execute() throws PlanSharingException;
    }
}
