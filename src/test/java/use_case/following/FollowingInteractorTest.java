package use_case.following;

import entity.Follow;
import entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.account.AccountProfile;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.following.FollowAccountDataAccessInterface.SaveResult;
import use_case.following.FollowingOutputBoundary.Failure;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FollowingInteractorTest {
    private static final User OWNER = new User(UUID.randomUUID(), "owner", "Owner");
    private static final AccountProfile ALEX = new AccountProfile(UUID.randomUUID(), "alex_1", "Alex");
    private static final AccountProfile CASEY = new AccountProfile(UUID.randomUUID(), "casey_1", "Casey");
    private static final UUID OWNER_ID = OWNER.getUserID();

    private final InMemoryBookmarks bookmarks = new InMemoryBookmarks();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private Optional<User> signedIn = Optional.of(OWNER);
    private final CurrentUserDataAccessInterface currentUser = () -> signedIn;
    private final LoadFollowingInputBoundary load = new LoadFollowingInteractor(currentUser, bookmarks, presenter);
    private final FindFollowAccountInputBoundary lookup =
            new FindFollowAccountInteractor(currentUser, bookmarks, presenter);
    private final FollowAccountInputBoundary follow =
            new FollowAccountInteractor(currentUser, bookmarks, bookmarks, presenter);

    @Test
    void loadsAnEmptyListForTheCurrentOwner() {
        load.execute(new LoadFollowingInputData());

        assertEquals(List.of(new FollowingListOutputData(List.of())), presenter.events);
        assertEquals(List.of(OWNER_ID), bookmarks.calls);
    }

    @Test
    void preservesListOrderAndCopiesTheOutput() {
        bookmarks.saved.add(new Follow(OWNER_ID, CASEY.userID()));
        bookmarks.saved.add(new Follow(OWNER_ID, ALEX.userID()));
        bookmarks.saved.add(new Follow(ALEX.userID(), CASEY.userID()));

        load.execute(new LoadFollowingInputData());

        final var output = new FollowingListOutputData(List.of(summary(CASEY), summary(ALEX)));
        assertEquals(List.of(output), presenter.events);
        assertEquals(List.of(OWNER_ID), bookmarks.calls);
        final var mutable = new ArrayList<>(List.of(summary(CASEY), summary(ALEX)));
        final var snapshot = new FollowingListOutputData(mutable);
        mutable.clear();
        assertEquals(output, snapshot);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.accounts().clear());
    }

    @ParameterizedTest
    @CsvSource({"abc, abc", "abcdefghijklmnopqrstuvwx, abcdefghijklmnopqrstuvwx", "'  edge_1  ', edge_1"})
    void looksUpAnExactValidUsernameWithinTheLengthLimits(String input, String expected) {
        final var account = new AccountProfile(UUID.randomUUID(), expected, "Match");
        bookmarks.accounts.add(account);

        lookup.execute(new FindFollowAccountInputData(input));

        assertEquals(List.of(new FollowingAccountOutputData(account)), presenter.events);
        assertEquals(List.of(new Lookup(OWNER_ID, expected)), bookmarks.calls);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "ab", "abcdefghijklmnopqrstuvwxy", "Alex", "alex smith", "alex-1", "aléx"})
    void rejectsInvalidUsernamesWithoutLookingThemUp(String input) {
        lookup.execute(new FindFollowAccountInputData(input));

        assertEquals(List.of(Failure.ACCOUNT_NOT_FOUND), presenter.events);
        assertTrue(bookmarks.calls.isEmpty());
    }

    @Test
    void reportsAnUnknownUsernameAfterOneLookup() {
        lookup.execute(new FindFollowAccountInputData("missing"));

        assertEquals(List.of(Failure.ACCOUNT_NOT_FOUND), presenter.events);
        assertEquals(List.of(new Lookup(OWNER_ID, "missing")), bookmarks.calls);
    }

    @Test
    void savesTheSelectedIdForTheSignedInOwner() {
        follow.execute(new FollowAccountInputData(ALEX.userID()));

        final Follow pair = new Follow(OWNER_ID, ALEX.userID());
        assertEquals(List.of(new FollowSavedOutputData(ALEX.userID(), false, refreshedAlex())), presenter.events);
        assertEquals(List.of(pair, OWNER_ID), bookmarks.calls);
        assertEquals(List.of(pair), List.copyOf(bookmarks.saved));
    }

    @Test
    void reportsADuplicateWithoutAddingAnotherBookmark() {
        final Follow pair = new Follow(OWNER_ID, ALEX.userID());
        bookmarks.saved.add(pair);

        follow.execute(new FollowAccountInputData(ALEX.userID()));

        assertEquals(List.of(new FollowSavedOutputData(ALEX.userID(), true, refreshedAlex())), presenter.events);
        assertEquals(List.of(pair, OWNER_ID), bookmarks.calls);
        assertEquals(List.of(pair), List.copyOf(bookmarks.saved));
    }

    @Test
    void reportsASuccessfulSaveEvenIfActivityCannotBeLoaded() {
        bookmarks.failing = Action.LOAD;

        follow.execute(new FollowAccountInputData(ALEX.userID()));

        final Follow pair = new Follow(OWNER_ID, ALEX.userID());
        assertEquals(List.of(new FollowSavedOutputData(ALEX.userID(), false, Optional.empty())), presenter.events);
        assertEquals(List.of(pair, OWNER_ID), bookmarks.calls);
        assertEquals(List.of(pair), List.copyOf(bookmarks.saved));
    }

    @Test
    void reportsSaveFailureIfTheSelectedAccountDisappearsAfterLookup() {
        lookup.execute(new FindFollowAccountInputData("alex_1"));
        bookmarks.accounts.remove(ALEX);

        follow.execute(new FollowAccountInputData(ALEX.userID()));

        assertEquals(List.of(new FollowingAccountOutputData(ALEX), Failure.SAVE_FAILED), presenter.events);
        assertEquals(List.of(new Lookup(OWNER_ID, "alex_1"), new Follow(OWNER_ID, ALEX.userID())), bookmarks.calls);
        assertTrue(bookmarks.saved.isEmpty());
    }

    @Test
    void rejectsASelfFollowWithoutSaving() {
        follow.execute(new FollowAccountInputData(OWNER_ID));

        assertEquals(List.of(Failure.CANNOT_FOLLOW_SELF), presenter.events);
        assertTrue(bookmarks.calls.isEmpty());
    }

    @Test
    void rejectsAMissingTargetWithoutSaving() {
        follow.execute(new FollowAccountInputData(null));

        assertEquals(List.of(Failure.ACCOUNT_NOT_FOUND), presenter.events);
        assertTrue(bookmarks.calls.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Action.class)
    void requiresSignInBeforeEveryAction(Action action) {
        signedIn = Optional.empty();

        perform(action);

        assertEquals(List.of(Failure.SIGN_IN_REQUIRED), presenter.events);
        assertTrue(bookmarks.calls.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Action.class)
    void reportsTheSpecificFailureForEachDaoOperation(Action action) {
        bookmarks.failing = action;

        perform(action);

        switch (action) {
            case LOAD -> {
                assertEquals(List.of(Failure.LOAD_FAILED), presenter.events);
                assertEquals(List.of(OWNER_ID), bookmarks.calls);
            }
            case LOOKUP -> {
                assertEquals(List.of(Failure.LOOKUP_FAILED), presenter.events);
                assertEquals(List.of(new Lookup(OWNER_ID, "alex_1")), bookmarks.calls);
            }
            case SAVE -> {
                assertEquals(List.of(Failure.SAVE_FAILED), presenter.events);
                assertEquals(List.of(new Follow(OWNER_ID, ALEX.userID())), bookmarks.calls);
            }
        }
        assertTrue(bookmarks.saved.isEmpty());
    }

    private void perform(Action action) {
        switch (action) {
            case LOAD -> load.execute(new LoadFollowingInputData());
            case LOOKUP -> lookup.execute(new FindFollowAccountInputData("alex_1"));
            case SAVE -> follow.execute(new FollowAccountInputData(ALEX.userID()));
        }
    }

    private static Optional<FollowingListOutputData> refreshedAlex() {
        return Optional.of(new FollowingListOutputData(List.of(summary(ALEX))));
    }

    private static FollowingAccountSummary summary(AccountProfile profile) {
        return new FollowingAccountSummary(profile, 0, Optional.empty());
    }

    private enum Action { LOAD, LOOKUP, SAVE }

    private record Lookup(UUID owner, String username) { }

    private static final class RecordingPresenter implements FollowingOutputBoundary.Load,
            FollowingOutputBoundary.Lookup, FollowingOutputBoundary.Save {
        private final List<Object> events = new ArrayList<>();

        @Override
        public void showFollowing(FollowingListOutputData output) {
            events.add(output);
        }

        @Override
        public void showAccount(FollowingAccountOutputData output) {
            events.add(output);
        }

        @Override
        public void showSaved(FollowSavedOutputData output) {
            events.add(output);
        }

        @Override
        public void showFailure(Failure failure) {
            events.add(failure);
        }
    }

    private static final class InMemoryBookmarks implements FollowingSummaryDataAccessInterface,
            FindFollowAccountDataAccessInterface, FollowAccountDataAccessInterface {
        private final List<AccountProfile> accounts = new ArrayList<>(List.of(ALEX, CASEY));
        private final SequencedSet<Follow> saved = new LinkedHashSet<>();
        private final List<Object> calls = new ArrayList<>();
        private Action failing;

        @Override
        public List<FollowingAccountSummary> list(UUID viewerId) throws FollowingRequestFailed {
            calls.add(viewerId);
            failIfRequested(Action.LOAD);
            return saved.stream().filter(follow -> viewerId.equals(follow.followerId()))
                    .flatMap(follow -> accounts.stream()
                            .filter(account -> follow.followedId().equals(account.userID())))
                    .map(FollowingInteractorTest::summary)
                    .toList();
        }

        @Override
        public Optional<AccountProfile> findByUsername(UUID viewerId, String username) throws FollowingRequestFailed {
            calls.add(new Lookup(viewerId, username));
            failIfRequested(Action.LOOKUP);
            return accounts.stream().filter(account -> username.equals(account.username())).findFirst();
        }

        @Override
        public SaveResult save(Follow follow) throws FollowingRequestFailed {
            calls.add(follow);
            failIfRequested(Action.SAVE);
            if (accounts.stream().noneMatch(account -> follow.followedId().equals(account.userID()))) {
                throw new FollowingRequestFailed();
            }
            if (saved.contains(follow)) {
                return SaveResult.ALREADY_FOLLOWING;
            }
            saved.addFirst(follow);
            return SaveResult.SAVED;
        }

        private void failIfRequested(Action action) throws FollowingRequestFailed {
            if (failing == action) {
                throw new FollowingRequestFailed();
            }
        }
    }
}
