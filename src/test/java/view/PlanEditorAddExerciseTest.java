package view;

import data_access.InMemoryExerciseSearch;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesPresenter;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.create_plan.CreatePlanInputData;
import use_case.search_exercises.ExerciseLibraryUnavailableException;
import use_case.search_exercises.SearchExercisesInteractor;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.TableModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.field;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/** Drives Add exercise in the plan editor with the real search use case over the built-in exercise library. */
class PlanEditorAddExerciseTest {
    private final ViewManagerModel navigation = new ViewManagerModel(HomeViewModel.VIEW_NAME);
    private final PlanEditorViewModel editorModel = new PlanEditorViewModel();
    private final SearchExercisesViewModel searchModel = new SearchExercisesViewModel();
    private final InMemoryExerciseSearch library = new InMemoryExerciseSearch();
    private volatile boolean libraryDown;
    private volatile CreatePlanInputData created;
    private PlanEditorView editor;
    private JPanel dialog;
    private boolean dialogShowing;

    @BeforeEach
    void buildEditor() throws Exception {
        final PageResponses responses = new PageResponses(() -> 0, (generation, request) -> request.run());
        final SearchExercisesController search = new SearchExercisesController(new SearchExercisesInteractor(
                query -> {
                    if (libraryDown) {
                        throw new ExerciseLibraryUnavailableException("offline", null);
                    }
                    return library.search(query);
                }, new SearchExercisesPresenter(searchModel, responses::publish)));
        onEdt(() -> {
            editor = new PlanEditorView(editorModel, new CreatePlanController(input -> created = input),
                    new EditPlanController(input -> { }), navigation, responses, searchModel, search) {
                @Override
                void showAddExerciseDialog(JPanel content) {
                    dialog = content;
                    dialogShowing = true;
                }

                @Override
                void hideAddExerciseDialog() {
                    dialogShowing = false;
                }
            };
            navigation.setState(PlanEditorViewModel.VIEW_NAME);
        });
    }

    @Test
    void pickedExerciseJoinsThePlanWithDefaultTargetsAndIsSaved() throws Exception {
        searchFor("bench");
        onEdt(() -> {
            assertFalse(button(dialog, "Add to plan").isEnabled());
            results().setRowSelectionInterval(0, 0);
            assertTrue(find(dialog, JTextArea.class,
                    area -> "Exercise details".equals(area.getName())).getText().contains("Main muscle: Pectorals"));
            button(dialog, "Add to plan").doClick(0);
            assertEquals("Added Barbell Bench Press.", label(dialog, "Add exercise status").getText());
            button(dialog, "Done").doClick(0);
            assertFalse(dialogShowing);

            final TableModel plan = planTable().getModel();
            assertEquals(1, plan.getRowCount());
            assertEquals("Barbell Bench Press", plan.getValueAt(0, 1));
            assertEquals(PlanEditorView.DEFAULT_SETS, plan.getValueAt(0, 2));
            assertEquals(PlanEditorView.DEFAULT_REPS, plan.getValueAt(0, 3));
            assertNull(plan.getValueAt(0, 4));

            field(editor, "Plan name").setText("Push Day");
            button(editor, "Save plan").doClick(0);
        });
        await(() -> created != null);
        assertEquals("Push Day", created.name());
        assertEquals("0025", created.exercises().getFirst().exerciseId());
        assertEquals(PlanEditorView.DEFAULT_SETS, created.exercises().getFirst().sets());
        assertEquals(PlanEditorView.DEFAULT_REPS, created.exercises().getFirst().reps());
    }

    @Test
    void failedOrEmptySearchesLeaveThePlanAsItWas() throws Exception {
        searchFor("push");
        onEdt(() -> {
            results().setRowSelectionInterval(0, 0);
            button(dialog, "Add to plan").doClick(0);
        });

        libraryDown = true;
        searchFor("squat");
        onEdt(() -> {
            assertEquals("Exercise search is unavailable right now.", label(dialog, "Search status").getText());
            assertEquals(0, results().getRowCount());
            assertFalse(button(dialog, "Add to plan").isEnabled());
        });

        libraryDown = false;
        searchFor("no such exercise");
        onEdt(() -> {
            assertEquals("No exercises match your search. Try changing it.",
                    label(dialog, "Search status").getText());
            assertEquals(1, planTable().getRowCount());
            assertEquals("Push-up", planTable().getModel().getValueAt(0, 1));
            assertEquals("Exercises (1)", label(editor, "Exercises heading").getText());
        });
    }

    @Test
    void leavingTheEditorClosesTheDialogAndClearsTheSearch() throws Exception {
        searchFor("bench");
        onEdt(() -> {
            navigation.setState(HomeViewModel.VIEW_NAME);
            assertFalse(dialogShowing);
            assertTrue(searchModel.getState().getRows().isEmpty());
        });
    }

    private void searchFor(String name) throws Exception {
        onEdt(() -> {
            button(editor, "Add exercise...").doClick(0);
            assertNotNull(dialog);
            field(dialog, "Name").setText(name);
            button(dialog, "Search").doClick(0);
        });
        await(() -> button(dialog, "Search").isEnabled()
                && !"Searching...".equals(label(dialog, "Search status").getText()));
    }

    private JTable results() {
        return find(dialog, JTable.class, table -> "Exercise results".equals(table.getName()));
    }

    private JTable planTable() {
        return find(editor, JTable.class, table -> "Plan exercises".equals(table.getName()));
    }
}
