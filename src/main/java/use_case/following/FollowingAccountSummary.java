package use_case.following;

import use_case.account.AccountProfile;

import java.time.LocalDate;
import java.util.Optional;

public record FollowingAccountSummary(AccountProfile profile, int workoutsThisMonth,
                                      Optional<LocalDate> lastWorkoutDate) {
    public FollowingAccountSummary {
        if (workoutsThisMonth < 0 || workoutsThisMonth > 0 && lastWorkoutDate.isEmpty()) {
            throw new IllegalArgumentException("Invalid workout activity.");
        }
    }
}
