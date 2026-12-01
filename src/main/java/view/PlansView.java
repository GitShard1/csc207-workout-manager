package view;

import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.build_ai_plan.BuildAiPlanController;
import interface_adapter.build_ai_plan.BuildAiPlanState;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import interface_adapter.log_workout.StartWorkoutController;
import interface_adapter.plan_editor.DeletePlanController;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.PlanEditorState;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingState;
import interface_adapter.plan_sharing.PlanSharingViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.PlansState;
import interface_adapter.plans.PlansViewModel;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.UUID;

/**
 * The View for Workout Plans: lists the user's plans (List Plans).
 * New / Edit / Delete / Start workout on a plan run Amgalan's plan and workout use cases, this page just starts
 * them. The Open and Delete controllers should be wired with {@code PlansOpenPlanPresenter} and
 * {@code PlansDeletePlanPresenter}, so their failures show on this page. Build with AI opens a dialog where the
 * user describes their goals, and a built plan opens in the plan editor as a new plan.
 */
public class PlansView extends JPanel {
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> planList = new JList<>(listModel);
    private final JLabel error = new JLabel(" ");
    private final JButton newPlan = new JButton("New plan");
    private final JButton buildWithAi = new JButton("Build with AI");
    private final JButton editPlan = new JButton("Edit plan");
    private final JButton deletePlan = new JButton("Delete");
    private final JButton startWorkout = new JButton("Start workout");
    private final JButton retry = new JButton("Retry");
    private final JButton addFromCode = new JButton("Add from code...");
    private final JLabel savedMessage = new JLabel();
    private final RedeemPlanPanel redemption;
    private JDialog redeemDialog;
    private boolean redeeming;
    private boolean loadingPlans;

    // The plans currently listed, in the same order as the list rows (to get a row's plan id)
    private List<PlansState.PlanItem> shownPlans = List.of();

    private final ListPlansController listPlansController;
    private final PageCalls calls;
    private final PageResponses responses;
    private final PlanSharingPanel sharing;
    private final AiPlanPanel aiPlan;
    private JDialog aiPlanDialog;
    private UUID copiedPlan;

    public PlansView(PlansViewModel plansViewModel, ListPlansController listPlansController,
                     OpenPlanController openPlanController, DeletePlanController deletePlanController,
                     PlanEditorViewModel planEditorViewModel, ViewManagerModel viewManagerModel) {
        this(plansViewModel, listPlansController, openPlanController, deletePlanController, null,
                planEditorViewModel, viewManagerModel, null, null, null);
    }

    /** A null {@code startWorkoutController} leaves out the Start workout button. */
    public PlansView(PlansViewModel plansViewModel, ListPlansController listPlansController,
                     OpenPlanController openPlanController, DeletePlanController deletePlanController,
                     StartWorkoutController startWorkoutController,
                     PlanEditorViewModel planEditorViewModel, ViewManagerModel viewManagerModel,
                     PlanSharingController sharingController, PlanSharingViewModel sharingModel,
                     PageResponses responses) {
        this(plansViewModel, listPlansController, openPlanController, deletePlanController, startWorkoutController,
                planEditorViewModel, viewManagerModel, sharingController, sharingModel, responses, null, null);
    }

    /** A null {@code aiPlanController} leaves out Build with AI, which needs {@code responses} to run. */
    public PlansView(PlansViewModel plansViewModel, ListPlansController listPlansController,
                     OpenPlanController openPlanController, DeletePlanController deletePlanController,
                     StartWorkoutController startWorkoutController,
                     PlanEditorViewModel planEditorViewModel, ViewManagerModel viewManagerModel,
                     PlanSharingController sharingController, PlanSharingViewModel sharingModel,
                     PageResponses responses,
                     BuildAiPlanController aiPlanController, BuildAiPlanViewModel aiPlanViewModel) {
        super(new BorderLayout(0, 8));
        this.listPlansController = listPlansController;
        this.responses = responses;
        sharing = sharingController == null ? null
                : new PlanSharingPanel(sharingController, responses, this::runSharing);
        redemption = sharing == null ? null : new RedeemPlanPanel(sharingController, this::runSharing,
                responses::generation, this::closeRedemption);
        if (sharing != null) {
            sharingModel.addPropertyChangeListener(event -> renderSharing((PlanSharingState) event.getNewValue()));
        }
        aiPlan = aiPlanController == null || responses == null ? null
                : new AiPlanPanel(aiPlanViewModel, aiPlanController, this::runAiPlan, this::hideAiPlanDialog);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        header.add(new JLabel(PlansViewModel.TITLE));
        error.setName("Plans error");
        final JPanel feedback = PlanSharingPanel.row(error, retry);
        retry.setVisible(false);
        savedMessage.setName("Saved plan confirmation");
        header.add(feedback);
        header.add(savedMessage);
        final JPanel pageActions = PlanSharingPanel.row(newPlan);
        if (aiPlan != null) {
            pageActions.add(buildWithAi);
        }
        if (sharing != null) {
            pageActions.add(addFromCode);
        }
        header.add(pageActions);
        add(header, BorderLayout.NORTH);

        planList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        final JPanel content = new JPanel(new BorderLayout(12, 0));
        final JScrollPane planScroll = new JScrollPane(planList);
        planScroll.setPreferredSize(new Dimension(320, 230));
        content.add(planScroll, BorderLayout.CENTER);
        final JPanel planActions = new JPanel(new BorderLayout());
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        if (startWorkoutController != null) {
            actions.add(startWorkout);
        }
        actions.add(editPlan);
        actions.add(deletePlan);
        planActions.add(actions, BorderLayout.NORTH);
        if (sharing != null) {
            planActions.add(sharing, BorderLayout.CENTER);
        }
        content.add(planActions, BorderLayout.SOUTH);
        add(content, BorderLayout.CENTER);

        addFromCode.addActionListener(event -> {
            redeeming = true;
            redemption.clear();
            showRedemption(redemption);
        });

        // New plan: an empty editor
        newPlan.addActionListener(event -> {
            planEditorViewModel.setState(PlanEditorState.empty());
            viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
        });

        // Build with AI: the dialog stays open until a plan is built (which leaves this page) or it's cancelled
        buildWithAi.addActionListener(event -> {
            aiPlanViewModel.setState(BuildAiPlanState.empty());
            showAiPlanDialog(aiPlan);
        });

        // Edit plan: Open Plan loads it into the editor and switches there
        editPlan.addActionListener(event -> {
            final PlansState.PlanItem selected = selectedPlan();
            if (selected != null) {
                run(() -> openPlanController.execute(selected.getPlanId()));
            }
        });

        deletePlan.addActionListener(event -> {
            final PlansState.PlanItem selected = selectedPlan();
            if (selected == null) {
                return;
            }

            final int answer = JOptionPane.showConfirmDialog(this, "Delete \"" + selected.getName() + "\"?",
                    "Delete plan", JOptionPane.OK_CANCEL_OPTION);
            if (answer == JOptionPane.OK_OPTION) {
                run(() -> deletePlanController.execute(selected.getPlanId()));
            }
        });

        // Start Workout loads the plan and last time's sets, then switches to the workout screen
        startWorkout.addActionListener(event -> {
            final PlansState.PlanItem selected = selectedPlan();
            if (selected != null && startWorkoutController != null) {
                run(() -> startWorkoutController.execute(selected.getPlanId()));
            }
        });

        planList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                updateButtons();
            }
        });
        retry.addActionListener(event -> loadPlans());

        // Load the list every time the page opens, and clear it when left so the next account never sees it
        calls = new PageCalls(PlansViewModel.VIEW_NAME, viewManagerModel, this::setBusy,
                this::loadPlans,
                () -> {
                    copiedPlan = null;
                    if (sharing != null) {
                        closeRedemption();
                        sharing.selectPlan(null);
                        savedMessage.setText("");
                        sharingModel.setState(new PlanSharingState.Empty());
                    }
                    if (aiPlan != null) {
                        aiPlan.clear();
                        hideAiPlanDialog();
                    }
                    plansViewModel.setState(PlansState.empty());
                },
                () -> plansViewModel.setState(PlansState.empty()));

        plansViewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                render((PlansState) event.getNewValue());
            }
        }));
        render(plansViewModel.getState());
    }

    private void loadPlans() {
        calls.load(() -> {
            loadingPlans = true;
            retry.setVisible(false);
            run(listPlansController::execute, () -> {
                error.setText("Couldn't load your plans. Please try again.");
                retry.setVisible(true);
            });
        });
    }

    private void refreshAfterCopy(UUID planId) {
        copiedPlan = planId;
        loadPlans();
    }

    /** Runs controller calls off the Swing thread (they go over the network), with the page disabled meanwhile. */
    private void run(Runnable controllerCalls) {
        run(controllerCalls, () -> error.setText("Something went wrong. Please try again."));
    }

    private void run(Runnable controllerCalls, Runnable onFailure) {
        if (responses == null) {
            calls.run(controllerCalls, onFailure);
        } else {
            calls.run(controllerCalls, onFailure, responses);
        }
    }

    private void runAiPlan(Runnable controllerCall) {
        calls.run(controllerCall, aiPlan::showRequestFailure, responses);
    }

    /** Shows the Build with AI dialog with this content. Tests override it, since a dialog needs a display. */
    void showAiPlanDialog(JPanel content) {
        if (aiPlanDialog == null) {
            aiPlanDialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Build with AI",
                    Dialog.ModalityType.APPLICATION_MODAL);
            aiPlanDialog.setContentPane(content);
            aiPlanDialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            aiPlanDialog.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent event) {
                    if (!aiPlan.isBusy()) {
                        hideAiPlanDialog();
                    }
                }
            });
            aiPlanDialog.pack();
        }
        aiPlanDialog.setLocationRelativeTo(this);
        // Runs once the modal dialog is showing, since setVisible blocks until it closes
        SwingUtilities.invokeLater(aiPlan::focusGoals);
        aiPlanDialog.setVisible(true);
    }

    void hideAiPlanDialog() {
        if (aiPlanDialog != null) {
            aiPlanDialog.setVisible(false);
        }
    }

    private void runSharing(Runnable controllerCall) {
        calls.run(controllerCall, () -> sharingFailure("Couldn't complete the request. Please try again.", false),
                responses);
    }

    void showRedemption(JPanel content) {
        redeemDialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Add from code",
                Dialog.ModalityType.APPLICATION_MODAL);
        redeemDialog.setContentPane(content);
        redeemDialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        redeemDialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (!calls.isBusy()) {
                    closeRedemption();
                }
            }
        });
        redeemDialog.pack();
        redeemDialog.setLocationRelativeTo(this);
        SwingUtilities.invokeLater(redemption::focusCode);
        redeemDialog.setVisible(true);
    }

    void closeRedemption() {
        redeeming = false;
        if (redeemDialog != null) {
            redeemDialog.dispose();
            redeemDialog = null;
        }
        redemption.clear();
    }

    private void sharingFailure(String message, boolean discardPreview) {
        if (redeeming) {
            redemption.showFailure(message, discardPreview);
        } else {
            sharing.ownerFailure(message);
        }
    }

    private void renderSharing(PlanSharingState state) {
        switch (state) {
            case PlanSharingState.Empty ignored -> { }
            case PlanSharingState.Status result -> sharing.showExpiry(result.expiresAt());
            case PlanSharingState.StatusFailed ignored -> sharing.statusFailed();
            case PlanSharingState.Generated code -> sharing.generated(code);
            case PlanSharingState.Revoked ignored -> sharing.revoked();
            case PlanSharingState.Preview preview -> redemption.showPreview(preview);
            case PlanSharingState.Failure failure -> sharingFailure(failure.message(), failure.clearPreview());
            case PlanSharingState.Saved saved -> {
                redemption.saved();
                closeRedemption();
                savedMessage.setText("Saved " + saved.name() + ".");
                refreshAfterCopy(saved.id());
            }
        }
    }

    private void render(PlansState state) {
        retry.setVisible(loadingPlans && state.getError() != null);
        shownPlans = state.getPlans();

        listModel.clear();
        for (PlansState.PlanItem plan : shownPlans) {
            // Two lines per plan without a custom renderer: name in bold, details under it
            listModel.addElement("<html><b>" + escape(plan.getName()) + "</b><br>" + plan.getDetails() + "</html>");
        }
        if (copiedPlan != null && state.getError() == null) {
            for (int index = 0; index < shownPlans.size(); index++) {
                if (copiedPlan.equals(shownPlans.get(index).getPlanId())) {
                    planList.setSelectedIndex(index);
                    planList.ensureIndexIsVisible(index);
                    copiedPlan = null;
                    break;
                }
            }
        }

        if (state.getError() != null) {
            error.setText(state.getError());
        } else if (shownPlans.isEmpty()) {
            error.setText("No plans yet. Make one with New plan.");
        } else {
            error.setText(" ");
        }

        updateButtons();
    }

    private PlansState.PlanItem selectedPlan() {
        final int index = planList.getSelectedIndex();
        if (index < 0 || index >= shownPlans.size()) {
            return null;
        }

        return shownPlans.get(index);
    }

    private void setBusy(boolean busy) {
        planList.setEnabled(!busy);
        newPlan.setEnabled(!busy);
        buildWithAi.setEnabled(!busy);
        retry.setEnabled(!busy);
        addFromCode.setEnabled(!busy);
        if (!busy) {
            loadingPlans = false;
        }
        if (aiPlan != null) {
            aiPlan.setBusy(busy);
        }
        if (sharing != null) {
            sharing.setBusy(busy);
            redemption.setBusy(busy);
        }

        if (busy) {
            editPlan.setEnabled(false);
            deletePlan.setEnabled(false);
            startWorkout.setEnabled(false);
        } else {
            updateButtons();
        }
    }

    // Edit, Delete and Start workout need a plan picked first
    private void updateButtons() {
        final boolean planPicked = selectedPlan() != null && planList.isEnabled();
        editPlan.setEnabled(planPicked);
        deletePlan.setEnabled(planPicked);
        startWorkout.setEnabled(planPicked);
        if (sharing != null) {
            final PlansState.PlanItem selected = selectedPlan();
            sharing.selectPlan(selected == null ? null : selected.getPlanId());
        }
    }

    // Plan names are typed by the user, so they can't break the list's html
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
