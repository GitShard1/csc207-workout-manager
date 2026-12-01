package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.Follow;
import entity.User;
import use_case.account.AccountProfile;
import use_case.following.FindFollowAccountDataAccessInterface;
import use_case.following.FollowAccountDataAccessInterface;
import use_case.following.FollowingAccountSummary;
import use_case.following.FollowingRequestFailed;
import use_case.following.FollowingSummaryDataAccessInterface;
import use_case.unfollow_account.UnfollowAccountDataAccessInterface;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static data_access.SupabaseJson.id;
import static data_access.SupabaseJson.object;
import static data_access.SupabaseJson.parse;
import static data_access.SupabaseJson.string;

public final class SupabaseFollowingDao implements FollowingSummaryDataAccessInterface,
        FindFollowAccountDataAccessInterface, FollowAccountDataAccessInterface, UnfollowAccountDataAccessInterface {
    private final SupabaseClient client;
    private final InMemorySessionStore session;

    public SupabaseFollowingDao(SupabaseClient client, InMemorySessionStore session) {
        this.client = client;
        this.session = session;
    }

    @Override
    public List<FollowingAccountSummary> list(UUID viewerId) throws FollowingRequestFailed {
        final JsonObject body = new JsonObject();
        body.addProperty("viewer_time_zone", ZoneId.systemDefault().getId());
        final var response = post(viewerId, "/rest/v1/rpc/list_following_with_activity", body);
        final List<FollowingAccountSummary> summaries = new ArrayList<>();
        try {
            for (JsonElement value : readRows(response)) {
                final JsonObject row = object(value);
                final AccountProfile profile = readProfile(row);
                final int count = JsonFields.requiredInt(row, "workouts_this_month");
                final JsonElement date = row.get("last_workout_date");
                if (date == null) {
                    throw new FollowingRequestFailed();
                }
                final Optional<LocalDate> lastWorkout = date.isJsonNull() ? Optional.empty()
                        : Optional.of(JsonFields.requiredDate(row, "last_workout_date"));
                summaries.add(new FollowingAccountSummary(profile, count, lastWorkout));
            }
        } catch (IllegalArgumentException ignored) {
            throw new FollowingRequestFailed();
        }
        return List.copyOf(summaries);
    }

    @Override
    public Optional<AccountProfile> findByUsername(UUID viewerId, String username) throws FollowingRequestFailed {
        final JsonObject body = new JsonObject();
        body.addProperty("target_username", username);
        final var rows = readRows(post(viewerId, "/rest/v1/rpc/find_follow_profile", body));
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        final AccountProfile match = readProfile(object(rows.get(0)));
        if (rows.size() != 1 || !username.equals(match.username())) {
            throw new FollowingRequestFailed();
        }
        return Optional.of(match);
    }

    @Override
    public SaveResult save(Follow follow) throws FollowingRequestFailed {
        final JsonObject body = new JsonObject();
        body.addProperty("followed_id", follow.followedId().toString());
        final HttpResponse<String> response = post(follow.followerId(), "/rest/v1/follows", body);
        if (response.statusCode() == 201) {
            return SaveResult.SAVED;
        }
        if (response.statusCode() == 409 && "23505".equals(string(object(parse(response.body())), "code"))) {
            return SaveResult.ALREADY_FOLLOWING;
        }
        throw new FollowingRequestFailed();
    }

    @Override
    public void delete(UUID viewerId, UUID followedId) throws DeleteFailed {
        final String token = session.accessTokenFor(viewerId).orElseThrow(DeleteFailed::new);
        final String path = "/rest/v1/follows?follower_id=eq." + viewerId + "&followed_id=eq." + followedId;
        try {
            // PostgREST returns 204 even when no row matches, so a retry can succeed after a lost response.
            if (client.delete(path, token).statusCode() != 204) {
                throw new DeleteFailed();
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
            throw new DeleteFailed();
        } catch (IOException ignored) {
            throw new DeleteFailed();
        }
    }

    private HttpResponse<String> post(UUID viewerId, String path, JsonObject body) throws FollowingRequestFailed {
        final String token = session.accessTokenFor(viewerId).orElseThrow(FollowingRequestFailed::new);
        try {
            return client.post(path, body, token);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
            throw new FollowingRequestFailed();
        } catch (IOException ignored) {
            throw new FollowingRequestFailed();
        }
    }

    private static JsonArray readRows(HttpResponse<String> response) throws FollowingRequestFailed {
        final JsonElement rows = parse(response.body());
        if (response.statusCode() != 200 || rows == null || !rows.isJsonArray()) {
            throw new FollowingRequestFailed();
        }
        return rows.getAsJsonArray();
    }

    private static AccountProfile readProfile(JsonObject row) throws FollowingRequestFailed {
        final UUID userId = id(row);
        final String username = string(row, "username");
        final String displayName = string(row, "display_name");
        if (userId == null || !User.isValidUsername(username) || !User.isValidDisplayName(displayName)) {
            throw new FollowingRequestFailed();
        }
        return new AccountProfile(userId, username, displayName);
    }
}
