package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.build_ai_plan.BuildAiPlanPresenter;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.CreatePlanPresenter;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.EditPlanPresenter;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.OpenPlanPresenter;
import interface_adapter.plan_editor.PlanEditorState;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.Test;
import use_case.build_ai_plan.BuildAiPlanOutputData;
import use_case.create_plan.CreatePlanInputData;
import use_case.create_plan.CreatePlanOutputData;
import use_case.edit_plan.EditPlanInputBoundary;
import use_case.edit_plan.EditPlanInputData;
import use_case.edit_plan.EditPlanOutputData;
import use_case.open_plan.OpenPlanOutputData;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the real plan editor view, view model and presenters, with the use cases replaced by scripted responses. */
class PlanEditorViewTest {
    private static final int NUMBER_COLUMN = 0;
    private static final int NAME_COLUMN = 1;
    private static final int SETS_COLUMN = 2;
    private static final int REPS_COLUMN = 3;
    private static final int WEIGHT_COLUMN = 4;

    private static final UUID PLAN_ID = UUID.randomUUID();
    private static final OpenPlanOutputData OPEN_PUSH_DAY = new OpenPlanOutputData(PLAN_ID, "Push Day", List.of(
            new OpenPlanOutputData.ExerciseEntry("0025", "Barbell Bench Press", 3, 8, 60.0),
            new OpenPlanOutputData.ExerciseEntry("0043", "Barbell Squat", 5, 5, 100.0)));

    private final ViewManagerModel viewManagerModel = new ViewManagerModel(HomeViewModel.VIEW_NAME);
    private final PlanEditorViewModel viewModel = new PlanEditorViewModel();
    private final EditPlanPresenter editPresenter = new EditPlanPresenter(viewModel, viewManagerModel);
    private final CreatePlanPresenter createPresenter = new CreatePlanPresenter(viewModel, viewManagerModel);
    private final ScriptedEditPlan editPlan = new ScriptedEditPlan(editPresenter);
    private final EditPlanController editController = new EditPlanController(editPlan);
    private final OpenPlanPresenter openPresenter = new OpenPlanPresenter(viewModel, viewManagerModel);
    private final PageResponses responses = new PageResponses(() -> 0, (generation, request) -> request.run());
    private final SearchExercisesViewModel searchViewModel = new SearchExercisesViewModel();
    private final SearchExercisesController searchController = new SearchExercisesController(input -> { });

    private volatile UUID openedId;
    private final OpenPlanController openController = new OpenPlanController(request -> {
        openedId = request.planId();
        openPresenter.prepareSuccessView(OPEN_PUSH_DAY);
    });

    private volatile CreatePlanInputData created;
    private boolean discardConfirmed;
    private int discardAsked;
    private PlanEditorView view;

    @Test
    void loadedPlanIsShownTest() throws Exception {
        buildAndLoad();

        onEdt(() -> {
            assertTrue(hasLabel(view, "Edit plan"));
            assertEquals("Push Day", field(view, "Plan name").getText());
            assertEquals("Exercises (2)", label(view, "Exercises heading").getText());
            assertEquals(2, table(view).getModel().getRowCount());
            assertEquals(1, table(view).getModel().getValueAt(0, NUMBER_COLUMN));
            assertEquals("Barbell Bench Press", table(view).getModel().getValueAt(0, NAME_COLUMN));
            assertEquals(3, table(view).getModel().getValueAt(0, SETS_COLUMN));
            assertEquals(60.0, table(view).getModel().getValueAt(0, WEIGHT_COLUMN));
            assertEquals(2, table(view).getModel().getValueAt(1, NUMBER_COLUMN));
            assertEquals("Barbell Squat", table(view).getModel().getValueAt(1, NAME_COLUMN));
            assertEquals(5, table(view).getModel().getValueAt(1, SETS_COLUMN));
            assertEquals(100.0, table(view).getModel().getValueAt(1, WEIGHT_COLUMN));
            assertNull(findOrNull(view, JButton.class, button -> "Delete plan".equals(button.getText())));
        });
        assertEquals(PLAN_ID, openedId);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void ownedPlanSaveFailureKeepsPlanIdentityAndEditsForRetry() throws Exception {
        final var attempts = new AtomicInteger();
        final EditPlanPresenter presenter = new EditPlanPresenter(viewModel, viewManagerModel, responses::publish);
        final EditPlanController controller = new EditPlanController(input -> {
            assertEquals(PLAN_ID, input.planId());
            assertEquals("Edited copy", input.name());
            assertEquals("0025", input.exercises().getFirst().exerciseId());
            assertEquals(4, input.exercises().getFirst().sets());
            if (attempts.getAndIncrement() == 0) {
                presenter.prepareFailView("Could not save your changes.");
            } else {
                presenter.prepareSuccessView(new EditPlanOutputData(input.planId(), input.name(),
                        List.of(new EditPlanOutputData.ExerciseEntry("0025", "Barbell Bench Press", 4, 8, 60.0))));
            }
        });
        onEdt(() -> {
            view = new PlanEditorView(viewModel, new CreatePlanController(request -> { }), controller,
                    viewManagerModel, responses, searchViewModel, searchController);
            viewModel.setState(new PlanEditorState(PLAN_ID, "Push Day", List.of(
                    new PlanEditorState.ExerciseRow("0025", "Barbell Bench Press", 3, 8, 60.0)), null));
            viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
            field(view, "Plan name").setText("Edited copy");
            table(view).getModel().setValueAt(4, 0, SETS_COLUMN);
            button(view, "Save plan").doClick(0);
        });
        await(() -> button(view, "Save plan").isEnabled());
        onEdt(() -> {
            assertEquals("Error: Could not save your changes.", label(view, "Plan editor status").getText());
            assertEquals(PLAN_ID, viewModel.getState().planId());
            assertEquals("Edited copy", field(view, "Plan name").getText());
            assertEquals(4, table(view).getModel().getValueAt(0, SETS_COLUMN));
            button(view, "Save plan").doClick(0);
        });
        await(() -> button(view, "Save plan").isEnabled());
        onEdt(() -> {
            assertEquals("Plan saved.", label(view, "Plan editor status").getText());
            assertEquals("Edited copy", viewModel.getState().name());
            assertEquals(2, attempts.get());
            button(view, "Back to Workout Plans").doClick(0);
            assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
            assertTrue(viewModel.getState().isNewPlan());
        });
    }

    @Test
    void saveSendsTheEditedPlanTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            field(view, "Plan name").setText("  Full Body ");
            table(view).getModel().setValueAt(4, 0, SETS_COLUMN);
            table(view).getModel().setValueAt(null, 0, WEIGHT_COLUMN);
            table(view).setRowSelectionInterval(1, 1);
            button(view, "Move up").doClick(0);
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        assertEquals(new EditPlanInputData(PLAN_ID, "Full Body", List.of(
                new EditPlanInputData.ExerciseEntry("0043", 5, 5, 100.0),
                new EditPlanInputData.ExerciseEntry("0025", 4, 8, null))), editPlan.lastInput);
    }

    @Test
    void moveRenumbersRowsTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            table(view).setRowSelectionInterval(1, 1);
            button(view, "Move up").doClick(0);

            assertEquals("Barbell Squat", table(view).getModel().getValueAt(0, NAME_COLUMN));
            assertEquals(1, table(view).getModel().getValueAt(0, NUMBER_COLUMN));
            assertEquals("Barbell Bench Press", table(view).getModel().getValueAt(1, NAME_COLUMN));
            assertEquals(2, table(view).getModel().getValueAt(1, NUMBER_COLUMN));
            assertEquals(0, table(view).getSelectedRow());
        });
    }

    @Test
    void numberColumnIsNarrowAndCentredTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            final JTable table = table(view);
            table.setSize(600, 200);
            table.doLayout();
            final TableColumn numberColumn = table.getColumnModel().getColumn(NUMBER_COLUMN);
            final TableColumn nameColumn = table.getColumnModel().getColumn(NAME_COLUMN);
            final Component cell = table.prepareRenderer(table.getCellRenderer(0, NUMBER_COLUMN), 0, NUMBER_COLUMN);

            assertEquals(SwingConstants.CENTER, ((JLabel) cell).getHorizontalAlignment());
            assertTrue(numberColumn.getWidth() < nameColumn.getWidth());
        });
    }

    @Test
    void removeDropsTheRowTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            table(view).setRowSelectionInterval(0, 0);
            button(view, "Remove").doClick(0);

            assertEquals("Exercises (1)", label(view, "Exercises heading").getText());
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        assertEquals(1, editPlan.lastInput.exercises().size());
        assertEquals("0043", editPlan.lastInput.exercises().get(0).exerciseId());
    }

    @Test
    void invalidCellStopsSaveTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            table(view).editCellAt(0, SETS_COLUMN);
            ((JTextField) table(view).getEditorComponent()).setText("abc");
            button(view, "Save plan").doClick(0);
        });

        onEdt(() -> {
            assertEquals("Error: Sets and reps must be whole numbers, and weight must be a number.",
                    label(view, "Plan editor status").getText());
            assertTrue(button(view, "Save plan").isEnabled());
        });
        assertNull(editPlan.lastInput);
    }

    @Test
    void failureKeepsWhatWasTypedTest() throws Exception {
        editPlan.response = input -> editPresenter.prepareFailView("Plan name is required.");
        buildAndLoad();
        onEdt(() -> {
            field(view, "Plan name").setText("");
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        onEdt(() -> {
            assertEquals("Error: Plan name is required.", label(view, "Plan editor status").getText());
            assertEquals("", field(view, "Plan name").getText());
            assertEquals(2, table(view).getModel().getRowCount());
        });
    }

    @Test
    void newPlanUsesCreateTest() throws Exception {
        build();
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        onEdt(() -> {
            assertTrue(hasLabel(view, "New plan"));
            assertNull(findOrNull(view, JButton.class, button -> "Delete plan".equals(button.getText())));
            assertEquals("Exercises (0)", label(view, "Exercises heading").getText());
            field(view, "Plan name").setText("Leg Day");
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        assertNotNull(created);
        assertEquals("Leg Day", created.name());
        assertTrue(created.exercises().isEmpty());
        assertNull(editPlan.lastInput);
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void cancelGoesToWorkoutPlansTest() throws Exception {
        build();
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));

        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void cancelBlankNewPlanDoesNotAskTest() throws Exception {
        build();
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));

        assertEquals(0, discardAsked);
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void cancelTypedNewPlanAsksFirstTest() throws Exception {
        build();
        discardConfirmed = false;
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        onEdt(() -> {
            field(view, "Plan name").setText("Leg Day");
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        onEdt(() -> assertEquals("Leg Day", field(view, "Plan name").getText()));
    }

    @Test
    void confirmedDiscardClearsAndGoesToWorkoutPlansTest() throws Exception {
        build();
        discardConfirmed = true;
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        onEdt(() -> {
            field(view, "Plan name").setText("Leg Day");
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
        assertEquals(PlanEditorState.empty(), viewModel.getState());
        onEdt(() -> assertEquals("", field(view, "Plan name").getText()));
    }

    @Test
    void cancelEditedPlanAsksFirstTest() throws Exception {
        buildAndLoad();
        discardConfirmed = false;
        onEdt(() -> {
            field(view, "Plan name").setText("Something else");
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        assertFalse(viewModel.getState().isNewPlan());
        onEdt(() -> {
            assertEquals("Something else", field(view, "Plan name").getText());
            assertEquals(2, table(view).getModel().getRowCount());
        });
    }

    @Test
    void cancelChangedRepsAsksFirstTest() throws Exception {
        buildAndLoad();
        discardConfirmed = false;
        onEdt(() -> {
            table(view).getModel().setValueAt(12, 0, REPS_COLUMN);
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        onEdt(() -> assertEquals(12, table(view).getModel().getValueAt(0, REPS_COLUMN)));
    }

    @Test
    void cancelWithTextThatIsNotANumberAsksFirstTest() throws Exception {
        buildAndLoad();
        discardConfirmed = false;
        onEdt(() -> {
            table(view).editCellAt(0, SETS_COLUMN);
            ((JTextField) table(view).getEditorComponent()).setText("abc");
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void confirmedCancelOfEditedPlanClearsTest() throws Exception {
        buildAndLoad();
        discardConfirmed = true;
        onEdt(() -> {
            field(view, "Plan name").setText("Something else");
            button(view, "Back to Workout Plans").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
        assertEquals(PlanEditorState.empty(), viewModel.getState());
        onEdt(() -> {
            assertEquals("", field(view, "Plan name").getText());
            assertEquals(0, table(view).getModel().getRowCount());
        });
    }

    @Test
    void cancelUnchangedPlanDoesNotAskTest() throws Exception {
        buildAndLoad();
        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));

        assertEquals(0, discardAsked);
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
        assertTrue(viewModel.getState().isNewPlan());
        onEdt(() -> {
            assertEquals("", field(view, "Plan name").getText());
            assertEquals(0, table(view).getModel().getRowCount());
        });
    }

    @Test
    void cancelAfterSavingDoesNotAskTest() throws Exception {
        buildAndLoad();
        onEdt(() -> {
            field(view, "Plan name").setText("Push Day 2");
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));

        assertEquals(0, discardAsked);
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void leavingAnEditedPlanAsksAndStaysWhenRefusedTest() throws Exception {
        buildAndLoad();
        discardConfirmed = false;
        onEdt(() -> {
            table(view).getModel().setValueAt(12, 0, REPS_COLUMN);
            assertFalse(view.confirmLeave());
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        onEdt(() -> assertEquals(12, table(view).getModel().getValueAt(0, REPS_COLUMN)));
    }

    @Test
    void leavingAnEditedPlanConfirmedTest() throws Exception {
        buildAndLoad();
        discardConfirmed = true;
        onEdt(() -> {
            field(view, "Plan name").setText("Something else");
            assertTrue(view.confirmLeave());
        });

        assertEquals(1, discardAsked);

        // The sidebar moves to the next screen, not the view
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
    }

    @Test
    void leavingAnUnchangedPlanDoesNotAskTest() throws Exception {
        buildAndLoad();
        onEdt(() -> assertTrue(view.confirmLeave()));

        assertEquals(0, discardAsked);
    }

    @Test
    void leavingAnAiDraftAsksAndKeepsItWhenRefusedTest() throws Exception {
        buildAndLoadAiDraft();
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        discardConfirmed = false;
        onEdt(() -> assertFalse(view.confirmLeave()));

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        assertTrue(viewModel.getState().isNewPlan());
        assertEquals("AI Push Day", viewModel.getState().name());
        onEdt(() -> {
            assertEquals("AI Push Day", field(view, "Plan name").getText());
            assertEquals(2, table(view).getModel().getRowCount());
        });
    }

    @Test
    void leavingAnAiDraftConfirmedTest() throws Exception {
        buildAndLoadAiDraft();
        discardConfirmed = true;
        onEdt(() -> assertTrue(view.confirmLeave()));

        assertEquals(1, discardAsked);
    }

    @Test
    void leavingANewPlanWithOnlyBlanksDoesNotAskTest() throws Exception {
        build();
        onEdt(() -> {
            field(view, "Plan name").setText("   ");
            assertTrue(view.confirmLeave());
        });

        assertEquals(0, discardAsked);
    }

    @Test
    void sidebarAsksBeforeLeavingAnEditedPlanTest() throws Exception {
        final AtomicReference<ViewManager> views = new AtomicReference<>();
        onEdt(() -> {
            view = new PlanEditorView(viewModel, new CreatePlanController(request -> { }), editController,
                    viewManagerModel, responses, searchViewModel, searchController) {
                @Override
                boolean confirmDiscard() {
                    discardAsked++;
                    return discardConfirmed;
                }
            };
            final ViewManager viewManager = new ViewManager(viewManagerModel);
            viewManager.addSignedInView(HomeViewModel.VIEW_NAME, "Dashboard", new JPanel());
            viewManager.addSignedInView(PlansViewModel.VIEW_NAME, PlansViewModel.TITLE, new JPanel());
            viewManager.addSignedInDetailView(PlanEditorViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME, view,
                    view::confirmLeave);
            views.set(viewManager);
        });
        onEdt(() -> openController.execute(PLAN_ID));
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());

        discardConfirmed = false;
        onEdt(() -> {
            table(view).getModel().setValueAt(12, 0, REPS_COLUMN);
            sidebarButton(views.get(), "Dashboard").doClick(0);
        });

        assertEquals(1, discardAsked);
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        onEdt(() -> {
            assertEquals(12, table(view).getModel().getValueAt(0, REPS_COLUMN));
            assertFalse(sidebarButton(views.get(), "Dashboard").isSelected());
        });

        discardConfirmed = true;
        onEdt(() -> sidebarButton(views.get(), "Dashboard").doClick(0));

        assertEquals(2, discardAsked);
        assertEquals(HomeViewModel.VIEW_NAME, viewManagerModel.getState());
        assertEquals(PlanEditorState.empty(), viewModel.getState());
        onEdt(() -> {
            assertEquals("", field(view, "Plan name").getText());
            assertEquals(0, table(view).getModel().getRowCount());
        });
    }

    @Test
    void createAfterCancellingAnEditIsBlankTest() throws Exception {
        buildAndLoad();
        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);

        onEdt(() -> {
            assertTrue(hasLabel(view, "New plan"));
            assertEquals("", field(view, "Plan name").getText());
            assertEquals(0, table(view).getModel().getRowCount());
            field(view, "Plan name").setText("Leg Day");
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        assertNotNull(created);
        assertEquals("Leg Day", created.name());
        assertNull(editPlan.lastInput);
    }

    @Test
    void cancelClearsAnErrorTest() throws Exception {
        editPlan.response = input -> editPresenter.prepareFailView("Plan name is required.");
        discardConfirmed = true;
        buildAndLoad();
        onEdt(() -> {
            field(view, "Plan name").setText("");
            button(view, "Save plan").doClick(0);
        });

        await(() -> button(view, "Save plan").isEnabled());

        onEdt(() -> assertEquals("Error: Plan name is required.", label(view, "Plan editor status").getText()));

        onEdt(() -> button(view, "Back to Workout Plans").doClick(0));

        assertEquals(1, discardAsked);
        onEdt(() -> assertEquals(" ", label(view, "Plan editor status").getText()));
        assertNull(viewModel.getState().error());
    }

    private void build() throws Exception {
        CreatePlanController createController = new CreatePlanController(request -> {
            created = request;
            createPresenter.prepareSuccessView(
                    new CreatePlanOutputData(UUID.randomUUID(), request.name(), request.exercises().size()));
        });
        onEdt(() -> view = new PlanEditorView(viewModel, createController, editController, viewManagerModel,
                responses, searchViewModel, searchController) {
            @Override
            boolean confirmDiscard() {
                discardAsked++;
                return discardConfirmed;
            }
        });
    }

    private void buildAndLoad() throws Exception {
        build();
        onEdt(() -> openController.execute(PLAN_ID));
    }

    private void buildAndLoadAiDraft() throws Exception {
        build();
        final BuildAiPlanPresenter presenter =
                new BuildAiPlanPresenter(new BuildAiPlanViewModel(), viewModel, viewManagerModel);
        onEdt(() -> presenter.prepareSuccessView(new BuildAiPlanOutputData("AI Push Day", List.of(
                new BuildAiPlanOutputData.ExerciseEntry("0025", "Barbell Bench Press", 3, 8, 60.0),
                new BuildAiPlanOutputData.ExerciseEntry("0043", "Barbell Squat", 5, 5, null)))));
    }

    /** Answers saves the way the real use case would, without a data store. */
    private static class ScriptedEditPlan implements EditPlanInputBoundary {
        private final EditPlanPresenter presenter;
        private volatile EditPlanInputData lastInput;
        private volatile Consumer<EditPlanInputData> response;

        ScriptedEditPlan(EditPlanPresenter presenter) {
            this.presenter = presenter;
            this.response = this::saveSucceeds;
        }

        @Override
        public void execute(EditPlanInputData inputData) {
            lastInput = inputData;
            response.accept(inputData);
        }

        private void saveSucceeds(EditPlanInputData inputData) {
            ArrayList<EditPlanOutputData.ExerciseEntry> entries = new ArrayList<>();
            for (EditPlanInputData.ExerciseEntry entry : inputData.exercises()) {
                entries.add(new EditPlanOutputData.ExerciseEntry(entry.exerciseId(), nameOf(entry.exerciseId()),
                        entry.sets(), entry.reps(), entry.weight()));
            }
            presenter.prepareSuccessView(new EditPlanOutputData(inputData.planId(), inputData.name(), entries));
        }

        private String nameOf(String exerciseId) {
            for (OpenPlanOutputData.ExerciseEntry known : OPEN_PUSH_DAY.exercises()) {
                if (known.exerciseId().equals(exerciseId)) {
                    return known.exerciseName();
                }
            }
            return exerciseId;
        }
    }

    private static JTextField field(Container form, String labelText) {
        return (JTextField) find(form, JLabel.class, label -> labelText.equals(label.getText())).getLabelFor();
    }

    private static JLabel label(Container container, String name) {
        return find(container, JLabel.class, label -> name.equals(label.getName()));
    }

    private static boolean hasLabel(Container container, String text) {
        return findOrNull(container, JLabel.class, label -> text.equals(label.getText())) != null;
    }

    private static JButton button(Container container, String text) {
        return find(container, JButton.class, button -> text.equals(button.getText()));
    }

    private static JToggleButton sidebarButton(Container container, String text) {
        return find(container, JToggleButton.class, button -> text.equals(button.getText()));
    }

    private static JTable table(Container container) {
        return find(container, JTable.class, table -> "Plan exercises".equals(table.getName()));
    }

    private static <T extends JComponent> T find(Container container, Class<T> type, Predicate<T> match) {
        for (Component child : container.getComponents()) {
            if (type.isInstance(child) && match.test(type.cast(child))) {
                return type.cast(child);
            }
            if (child instanceof Container nested) {
                T found = findOrNull(nested, type, match);
                if (found != null) {
                    return found;
                }
            }
        }
        throw new AssertionError("No matching " + type.getSimpleName());
    }

    private static <T extends JComponent> T findOrNull(Container container, Class<T> type, Predicate<T> match) {
        try {
            return find(container, type, match);
        } catch (AssertionError ignored) {
            return null;
        }
    }

    private static void onEdt(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        SwingUtilities.invokeAndWait(task);
        task.get();
    }

    private static void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            FutureTask<Boolean> check = new FutureTask<>(condition);
            SwingUtilities.invokeAndWait(check);
            if (check.get()) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Timed out waiting for the UI");
    }
}
