package view;

import data_access.InMemoryExerciseSearch;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.exercise_media.ExerciseMediaController;
import interface_adapter.exercise_media.ExerciseMediaPresenter;
import interface_adapter.exercise_media.ExerciseMediaViewModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesPresenter;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.Test;
import use_case.search_exercises.SearchExercisesInteractor;
import use_case.show_exercise_media.ExerciseMediaDataAccessInterface;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;
import use_case.show_exercise_media.ShowExerciseMediaInteractor;

import javax.imageio.ImageIO;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/**
 * Drives the Exercise Library page with the real search use case over the built-in exercise library, and a fake
 * media source in place of WorkoutX.
 */
class ExerciseLibraryViewTest {
    private final ViewManagerModel navigation = new ViewManagerModel(HomeViewModel.VIEW_NAME);
    private final SearchExercisesViewModel model = new SearchExercisesViewModel();
    private ExerciseLibraryView page;

    @Test
    void filtersShowMatchesDetailsAndPictureUntilThePageIsLeft() throws Exception {
        final byte[] gif = tinyGif();
        openPage(exerciseId -> gif);
        searchForTheCrunch();
        onEdt(() -> {
            assertEquals("Results (1)", label(page, "Results heading").getText());
            assertEquals("Crunch", results().getValueAt(0, 0));
            assertEquals("Isolation", results().getValueAt(0, 3));
            results().setRowSelectionInterval(0, 0);
            assertEquals("Crunch", label(page, "Exercise name").getText());
            assertEquals("Waist · Body Weight · Isolation", label(page, "Exercise summary").getText());
            // The built-in library has no steps
            assertEquals(ExerciseSearchPanel.NO_STEPS, details().getText());
        });
        await(() -> picture().getIcon() != null);

        onEdt(() -> {
            navigation.setState(HomeViewModel.VIEW_NAME);
            assertEquals(0, results().getRowCount());
            assertEquals("", details().getText());
            assertEquals(ExerciseSearchPanel.NOTHING_PICKED, label(page, "Exercise name").getText());
            assertNull(picture().getIcon());
            assertEquals(ExerciseLibraryView.NO_PICTURE_YET, picture().getText());
        });
    }

    @Test
    void missingPictureSaysSoAndKeepsTheDetails() throws Exception {
        openPage(exerciseId -> {
            throw new ExerciseMediaUnavailableException("offline", null);
        });
        searchForTheCrunch();
        onEdt(() -> results().setRowSelectionInterval(0, 0));

        await(() -> "No picture for this exercise.".equals(picture().getText()));
        onEdt(() -> {
            assertNull(picture().getIcon());
            assertEquals("Crunch", label(page, "Exercise name").getText());
        });
    }

    private void openPage(ExerciseMediaDataAccessInterface media) throws Exception {
        final PageResponses responses = new PageResponses(() -> 0, (generation, request) -> request.run());
        final SearchExercisesController controller = new SearchExercisesController(new SearchExercisesInteractor(
                new InMemoryExerciseSearch(), new SearchExercisesPresenter(model, responses::publish)));
        final ExerciseMediaViewModel mediaModel = new ExerciseMediaViewModel();
        final ExerciseMediaController mediaController = new ExerciseMediaController(
                new ShowExerciseMediaInteractor(media, new ExerciseMediaPresenter(mediaModel)));
        onEdt(() -> {
            page = new ExerciseLibraryView(model, controller, mediaModel, mediaController, navigation, responses);
            navigation.setState(SearchExercisesViewModel.VIEW_NAME);
        });
    }

    private void searchForTheCrunch() throws Exception {
        onEdt(() -> {
            combo("Body part").setSelectedItem("Waist");
            combo("Equipment").setSelectedItem("Body Weight");
            button(page, "Search").doClick(0);
        });
        await(() -> button(page, "Search").isEnabled() && results().getRowCount() > 0);
    }

    private static byte[] tinyGif() throws IOException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "gif", bytes);
        return bytes.toByteArray();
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

    private JLabel picture() {
        return label(page, "Exercise image");
    }
}
