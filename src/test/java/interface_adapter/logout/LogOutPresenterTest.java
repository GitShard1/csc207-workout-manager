package interface_adapter.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeState;
import interface_adapter.home.HomeViewModel;
import interface_adapter.login.LogInState;
import interface_adapter.login.LogInViewModel;
import org.junit.jupiter.api.Test;
import use_case.account.AccountProfile;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogOutPresenterTest {
    private final ViewManagerModel viewManager = new ViewManagerModel(HomeViewModel.VIEW_NAME);
    private final LogInViewModel logIn = new LogInViewModel();
    private final HomeViewModel home = new HomeViewModel();
    private final LogOutPresenter presenter = new LogOutPresenter(viewManager, logIn, home);

    @Test
    void clearsTheProfileAndReturnsToLogIn() {
        home.showSignedIn(new AccountProfile(UUID.randomUUID(), "sam_1", "Sam"));

        presenter.prepareSuccessView();

        assertEquals(HomeState.empty(), home.getState());
        assertEquals(new LogInState(null, "You’re signed out."), logIn.getState());
        assertEquals(LogInViewModel.VIEW_NAME, viewManager.getState());
    }

    @Test
    void expiredSessionReturnsToLogInSayingWhy() {
        home.showSignedIn(new AccountProfile(UUID.randomUUID(), "sam_1", "Sam"));

        presenter.prepareSessionExpiredView();

        assertEquals(HomeState.empty(), home.getState());
        assertEquals(new LogInState(null, "Your session expired. Log in again."), logIn.getState());
        assertEquals(LogInViewModel.VIEW_NAME, viewManager.getState());
    }
}
