package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanController;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanState;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanViewModel;
import interface_adapter.exercise_media.ExerciseMediaController;
import interface_adapter.exercise_media.ExerciseMediaState;
import interface_adapter.exercise_media.ExerciseMediaViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.PlansState;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesState;
import interface_adapter.search_exercises.SearchExercisesViewModel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The View for Find an Exercise: search the exercise library, read about any result, watch its animation and add it
 * to one of the user's plans.
 */
public final class ExerciseLibraryView extends JPanel {
    static final String SUBTITLE = "Search exercises by muscle group and equipment · data from WorkoutX";
    static final String NO_PICTURE_YET = "Pick an exercise to see it in motion.";
    static final String LOADING_PICTURE = "Loading picture...";
    static final String PICTURE_FAILED = "Couldn't load the picture.";
    static final String NO_PLANS = "Make a plan on Workout Plans first.";
    static final String ADD_FAILED = "Something went wrong. Please try again.";
    private static final Color ADDED_TEXT = new Color(0x2E6B3F);
    private static final Color ERROR_TEXT = new Color(0xB3261E);

    // WorkoutX GIFs are square, 360 px; the box grows with the details card between these sizes
    private static final int MIN_PICTURE_SIZE = 140;
    private static final int MAX_PICTURE_SIZE = 360;
    private static final int PICTURE_MARGIN = 10;
    // At most this share of the details card's height, so the steps keep room
    private static final double PICTURE_HEIGHT_SHARE = 0.35;

    private final ExerciseSearchPanel search;
    private final PageCalls calls;
    private final PageResponses responses;
    private final ExerciseMediaController mediaController;
    private final JLabel picture = new JLabel(NO_PICTURE_YET, SwingConstants.CENTER);
    private final AddExerciseToPlanController addController;
    private final ListPlansController listPlansController;
    private final JComboBox<String> planBox = new JComboBox<>();
    private final JButton addButton = new JButton("Add");
    private final JLabel addStatus = new JLabel(" ");

    // The plans in the dropdown, in the same order, to get the chosen plan's ID
    private List<PlansState.PlanItem> shownPlans = List.of();
    private boolean busy;

    // The exercise the picture box is showing or loading, so a late answer for an earlier pick is ignored
    private String pictureFor;
    // The animation on show at full size, kept so the box can rescale it when it grows or shrinks
    private Image animation;
    private int pictureSize = MIN_PICTURE_SIZE;

    /**
     * Builds the page.
     *
     * @param viewModel        the search results and selection
     * @param controller       runs Search Exercises; its presenter should publish through {@code responses}
     * @param mediaViewModel   the picked exercise's animation
     * @param mediaController  runs Show Exercise Media
     * @param plansViewModel   the user's plans for the Add to plan dropdown; its own instance, not the Workout
     *                         Plans page's
     * @param listPlans        loads those plans; its presenter should publish through {@code responses}
     * @param addViewModel     the result of Add to plan
     * @param addController    runs Add Exercise to Plan; its presenter should publish through {@code responses}
     * @param viewManagerModel tells the page when it is opened and left
     * @param responses        drops answers that arrive after the user signed out
     */
    public ExerciseLibraryView(SearchExercisesViewModel viewModel, SearchExercisesController controller,
                               ExerciseMediaViewModel mediaViewModel, ExerciseMediaController mediaController,
                               PlansViewModel plansViewModel, ListPlansController listPlans,
                               AddExerciseToPlanViewModel addViewModel, AddExerciseToPlanController addController,
                               ViewManagerModel viewManagerModel, PageResponses responses) {
        super(new BorderLayout(0, 14));
        this.responses = responses;
        this.mediaController = mediaController;
        this.listPlansController = listPlans;
        this.addController = addController;
        setBorder(new EmptyBorder(16, 20, 16, 20));
        add(buildHeader(), BorderLayout.NORTH);

        search = new ExerciseSearchPanel(viewModel, controller, this::runSearch);
        search.setDetailsHeader(buildPicture());
        search.setDetailsFooter(buildAddToPlan());
        search.onSelectionChange(() -> {
            showPictureOfSelection();
            updateAddButton();
        });
        add(search, BorderLayout.CENTER);

        // Results and plans are cleared when the page is left, so the next account starts from nothing
        final Runnable reset = () -> {
            viewModel.setState(SearchExercisesState.empty());
            plansViewModel.setState(PlansState.empty());
            addViewModel.setState(AddExerciseToPlanState.empty());
        };
        calls = new PageCalls(SearchExercisesViewModel.VIEW_NAME, viewManagerModel, this::setBusy,
                () -> {
                    search.focusNameField();
                    loadPlans();
                }, reset, reset);

        mediaViewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> renderPicture((ExerciseMediaState) event.getNewValue())));
        plansViewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                renderPlans((PlansState) event.getNewValue());
            }
        }));
        addViewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                renderAdded((AddExerciseToPlanState) event.getNewValue());
            }
        }));
        addButton.addActionListener(event -> addSelectedExercise());
        renderPlans(plansViewModel.getState());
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
        setPictureBoxSize();
        picture.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                fitPicture();
            }
        });
        return picture;
    }

    private JPanel buildAddToPlan() {
        final JPanel addToPlan = new JPanel(new BorderLayout(8, 4));
        addToPlan.setOpaque(false);
        final JLabel heading = new JLabel("Add to plan");
        heading.setLabelFor(planBox);
        addToPlan.add(heading, BorderLayout.NORTH);
        planBox.setName("Plan to add to");
        addToPlan.add(planBox, BorderLayout.CENTER);
        addToPlan.add(addButton, BorderLayout.EAST);
        addStatus.setName("Add to plan status");
        addToPlan.add(addStatus, BorderLayout.SOUTH);
        planBox.addActionListener(event -> updateAddButton());
        return addToPlan;
    }

    private void runSearch(Runnable controllerCall) {
        calls.run(controllerCall, search::showFailure, responses);
    }

    private void loadPlans() {
        calls.load(() -> calls.run(listPlansController::execute, () -> showAddResult(ADD_FAILED, false), responses));
    }

    private void addSelectedExercise() {
        final SearchExercisesState.ExerciseRow exercise = search.selectedExercise();
        final int planIndex = planBox.getSelectedIndex();
        if (exercise == null || planIndex < 0 || planIndex >= shownPlans.size()) {
            return;
        }
        final String exerciseId = exercise.getExerciseId();
        final UUID planId = shownPlans.get(planIndex).getPlanId();
        showAddResult(" ", true);
        calls.run(() -> addController.execute(planId, exerciseId), () -> showAddResult(ADD_FAILED, false),
                responses);
    }

    private void setBusy(boolean nowBusy) {
        busy = nowBusy;
        search.setBusy(busy);
        planBox.setEnabled(!busy && !shownPlans.isEmpty());
        updateAddButton();
    }

    private void updateAddButton() {
        addButton.setEnabled(!busy && search.selectedExercise() != null
                && planBox.getSelectedIndex() >= 0 && planBox.getSelectedIndex() < shownPlans.size());
    }

    private void renderPlans(PlansState state) {
        final int previous = planBox.getSelectedIndex();
        shownPlans = state.getPlans();
        planBox.removeAllItems();
        for (PlansState.PlanItem plan : shownPlans) {
            planBox.addItem(plan.getName());
        }
        if (!shownPlans.isEmpty()) {
            planBox.setSelectedIndex(previous >= 0 && previous < shownPlans.size() ? previous : 0);
        }
        planBox.setEnabled(!busy && !shownPlans.isEmpty());

        if (state.getError() != null) {
            showAddResult(state.getError(), false);
        } else {
            showAddResult(shownPlans.isEmpty() ? NO_PLANS : " ", false);
        }
        updateAddButton();
    }

    private void renderAdded(AddExerciseToPlanState state) {
        showAddResult(state.message() == null ? " " : state.message(), state.added());
    }

    private void showAddResult(String message, boolean added) {
        addStatus.setText(message);
        addStatus.setForeground(added ? ADDED_TEXT : ERROR_TEXT);
    }

    private void showPictureOfSelection() {
        final SearchExercisesState.ExerciseRow selected = search.selectedExercise();
        final String exerciseId = selected == null ? null : selected.getExerciseId();
        if (Objects.equals(exerciseId, pictureFor)) {
            return;
        }

        pictureFor = exerciseId;
        picture.setIcon(null);
        animation = null;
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

    // The box's width follows the details card; its height is set from that width, up to a share of the card
    private void fitPicture() {
        final int byWidth = picture.getWidth() - 2 * PICTURE_MARGIN;
        final int byHeight = (int) (picture.getParent().getHeight() * PICTURE_HEIGHT_SHARE);
        final int size = Math.max(MIN_PICTURE_SIZE, Math.min(MAX_PICTURE_SIZE, Math.min(byWidth, byHeight)));
        if (size != pictureSize) {
            pictureSize = size;
            setPictureBoxSize();
            picture.revalidate();
            showAnimation();
        }
    }

    private void setPictureBoxSize() {
        picture.setPreferredSize(new Dimension(pictureSize + 2 * PICTURE_MARGIN, pictureSize + 2 * PICTURE_MARGIN));
    }

    private void showAnimation() {
        if (animation != null) {
            // A scaled GIF keeps animating
            picture.setIcon(new ImageIcon(animation.getScaledInstance(pictureSize, pictureSize, Image.SCALE_DEFAULT)));
        }
    }

    private void renderPicture(ExerciseMediaState state) {
        if (state.exerciseId() == null || !state.exerciseId().equals(pictureFor)) {
            return;
        }

        final ImageIcon loaded = state.animation() == null ? null : new ImageIcon(state.animation());
        // Not getImageLoadStatus(): Swing reports an animated GIF as ABORTED even after it loaded fine
        if (loaded == null || loaded.getIconWidth() <= 0) {
            picture.setIcon(null);
            animation = null;
            picture.setText(state.message() == null ? PICTURE_FAILED : state.message());
            return;
        }

        picture.setText(null);
        animation = loaded.getImage();
        showAnimation();
    }
}
