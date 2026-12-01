package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.exercise_media.ExerciseMediaController;
import interface_adapter.exercise_media.ExerciseMediaState;
import interface_adapter.exercise_media.ExerciseMediaViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.MediaTracker;
import java.util.Objects;

/**
 * The View for Find an Exercise: search the exercise library, read about any result and watch its animation.
 */
public final class ExerciseLibraryView extends JPanel {
    static final String SUBTITLE = "Search exercises by muscle group and equipment · data from WorkoutX";
    static final String NO_PICTURE_YET = "Pick an exercise to see it in motion.";
    static final String LOADING_PICTURE = "Loading picture...";
    static final String PICTURE_FAILED = "Couldn't load the picture.";

    // WorkoutX GIFs are square
    private static final int PICTURE_SIZE = 180;

    private final ExerciseSearchPanel search;
    private final PageCalls calls;
    private final PageResponses responses;
    private final ExerciseMediaController mediaController;
    private final JLabel picture = new JLabel(NO_PICTURE_YET, SwingConstants.CENTER);

    // The exercise the picture box is showing or loading, so a late answer for an earlier pick is ignored
    private String pictureFor;

    /**
     * Builds the page.
     *
     * @param viewModel        the search results and selection
     * @param controller       runs Search Exercises; its presenter should publish through {@code responses}
     * @param mediaViewModel   the picked exercise's animation
     * @param mediaController  runs Show Exercise Media
     * @param viewManagerModel tells the page when it is opened and left
     * @param responses        drops search results that arrive after the user signed out
     */
    public ExerciseLibraryView(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                               ExerciseMediaViewModel mediaViewModel, ExerciseMediaController mediaController,
                               ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout(0, 14));
        this.responses = responses;
        this.mediaController = mediaController;
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(buildHeader(), BorderLayout.NORTH);

        search = new ExerciseSearchPanel(viewModel, controller, this::runSearch);
        search.setDetailsHeader(buildPicture());
        search.onSelectionChange(this::showPictureOfSelection);
        add(search, BorderLayout.CENTER);

        // Results are cleared when the page is left, so the next account starts from an empty search
        final Runnable reset = () -> viewModel.setState(SearchExercisesState.empty());
        calls = new PageCalls(SearchExercisesViewModel.VIEW_NAME, viewManagerModel, search::setBusy,
                search::focusNameField, reset, reset);

        mediaViewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> renderPicture((ExerciseMediaState) event.getNewValue())));
    }

    private static JPanel buildHeader() {
        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        final JLabel title = new JLabel(SearchExercisesViewModel.TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 8));
        final JLabel subtitle = new JLabel(SUBTITLE);
        subtitle.setForeground(Color.GRAY);
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        return header;
    }

    private JLabel buildPicture() {
        picture.setName("Exercise image");
        picture.setForeground(Color.GRAY);
        picture.setOpaque(true);
        picture.setBackground(new Color(0xF2F3F2));
        picture.setBorder(BorderFactory.createDashedBorder(Color.LIGHT_GRAY, 4, 3));
        picture.setPreferredSize(new Dimension(PICTURE_SIZE + 20, PICTURE_SIZE + 20));
        return picture;
    }

    private void runSearch(Runnable controllerCall) {
        calls.run(controllerCall, search::showFailure, responses);
    }

    private void showPictureOfSelection() {
        final SearchExercisesState.ExerciseRow selected = search.selectedExercise();
        final String exerciseId = selected == null ? null : selected.getExerciseId();
        if (Objects.equals(exerciseId, pictureFor)) {
            return;
        }

        pictureFor = exerciseId;
        picture.setIcon(null);
        if (exerciseId == null) {
            picture.setText(NO_PICTURE_YET);
            return;
        }
        picture.setText(LOADING_PICTURE);
        SwingThreads.inBackground(() -> mediaController.execute(exerciseId), () -> {
            if (exerciseId.equals(pictureFor)) {
                picture.setText(PICTURE_FAILED);
            }
        }, () -> { });
    }

    private void renderPicture(ExerciseMediaState state) {
        if (state.exerciseId() == null || !state.exerciseId().equals(pictureFor)) {
            return;
        }

        final ImageIcon animation = state.animation() == null ? null : new ImageIcon(state.animation());
        if (animation == null || animation.getImageLoadStatus() != MediaTracker.COMPLETE) {
            picture.setIcon(null);
            picture.setText(state.message() == null ? PICTURE_FAILED : state.message());
            return;
        }

        // A scaled GIF keeps animating
        picture.setText(null);
        picture.setIcon(new ImageIcon(
                animation.getImage().getScaledInstance(PICTURE_SIZE, PICTURE_SIZE, Image.SCALE_DEFAULT)));
    }
}
