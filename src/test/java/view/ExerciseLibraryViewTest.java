package view;

import data_access.InMemoryExerciseSearch;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanController;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanPresenter;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanViewModel;
import interface_adapter.exercise_media.ExerciseMediaController;
import interface_adapter.exercise_media.ExerciseMediaPresenter;
import interface_adapter.exercise_media.ExerciseMediaViewModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.ListPlansPresenter;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesPresenter;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.Test;
import use_case.add_exercise_to_plan.AddExerciseToPlanInputData;
import use_case.add_exercise_to_plan.AddExerciseToPlanOutputData;
import use_case.list_plans.ListPlansOutputData;
import use_case.search_exercises.SearchExercisesInteractor;
import use_case.show_exercise_media.ExerciseMediaDataAccessInterface;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;
import use_case.show_exercise_media.ShowExerciseMediaInteractor;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    private static final UUID PUSH_DAY = UUID.randomUUID();

    private final List<AddExerciseToPlanInputData> added = new ArrayList<>();
    private List<ListPlansOutputData.PlanSummary> userPlans =
            List.of(new ListPlansOutputData.PlanSummary(PUSH_DAY, "Push Day", 1));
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
            assertEquals("Crunch", title().getText());
            assertEquals("Waist · Body Weight · Isolation", label(page, "Exercise summary").getText());
            // The built-in library has no steps
            assertEquals(ExerciseSearchPanel.NO_STEPS, details().getText());
        });
        await(() -> picture().getIcon() != null);

        onEdt(() -> {
            navigation.setState(HomeViewModel.VIEW_NAME);
            assertEquals(0, results().getRowCount());
            assertEquals("", details().getText());
            assertEquals(ExerciseSearchPanel.NOTHING_PICKED, title().getText());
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
            assertEquals("Crunch", title().getText());
        });
    }

    @Test
    void addsThePickedExerciseToTheChosenPlan() throws Exception {
        final byte[] gif = tinyGif();
        openPage(exerciseId -> gif);
        searchForTheCrunch();
        onEdt(() -> {
            assertEquals("Push Day", planBox().getSelectedItem());
            assertFalse(button(page, "Add").isEnabled());
            results().setRowSelectionInterval(0, 0);
            button(page, "Add").doClick(0);
        });
        await(() -> "Added Crunch to Push Day.".equals(label(page, "Add to plan status").getText()));
        assertEquals(List.of(new AddExerciseToPlanInputData(PUSH_DAY, "bw-crunch")), added);
    }

    @Test
    void withoutPlansAddIsOffAndSaysWhy() throws Exception {
        userPlans = List.of();
        final byte[] gif = tinyGif();
        openPage(exerciseId -> gif);
        searchForTheCrunch();
        onEdt(() -> {
            results().setRowSelectionInterval(0, 0);
            assertFalse(planBox().isEnabled());
            assertFalse(button(page, "Add").isEnabled());
            assertEquals(ExerciseLibraryView.NO_PLANS, label(page, "Add to plan status").getText());
        });
    }

    private void openPage(ExerciseMediaDataAccessInterface media) throws Exception {
        final PageResponses responses = new PageResponses(() -> 0, (generation, request) -> request.run());
        final SearchExercisesController controller = new SearchExercisesController(new SearchExercisesInteractor(
                new InMemoryExerciseSearch(), new SearchExercisesPresenter(model, responses::publish)));
        final ExerciseMediaViewModel mediaModel = new ExerciseMediaViewModel();
        final ExerciseMediaController mediaController = new ExerciseMediaController(
                new ShowExerciseMediaInteractor(media, new ExerciseMediaPresenter(mediaModel)));
        final PlansViewModel plansModel = new PlansViewModel();
        final ListPlansPresenter plansPresenter = new ListPlansPresenter(plansModel, responses::publish);
        final ListPlansController listPlans = new ListPlansController(
                () -> plansPresenter.prepareSuccessView(new ListPlansOutputData(userPlans)));
        final AddExerciseToPlanViewModel addModel = new AddExerciseToPlanViewModel();
        final AddExerciseToPlanPresenter addPresenter = new AddExerciseToPlanPresenter(addModel, responses::publish);
        final AddExerciseToPlanController add = new AddExerciseToPlanController(input -> {
            added.add(input);
            addPresenter.prepareSuccessView(new AddExerciseToPlanOutputData(input.planId(), "Push Day", "Crunch", 2));
        });
        onEdt(() -> {
            page = new ExerciseLibraryView(model, controller, mediaModel, mediaController, plansModel, listPlans,
                    addModel, add, navigation, responses);
            navigation.setState(SearchExercisesViewModel.VIEW_NAME);
        });
    }

    private void searchForTheCrunch() throws Exception {
        // Opening the page loads the user's plans first, with the form off meanwhile
        await(() -> button(page, "Search").isEnabled());
        onEdt(() -> {
            combo("Body part").setSelectedItem("Waist");
            combo("Equipment").setSelectedItem("Body Weight");
            button(page, "Search").doClick(0);
        });
        await(() -> button(page, "Search").isEnabled() && results().getRowCount() > 0);
    }

    // Two frames, like WorkoutX's GIFs: Swing reports an animated GIF as ABORTED even when it loaded fine
    private static byte[] tinyGif() throws IOException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(out);
            writer.prepareWriteSequence(null);
            for (int type : new int[] {BufferedImage.TYPE_INT_RGB, BufferedImage.TYPE_INT_ARGB}) {
                writer.writeToSequence(new IIOImage(new BufferedImage(4, 4, type), null, null), null);
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    @SuppressWarnings("unchecked")
    private JComboBox<String> combo(String labelText) {
        return (JComboBox<String>) find(page, JLabel.class,
                label -> labelText.equals(label.getText()) && label.getLabelFor() != null).getLabelFor();
    }

    private JTable results() {
        return find(page, JTable.class, table -> "Exercise results".equals(table.getName()));
    }

    private JTextArea details() {
        return find(page, JTextArea.class, area -> "Exercise details".equals(area.getName()));
    }

    @SuppressWarnings("unchecked")
    private JComboBox<String> planBox() {
        return find(page, JComboBox.class, box -> "Plan to add to".equals(box.getName()));
    }

    private JTextArea title() {
        return find(page, JTextArea.class, area -> "Exercise name".equals(area.getName()));
    }

    private JLabel picture() {
        return label(page, "Exercise image");
    }
}
