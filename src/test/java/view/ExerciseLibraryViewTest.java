package view;

import data_access.InMemoryExerciseSearch;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesPresenter;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.Test;
import use_case.search_exercises.SearchExercisesInteractor;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/** Drives the Exercise Library page with the real search use case over the built-in exercise library. */
class ExerciseLibraryViewTest {
    private final ViewManagerModel navigation = new ViewManagerModel(HomeViewModel.VIEW_NAME);
    private final SearchExercisesViewModel model = new SearchExercisesViewModel();
    private ExerciseLibraryView page;

    @Test
    void filtersShowMatchesAndDetailsUntilThePageIsLeft() throws Exception {
        final PageResponses responses = new PageResponses(() -> 0, (generation, request) -> request.run());
        final SearchExercisesController controller = new SearchExercisesController(new SearchExercisesInteractor(
                new InMemoryExerciseSearch(), new SearchExercisesPresenter(model, responses::publish)));
        onEdt(() -> {
            page = new ExerciseLibraryView(model, controller, navigation, responses);
            navigation.setState(SearchExercisesViewModel.VIEW_NAME);
            combo("Body part").setSelectedItem("Waist");
            combo("Equipment").setSelectedItem("Body Weight");
            button(page, "Search").doClick(0);
        });
        await(() -> button(page, "Search").isEnabled() && results().getRowCount() > 0);
        onEdt(() -> {
            assertEquals("Results (1)", label(page, "Results heading").getText());
            assertEquals("Crunch", results().getValueAt(0, 0));
            results().setRowSelectionInterval(0, 0);
            assertEquals("Crunch", label(page, "Exercise name").getText());
            assertEquals("Waist · Body Weight · Isolation", label(page, "Exercise summary").getText());
            // The built-in library has no steps
            assertEquals(ExerciseSearchPanel.NO_STEPS, details().getText());

            navigation.setState(HomeViewModel.VIEW_NAME);
            assertEquals(0, results().getRowCount());
            assertEquals("", details().getText());
            assertEquals(ExerciseSearchPanel.NOTHING_PICKED, label(page, "Exercise name").getText());
        });
    }

    @SuppressWarnings("unchecked")
    private JComboBox<String> combo(String labelText) {
        return (JComboBox<String>) find(page, JLabel.class,
                label -> labelText.equals(label.getText())).getLabelFor();
    }

    private JTable results() {
        return find(page, JTable.class, table -> "Exercise results".equals(table.getName()));
    }

    private JTextArea details() {
        return find(page, JTextArea.class, area -> "Exercise details".equals(area.getName()));
    }
}
