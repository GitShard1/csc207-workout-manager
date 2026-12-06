package app;

import data_access.CachingExerciseMedia;
import data_access.CachingExerciseSearch;
import data_access.CuratedExerciseLibrary;
import data_access.InMemoryExerciseSearch;
import data_access.InMemorySessionStore;
import data_access.OpenAiPlanGenerator;
import data_access.SupabaseAuthDataAccessObject;
import data_access.SupabaseChangePasswordDataAccessObject;
import data_access.SupabaseClient;
import data_access.SupabaseSessionRefresher;
import data_access.SupabaseFollowingDao;
import data_access.SupabasePlanDao;
import data_access.SupabasePlanSharingDao;
import data_access.SupabaseProfileDao;
import data_access.SupabaseWorkoutDao;
import data_access.WorkoutXExerciseMedia;
import data_access.WorkoutXExerciseSearch;
import entity.Exercise;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.build_ai_plan.BuildAiPlanController;
import interface_adapter.build_ai_plan.BuildAiPlanPresenter;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanController;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanPresenter;
import interface_adapter.add_exercise_to_plan.AddExerciseToPlanViewModel;
import interface_adapter.exercise_media.ExerciseMediaController;
import interface_adapter.exercise_media.ExerciseMediaPresenter;
import interface_adapter.exercise_media.ExerciseMediaViewModel;
import interface_adapter.exercise_progress.ExerciseProgressController;
import interface_adapter.exercise_progress.ExerciseProgressPresenter;
import interface_adapter.exercise_progress.ExerciseProgressViewModel;
import interface_adapter.following.FollowingController;
import interface_adapter.following.FollowingPresenter;
import interface_adapter.following.FollowingViewModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.home.LoadHomeController;
import interface_adapter.home.LoadHomePresenter;
import interface_adapter.log_workout.FinishWorkoutController;
import interface_adapter.log_workout.FinishWorkoutPresenter;
import interface_adapter.log_workout.LogWorkoutViewModel;
import interface_adapter.log_workout.StartWorkoutController;
import interface_adapter.log_workout.StartWorkoutPresenter;
import interface_adapter.login.LogInController;
import interface_adapter.login.LogInPresenter;
import interface_adapter.login.LogInViewModel;
import interface_adapter.logout.LogOutController;
import interface_adapter.logout.LogOutPresenter;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.CreatePlanPresenter;
import interface_adapter.plan_editor.DeletePlanController;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.EditPlanPresenter;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.OpenPlanPresenter;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingPresenter;
import interface_adapter.plan_sharing.PlanSharingViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.ListPlansPresenter;
import interface_adapter.plans.PlansDeletePlanPresenter;
import interface_adapter.plans.PlansOpenPlanPresenter;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.register.RegisterController;
import interface_adapter.register.RegisterPresenter;
import interface_adapter.register.RegisterViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesPresenter;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import interface_adapter.settings.ChangePasswordController;
import interface_adapter.settings.ChangePasswordPresenter;
import interface_adapter.settings.SettingsViewModel;
import interface_adapter.workout_history.ViewWorkoutHistoryController;
import interface_adapter.workout_history.ViewWorkoutHistoryPresenter;
import interface_adapter.workout_history.WorkoutHistoryViewModel;
import interface_adapter.workout_summary.WorkoutSummaryViewModel;
import use_case.add_exercise_to_plan.AddExerciseToPlanInteractor;
import use_case.build_ai_plan.BuildAiPlanInteractor;
import use_case.change_password.ChangePasswordInteractor;
import use_case.create_plan.CreatePlanInteractor;
import use_case.delete_plan.DeletePlanInteractor;
import use_case.edit_plan.EditPlanInteractor;
import use_case.finish_workout.FinishWorkoutInteractor;
import use_case.following.FindFollowAccountInteractor;
import use_case.following.FollowAccountInteractor;
import use_case.following.LoadFollowingInteractor;
import use_case.list_plans.ListPlansInteractor;
import use_case.load_home.LoadHomeInteractor;
import use_case.login.LogInInteractor;
import use_case.logout.LogOutInteractor;
import use_case.open_plan.OpenPlanInteractor;
import use_case.plan_common.ExerciseLookupDataAccessInterface;
import use_case.plan_sharing.PlanSharingInteractor;
import use_case.register.RegisterInteractor;
import use_case.search_exercises.ExerciseSearchDataAccessInterface;
import use_case.search_exercises.SearchExercisesInteractor;
import use_case.show_exercise_media.ExerciseMediaDataAccessInterface;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;
import use_case.show_exercise_media.ShowExerciseMediaInteractor;
import use_case.start_workout.StartWorkoutInteractor;
import use_case.unfollow_account.UnfollowAccountInteractor;
import use_case.view_exercise_progress.ViewExerciseProgressInteractor;
import use_case.view_workout_history.ViewWorkoutHistoryInteractor;
import view.ExerciseLibraryView;
import view.ExerciseProgressView;
import view.FontScaler;
import view.FollowingView;
import view.HomeView;
import view.LogInView;
import view.LogWorkoutView;
import view.PlanEditorView;
import view.PlansView;
import view.RegisterView;
import view.SettingsView;
import view.ViewManager;
import view.WorkoutHistoryView;
import view.WorkoutSummaryView;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.time.Clock;

/** Builds the Clean Architecture engine: creates every object and connects each one to its collaborators. */
public final class WorkoutManagerApp {
    static final String WORKOUTX_KEY_SETTING = "WORKOUTX_API_KEY";
    // Read only from the environment: unlike Supabase's publishable key, an OpenAI key must never be bundled
    static final String OPENAI_KEY_SETTING = "OPENAI_API_KEY";

    private WorkoutManagerApp() { }

    /**
     * The exercise library the app searches, the curated exercises Build with AI picks from, and the lookup that
     * turns a plan's exercise ID back into an exercise. The lookup checks the curated exercises first, so an AI
     * draft can be saved whichever library is in use. {@code media} gives each exercise's animation.
     */
    record ExerciseLibrary(ExerciseSearchDataAccessInterface search, ExerciseLookupDataAccessInterface lookup,
                           CuratedExerciseLibrary curated, ExerciseMediaDataAccessInterface media) {
        /** WorkoutX behind a cache when the key is set, otherwise the built-in exercises so the app still works. */
        static ExerciseLibrary fromEnvironment(String apiKey) {
            final CuratedExerciseLibrary curated = CuratedExerciseLibrary.bundled();
            if (apiKey == null || apiKey.isBlank()) {
                final InMemoryExerciseSearch builtIn = new InMemoryExerciseSearch();
                final ExerciseMediaDataAccessInterface noMedia = exerciseId -> {
                    throw new ExerciseMediaUnavailableException("Pictures need a WorkoutX key", null);
                };
                return new ExerciseLibrary(builtIn, curatedFirst(curated, builtIn), curated, noMedia);
            }
            final String key = apiKey.strip();
            final WorkoutXExerciseSearch workoutX = new WorkoutXExerciseSearch(key);
            return new ExerciseLibrary(new CachingExerciseSearch(workoutX), curatedFirst(curated, workoutX), curated,
                    new CachingExerciseMedia(new WorkoutXExerciseMedia(key)));
        }

        private static ExerciseLookupDataAccessInterface curatedFirst(CuratedExerciseLibrary curated,
                                                                      ExerciseLookupDataAccessInterface library) {
            return exerciseId -> {
                final Exercise exercise = curated.findById(exerciseId);
                return exercise != null ? exercise : library.findById(exerciseId);
            };
        }
    }

    public static void main(String[] args) {
        final SupabaseClient client;
        try {
            client = SupabaseClient.fromEnvironment();
        } catch (SupabaseClient.ConfigurationException failure) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, failure.getMessage(),
                    "Account setup is unavailable", JOptionPane.ERROR_MESSAGE));
            return;
        }
        SwingUtilities.invokeLater(() -> showApp(client));
    }

    private static void showApp(SupabaseClient client) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignored) {
            // Swing's default look and feel still works.
        }

        final InMemorySessionStore session = new InMemorySessionStore();
        final SupabaseAuthDataAccessObject auth = new SupabaseAuthDataAccessObject(client);
        final SupabaseProfileDao profiles = new SupabaseProfileDao(client);
        final SupabaseWorkoutDao workouts = new SupabaseWorkoutDao(client, session);
        final ExerciseLibrary library = ExerciseLibrary.fromEnvironment(System.getenv(WORKOUTX_KEY_SETTING));

        // Shared by every signed-in page, so a late answer from a signed-out account is never shown
        final PageResponses responses = new PageResponses(session::generation, session::runForGeneration);

        final ViewManagerModel viewManagerModel = new ViewManagerModel(LogInViewModel.VIEW_NAME);
        final LogInViewModel logInViewModel = new LogInViewModel();
        final RegisterViewModel registerViewModel = new RegisterViewModel();
        final HomeViewModel homeViewModel = new HomeViewModel();
        final FollowingViewModel followingViewModel = new FollowingViewModel();

        final LogInController logIn = new LogInController(new LogInInteractor(auth, profiles, session,
                new LogInPresenter(viewManagerModel, logInViewModel, homeViewModel)));
        final RegisterController register = new RegisterController(new RegisterInteractor(auth, profiles, profiles,
                session, new RegisterPresenter(viewManagerModel, registerViewModel, homeViewModel)));
        final LogOutController logOut = new LogOutController(new LogOutInteractor(session, auth,
                new LogOutPresenter(viewManagerModel, logInViewModel, homeViewModel)));
        // Access tokens last an hour; renew them on the way, and only send the user to Log In if that fails
        client.onExpiredToken(new SupabaseSessionRefresher(auth, session, logOut::sessionExpired));
        final SupabaseFollowingDao bookmarks = new SupabaseFollowingDao(client, session);
        final FollowingPresenter followingPresenter = new FollowingPresenter(followingViewModel);
        final FollowingController following = new FollowingController(
                new LoadFollowingInteractor(session, bookmarks, followingPresenter),
                new FindFollowAccountInteractor(session, bookmarks, followingPresenter),
                new FollowAccountInteractor(session, bookmarks, bookmarks, followingPresenter),
                new UnfollowAccountInteractor(session, bookmarks, followingPresenter));

        // Change Password (#22)
        final SettingsViewModel settingsViewModel = new SettingsViewModel();
        final ChangePasswordController changePassword = new ChangePasswordController(new ChangePasswordInteractor(
                new SupabaseChangePasswordDataAccessObject(client, auth, session), session,
                new ChangePasswordPresenter(settingsViewModel)));

        // Dashboard (Load Home, #42)
        final LoadHomeController loadHome = new LoadHomeController(new LoadHomeInteractor(workouts, session,
                new LoadHomePresenter(homeViewModel, responses::publish), Clock.systemDefaultZone()));

        final ViewManager views = new ViewManager(viewManagerModel);
        final LogInView logInView = new LogInView(logInViewModel, logIn, viewManagerModel);
        views.addView(LogInViewModel.VIEW_NAME, logInView);
        views.addView(RegisterViewModel.VIEW_NAME, new RegisterView(registerViewModel, register, viewManagerModel));

        // Sidebar buttons show in this order, each labelled with its screen's TITLE
        views.addSignedInView(HomeViewModel.VIEW_NAME, HomeViewModel.TITLE,
                new HomeView(homeViewModel, loadHome, viewManagerModel, responses));
        addPlanViews(client, session, responses, viewManagerModel, views, workouts, library);
        addExerciseLibraryView(client, session, responses, viewManagerModel, views, library);
        addExerciseProgressView(session, workouts, responses, viewManagerModel, views);

        // Workout History (#9): same workout store as the Dashboard, so one DAO for both
        final WorkoutHistoryViewModel historyModel = new WorkoutHistoryViewModel();
        final ViewWorkoutHistoryController viewHistory = new ViewWorkoutHistoryController(
                new ViewWorkoutHistoryInteractor(workouts, session,
                        new ViewWorkoutHistoryPresenter(historyModel, responses::publish)));
        views.addSignedInView(WorkoutHistoryViewModel.VIEW_NAME, WorkoutHistoryViewModel.TITLE,
                new WorkoutHistoryView(historyModel, viewHistory, viewManagerModel, responses));

        views.addSignedInView(FollowingViewModel.VIEW_NAME, FollowingViewModel.TITLE,
                new FollowingView(followingViewModel, following, viewManagerModel));
        views.addSignedInView(SettingsViewModel.VIEW_NAME, SettingsViewModel.TITLE,
                new SettingsView(settingsViewModel, changePassword, logOut));

        final JFrame frame = new JFrame("Workout Manager");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(views);
        frame.pack();
        frame.setMinimumSize(frame.getSize());
        // Text grows with the window from this starting size, so full screen isn't full of tiny letters
        FontScaler.install(frame);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        logInView.focusFirstField();
    }

    private static void addPlanViews(SupabaseClient client, InMemorySessionStore session, PageResponses responses,
                                     ViewManagerModel navigation, ViewManager views, SupabaseWorkoutDao workouts,
                                     ExerciseLibrary library) {
        final SupabasePlanDao plans = new SupabasePlanDao(client, session);
        final PlansViewModel plansModel = new PlansViewModel();
        final PlanEditorViewModel editorModel = new PlanEditorViewModel();
        final PlanSharingViewModel sharingModel = new PlanSharingViewModel();
        final ListPlansController list = new ListPlansController(
                new ListPlansInteractor(plans, session, new ListPlansPresenter(plansModel, responses::publish)));
        final OpenPlanPresenter openEditor = new OpenPlanPresenter(editorModel, navigation);
        final OpenPlanController open = new OpenPlanController(new OpenPlanInteractor(plans, session,
                new PlansOpenPlanPresenter(openEditor, plansModel, responses::publish)));
        final DeletePlanController delete = new DeletePlanController(
                new DeletePlanInteractor(plans, session, new PlansDeletePlanPresenter(plansModel, responses::publish)));
        final ExerciseLookupDataAccessInterface catalog = library.lookup();
        final CreatePlanController create = new CreatePlanController(new CreatePlanInteractor(plans, catalog, session,
                new CreatePlanPresenter(editorModel, navigation, responses::publish)));
        final EditPlanController edit = new EditPlanController(new EditPlanInteractor(plans, catalog, session,
                new EditPlanPresenter(editorModel, navigation, responses::publish)));
        final PlanSharingController share = new PlanSharingController(
                new PlanSharingInteractor(new SupabasePlanSharingDao(client, session), session,
                        new PlanSharingPresenter(sharingModel, responses)));
        final BuildAiPlanViewModel aiPlanModel = new BuildAiPlanViewModel();
        final BuildAiPlanController buildAiPlan = new BuildAiPlanController(new BuildAiPlanInteractor(
                new OpenAiPlanGenerator(System.getenv(OPENAI_KEY_SETTING)), library.curated(),
                new BuildAiPlanPresenter(aiPlanModel, editorModel, navigation, responses::publish)));
        final SearchExercisesViewModel pickerModel = new SearchExercisesViewModel();
        final SearchExercisesController pickExercise = new SearchExercisesController(new SearchExercisesInteractor(
                library.search(), new SearchExercisesPresenter(pickerModel, responses::publish)));

        final LogWorkoutViewModel workoutModel = new LogWorkoutViewModel();
        final WorkoutSummaryViewModel summaryModel = new WorkoutSummaryViewModel();
        final StartWorkoutController startWorkout = new StartWorkoutController(new StartWorkoutInteractor(
                plans::getById, workouts, session,
                new StartWorkoutPresenter(workoutModel, navigation, responses::publish)));
        final FinishWorkoutController finishWorkout = new FinishWorkoutController(new FinishWorkoutInteractor(
                plans::getById, workouts, session, Clock.systemDefaultZone(),
                new FinishWorkoutPresenter(workoutModel, summaryModel, navigation)));

        views.addSignedInView(PlansViewModel.VIEW_NAME, PlansViewModel.TITLE,
                new PlansView(plansModel, list, open, delete, startWorkout, editorModel, navigation,
                        share, sharingModel, responses, buildAiPlan, aiPlanModel));
        final PlanEditorView editorView = new PlanEditorView(editorModel, create, edit, navigation, responses,
                pickerModel, pickExercise);
        views.addSignedInDetailView(PlanEditorViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME, editorView,
                editorView::confirmLeave);
        final LogWorkoutView workoutView = new LogWorkoutView(workoutModel, finishWorkout, navigation);
        views.addSignedInDetailView(LogWorkoutViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME, workoutView,
                workoutView::confirmLeave);
        views.addSignedInDetailView(WorkoutSummaryViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME,
                new WorkoutSummaryView(summaryModel, navigation));
    }

    private static void addExerciseLibraryView(SupabaseClient client, InMemorySessionStore session,
                                               PageResponses responses, ViewManagerModel navigation,
                                               ViewManager views, ExerciseLibrary library) {
        final SearchExercisesViewModel searchModel = new SearchExercisesViewModel();
        final SearchExercisesController search = new SearchExercisesController(new SearchExercisesInteractor(
                library.search(), new SearchExercisesPresenter(searchModel, responses::publish)));
        final ExerciseMediaViewModel mediaModel = new ExerciseMediaViewModel();
        final ExerciseMediaController media = new ExerciseMediaController(
                new ShowExerciseMediaInteractor(library.media(), new ExerciseMediaPresenter(mediaModel)));

        // Add to plan: its own copy of the user's plan list, so this page never changes the Workout Plans page
        final SupabasePlanDao plans = new SupabasePlanDao(client, session);
        final PlansViewModel planChoices = new PlansViewModel();
        final ListPlansController listPlans = new ListPlansController(
                new ListPlansInteractor(plans, session, new ListPlansPresenter(planChoices, responses::publish)));
        final AddExerciseToPlanViewModel addModel = new AddExerciseToPlanViewModel();
        final AddExerciseToPlanController add = new AddExerciseToPlanController(new AddExerciseToPlanInteractor(
                plans, library.lookup(), session, new AddExerciseToPlanPresenter(addModel, responses::publish)));

        views.addSignedInView(SearchExercisesViewModel.VIEW_NAME, SearchExercisesViewModel.TITLE,
                new ExerciseLibraryView(searchModel, search, mediaModel, media, planChoices, listPlans,
                        addModel, add, navigation, responses));
    }

    private static void addExerciseProgressView(InMemorySessionStore session, SupabaseWorkoutDao workouts,
                                                PageResponses responses, ViewManagerModel navigation,
                                                ViewManager views) {
        final ExerciseProgressViewModel model = new ExerciseProgressViewModel();
        final ExerciseProgressPresenter presenter = new ExerciseProgressPresenter(model, responses::publish);
        final ExerciseProgressController controller = new ExerciseProgressController(
                new ViewExerciseProgressInteractor(session, workouts, presenter));
        views.addSignedInView(ExerciseProgressViewModel.VIEW_NAME, ExerciseProgressViewModel.TITLE,
                new ExerciseProgressView(model, controller, navigation, responses));
    }
}
