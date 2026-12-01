package use_case.plan_sharing;

import entity.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_CODE;
import static use_case.plan_sharing.PlanSharingException.Reason.INVALID_REQUEST;
import static use_case.plan_sharing.PlanSharingException.Reason.SIGN_IN_REQUIRED;

final class PlanSharingInteractorTest {
    private static final User VIEWER = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final UUID PLAN_ID = UUID.randomUUID();
    private static final UUID REQUEST_ID = UUID.randomUUID();
    private static final String CODE = "abcda001-0002-4003-8004-000000000005";
    private static final String REVISION = "a".repeat(64);
    private static final Instant EXPIRY = Instant.parse("2026-12-01T00:00:00Z");
    private final RecordingGateway gateway = new RecordingGateway();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private User signedIn = VIEWER;
    private final PlanSharingInteractor sharing = new PlanSharingInteractor(
            gateway, () -> Optional.ofNullable(signedIn), presenter);

    @Test
    void forwardsPlanActionsWithTheInitiatingAccount() throws Exception {
        sharing.status(new GetShareStatusInputData(PLAN_ID));
        assertEquals(new PlanSharingGateway.ShareStatus(EXPIRY), presenter.output);
        sharing.generate(new GenerateShareCodeInputData(PLAN_ID));
        assertEquals(new PlanSharingGateway.GeneratedCode(CODE, EXPIRY), presenter.output);
        sharing.revoke(new RevokeShareCodeInputData(PLAN_ID));

        assertEquals("revoked", presenter.output);
        final List<UUID> ownerRequest = List.of(VIEWER.getUserID(), PLAN_ID);
        assertEquals(List.of(ownerRequest, ownerRequest, ownerRequest), gateway.requests);
    }

    @Test
    void normalizesShareCodesAndPreservesTheCopyRequestIdAcrossRetries() throws Exception {
        final String pastedCode = "  " + CODE.toUpperCase(Locale.ROOT) + "\n";

        sharing.preview(new PreviewSharedPlanInputData(pastedCode));
        assertEquals("Push", ((PlanSharingGateway.Preview) presenter.output).name());
        sharing.copy(new CopySharedPlanInputData(pastedCode, REVISION, REQUEST_ID));
        final Object original = presenter.output;
        sharing.copy(new CopySharedPlanInputData(CODE, REVISION, REQUEST_ID));
        assertEquals(original, presenter.output);

        final List<Object> copy = List.of(VIEWER.getUserID(), CODE, REVISION, REQUEST_ID);
        assertEquals(List.of(List.of(VIEWER.getUserID(), CODE), copy, copy), gateway.requests);
    }

    @Test
    void requiresSignInForEveryOperationBeforeTouchingTheGateway() {
        final var signedOut = new PlanSharingInteractor(gateway, Optional::empty, presenter);
        final List<Runnable> actions = List.of(
                () -> signedOut.status(new GetShareStatusInputData(PLAN_ID)),
                () -> signedOut.generate(new GenerateShareCodeInputData(PLAN_ID)),
                () -> signedOut.revoke(new RevokeShareCodeInputData(PLAN_ID)),
                () -> signedOut.preview(new PreviewSharedPlanInputData(CODE)),
                () -> signedOut.copy(new CopySharedPlanInputData(CODE, REVISION, REQUEST_ID)));

        for (Runnable action : actions) {
            presenter.output = null;
            action.run();
            assertEquals(SIGN_IN_REQUIRED, presenter.output);
        }
        assertTrue(gateway.requests.isEmpty());
    }

    @Test
    void resolvesTheCurrentAccountAgainAfterSignOutAndSignIn() {
        final var preview = new PreviewSharedPlanInputData(CODE);
        sharing.preview(preview);
        signedIn = null;
        sharing.preview(preview);
        assertEquals(SIGN_IN_REQUIRED, presenter.output);

        signedIn = new User(UUID.randomUUID(), "casey_1", "Casey");
        sharing.preview(preview);
        assertEquals(List.of(List.of(VIEWER.getUserID(), CODE), List.of(signedIn.getUserID(), CODE)),
                gateway.requests);
    }

    @Test
    void rejectsInvalidActionsBeforeTouchingTheGateway() {
        sharing.generate(new GenerateShareCodeInputData(null));
        assertEquals(INVALID_REQUEST, presenter.output);
        sharing.revoke(new RevokeShareCodeInputData(null));
        assertEquals(INVALID_REQUEST, presenter.output);
        sharing.preview(new PreviewSharedPlanInputData("invalid"));
        assertEquals(INVALID_CODE, presenter.output);
        sharing.preview(new PreviewSharedPlanInputData(null));
        assertEquals(INVALID_CODE, presenter.output);
        sharing.preview(new PreviewSharedPlanInputData("abcda001-0002-3003-8004-000000000005"));
        assertEquals(INVALID_CODE, presenter.output);
        sharing.copy(new CopySharedPlanInputData(CODE, "invalid", REQUEST_ID));
        assertEquals(INVALID_REQUEST, presenter.output);
        sharing.copy(new CopySharedPlanInputData(CODE, REVISION, null));
        assertEquals(INVALID_REQUEST, presenter.output);
        assertTrue(gateway.requests.isEmpty());
    }

    private static final class RecordingPresenter implements PlanSharingOutputBoundary {
        private Object output;

        @Override
        public void statusFailed(PlanSharingException.Reason reason) {
            output = reason;
        }

        @Override
        public void showStatus(PlanSharingGateway.ShareStatus status) {
            output = status;
        }

        @Override
        public void showGenerated(PlanSharingGateway.GeneratedCode code) {
            output = code;
        }

        @Override
        public void showRevoked() {
            output = "revoked";
        }

        @Override
        public void showPreview(PlanSharingGateway.Preview preview) {
            output = preview;
        }

        @Override
        public void showSaved(PlanSharingGateway.CopyResult copy) {
            output = copy;
        }

        @Override
        public void showFailure(PlanSharingException.Reason reason) {
            output = reason;
        }
    }

    private static final class RecordingGateway implements PlanSharingGateway {
        private final List<List<Object>> requests = new ArrayList<>();

        @Override
        public ShareStatus status(UUID viewer, UUID planId) {
            requests.add(List.of(viewer, planId));
            return new ShareStatus(EXPIRY);
        }

        @Override
        public GeneratedCode generate(UUID viewer, UUID planId) {
            requests.add(List.of(viewer, planId));
            return new GeneratedCode(CODE, EXPIRY);
        }

        @Override
        public void revoke(UUID viewer, UUID planId) {
            requests.add(List.of(viewer, planId));
        }

        @Override
        public Preview preview(UUID viewer, String code) {
            requests.add(List.of(viewer, code));
            return new Preview("Push", List.of(new ExerciseTarget("Bench", 3, 8, 60.0)), REVISION);
        }

        @Override
        public CopyResult copy(UUID viewer, String code, String revision, UUID requestId) {
            requests.add(List.of(viewer, code, revision, requestId));
            return new CopyResult(PLAN_ID, "Push (copy)");
        }
    }
}
