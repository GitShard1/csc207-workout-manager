package interface_adapter.home;

import org.junit.jupiter.api.Test;
import use_case.load_home.LoadHomeOutputData;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadHomePresenterTest {
    private final HomeViewModel viewModel = new HomeViewModel();
    private final LoadHomePresenter presenter = new LoadHomePresenter(viewModel);

    @Test
    void successShowsTheNumbersWordedForTheScreenTest() {
        viewModel.setState(new HomeState("Signed in as Jirat", "@jirat"));

        presenter.prepareSuccessView(new LoadHomeOutputData(8, 6, 24850, 22850.4, List.of(
                new LoadHomeOutputData.RecentWorkout(LocalDate.of(2026, 11, 7), "Lower body A", 5, 4280)),
                0, List.of()));

        HomeState state = viewModel.getState();
        assertEquals("8", state.summary().workoutsThisMonth());
        assertEquals("+2 from last month", state.summary().workoutsChange());
        assertEquals("24850 kg", state.summary().volumeThisMonth());
        assertEquals("+2000 kg from last month", state.summary().volumeChange());
        assertEquals(List.of(new HomeState.RecentWorkoutRow("Nov 7", "Lower body A", "5", "4280 kg")),
                state.summary().recentWorkouts());

        // Still the same person
        assertEquals("Signed in as Jirat", state.signedInAs());
        assertNull(state.error());
    }

    @Test
    void personalRecordsGetATitleWithTheCountAndOneCardEachTest() {
        presenter.prepareSuccessView(new LoadHomeOutputData(3, 2, 900, 800, List.of(), 7, List.of(
                new LoadHomeOutputData.PersonalRecord("Bench press", 65, 62.5, LocalDate.of(2026, 11, 5)))));

        HomeState.Summary summary = viewModel.getState().summary();
        assertEquals("Personal records this month (7)", summary.personalRecordsTitle());

        // A single lift keeps its decimals, unlike the rounded totals
        assertEquals(List.of(new HomeState.PersonalRecordCard("Bench press", "65 kg", "Nov 5, up from 62.5 kg")),
                summary.personalRecords());
    }

    @Test
    void fewerThanLastMonthAndNoChangeTest() {
        presenter.prepareSuccessView(new LoadHomeOutputData(1, 3, 500, 500, List.of(), 0, List.of()));

        assertEquals("-2 from last month", viewModel.getState().summary().workoutsChange());
        assertEquals("Same as last month", viewModel.getState().summary().volumeChange());
        assertTrue(viewModel.getState().summary().recentWorkouts().isEmpty());
    }

    @Test
    void failKeepsWhoIsSignedInAndShowsTheErrorTest() {
        viewModel.setState(new HomeState("Signed in as Jirat", "@jirat"));

        presenter.prepareFailView("Couldn't load your dashboard right now. Please try again.");

        assertEquals("Signed in as Jirat", viewModel.getState().signedInAs());
        assertEquals("Couldn't load your dashboard right now. Please try again.", viewModel.getState().error());
    }

    @Test
    void aNewSummaryClearsAnOldErrorTest() {
        presenter.prepareFailView("Couldn't load your dashboard right now. Please try again.");

        presenter.prepareSuccessView(new LoadHomeOutputData(0, 0, 0, 0, List.of(), 0, List.of()));

        assertNull(viewModel.getState().error());
        assertEquals("0 kg", viewModel.getState().summary().volumeThisMonth());
    }
}
