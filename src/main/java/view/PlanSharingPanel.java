package view;

import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingState;
import interface_adapter.plan_sharing.PlanSharingViewModel;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/** The share and redemption controls for the Workout Plans page. */
final class PlanSharingPanel extends JPanel {
    private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault());

    private final PlanSharingController controller;
    private final PlanSharingViewModel model;
    private final Consumer<Runnable> run;
    private final Consumer<UUID> refreshPlans;
    private final Supplier<UUID> currentUser;
    private final LongSupplier sessionGeneration;

    private final JButton share = new JButton("Share plan");
    private final JButton revoke = new JButton("Revoke code");
    private final JButton copyCode = new JButton("Copy code");
    private final JButton enterCode = new JButton("Enter code");
    private final JButton preview = new JButton("Preview plan");
    private final JButton save = new JButton("Save copy");
    private final JTextField generatedCode = new JTextField(24);
    private final JTextField enteredCode = new JTextField(24);
    private final JLabel expiry = new JLabel(" ");
    private final JLabel previewName = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JPanel redemption = new JPanel();
    private final DefaultTableModel exercises =
            new DefaultTableModel(new String[]{"Exercise", "Sets", "Reps", "Weight (kg)"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private UUID selectedPlan;
    private String revision;
    private PendingCopy pending;
    private boolean busy;

    PlanSharingPanel(PlanSharingController controller, PlanSharingViewModel model, Consumer<Runnable> run,
                     Consumer<UUID> refreshPlans, Supplier<UUID> currentUser, LongSupplier sessionGeneration) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.model = model;
        this.run = run;
        this.refreshPlans = refreshPlans;
        this.currentUser = currentUser;
        this.sessionGeneration = sessionGeneration;
        setBorder(BorderFactory.createTitledBorder("Share a workout plan"));

        final JPanel ownerActions = new JPanel();
        ownerActions.setLayout(new BoxLayout(ownerActions, BoxLayout.PAGE_AXIS));
        ownerActions.add(row(share, revoke));
        ownerActions.add(row(new JLabel("Anyone signed in with the code can copy this plan.")));
        final JLabel generatedLabel = new JLabel("Your share code");
        generatedLabel.setLabelFor(generatedCode);
        generatedCode.setEditable(false);
        ownerActions.add(row(generatedLabel, generatedCode, copyCode));
        expiry.setName("Share code expiration");
        ownerActions.add(row(expiry, enterCode));
        add(ownerActions, BorderLayout.NORTH);

        redemption.setLayout(new BoxLayout(redemption, BoxLayout.PAGE_AXIS));
        final JLabel codeLabel = new JLabel("Share code");
        codeLabel.setLabelFor(enteredCode);
        redemption.add(row(codeLabel, enteredCode, preview));
        previewName.setName("Shared plan name");
        previewName.putClientProperty("html.disable", true);
        redemption.add(row(previewName));
        final JTable previewTable = new JTable(exercises);
        previewTable.setName("Shared plan exercises");
        previewTable.setPreferredScrollableViewportSize(new Dimension(350, 145));
        final var renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", true);
        previewTable.setDefaultRenderer(Object.class, renderer);
        redemption.add(new JScrollPane(previewTable));
        redemption.add(row(save));
        add(redemption, BorderLayout.CENTER);
        status.setName("Workout plans status");
        add(status, BorderLayout.SOUTH);
        connectActions();
        updateButtons();
    }

    private static JPanel row(java.awt.Component... components) {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (java.awt.Component component : components) {
            row.add(component);
        }
        return row;
    }

    private void connectActions() {
        share.addActionListener(event -> {
            final UUID viewer = currentUser.get();
            final UUID planId = selectedPlan;
            clearGeneratedCode();
            dispatch("Generating code...", () -> controller.generate(viewer, planId));
        });
        revoke.addActionListener(event -> {
            final UUID viewer = currentUser.get();
            final UUID planId = selectedPlan;
            dispatch("Revoking code...", () -> controller.revoke(viewer, planId));
        });
        copyCode.addActionListener(event -> copyCode());
        redemption.setVisible(false);
        enterCode.addActionListener(event -> {
            redemption.setVisible(true);
            enteredCode.requestFocusInWindow();
            revalidate();
        });
        preview.addActionListener(event -> previewCode());
        enteredCode.addActionListener(event -> preview.doClick(0));
        save.addActionListener(event -> saveCopy());
        enteredCode.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                clearPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                clearPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                clearPreview();
            }
        });
        model.addPropertyChangeListener(event -> render((PlanSharingState) event.getNewValue()));
    }

    void selectPlan(UUID planId) {
        if (!java.util.Objects.equals(planId, selectedPlan)) {
            selectedPlan = planId;
            clearGeneratedCode();
        }
        updateButtons();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateButtons();
    }

    void leave() {
        clearGeneratedCode();
        enteredCode.setText("");
        clearPreview();
        redemption.setVisible(false);
        if (pending != null && pending.generation() != sessionGeneration.getAsLong()) {
            pending = null;
        }
        model.setState(new PlanSharingState.Empty());
        status.setText(" ");
    }

    void showRequestError() {
        status.setText("Couldn't complete the request. Please try again.");
    }

    private void previewCode() {
        final String code = enteredCode.getText();
        final UUID viewer = currentUser.get();
        clearPreview();
        dispatch("Opening preview...", () -> controller.preview(viewer, code));
    }

    private void saveCopy() {
        final UUID viewer = currentUser.get();
        final String code = enteredCode.getText().strip().toLowerCase(Locale.ROOT);
        final long generation = sessionGeneration.getAsLong();
        final String shownRevision = revision;
        if (pending == null || !pending.matches(viewer, generation, code)) {
            pending = new PendingCopy(viewer, generation, code, UUID.randomUUID());
        }
        final UUID requestId = pending.id();
        dispatch("Saving copy...", () -> controller.copy(viewer, code, shownRevision, requestId));
    }

    private void dispatch(String message, Runnable operation) {
        status.setText(message);
        run.accept(operation);
    }

    private void render(PlanSharingState state) {
        switch (state) {
            case PlanSharingState.Empty ignored -> { }
            case PlanSharingState.Generated code -> {
                generatedCode.setText(code.code());
                expiry.setText("Expires " + EXPIRY.format(code.expiresAt()));
                status.setText("Share code generated.");
            }
            case PlanSharingState.Revoked ignored -> {
                clearGeneratedCode();
                status.setText("Share code revoked.");
            }
            case PlanSharingState.Preview plan -> {
                revision = plan.revision();
                previewName.setText(plan.name());
                for (var exercise : plan.exercises()) {
                    exercises.addRow(new Object[]{exercise.name(), exercise.sets(), exercise.reps(),
                            exercise.weight()});
                }
                status.setText(" ");
            }
            case PlanSharingState.Saved saved -> {
                pending = null;
                clearPreview();
                status.setText("Saved " + saved.name() + ".");
                refreshPlans.accept(saved.id());
            }
            case PlanSharingState.Failure failure -> {
                if (failure.clearPreview()) {
                    clearPreview();
                }
                status.setText(failure.message());
            }
        }
        updateButtons();
    }

    private void clearGeneratedCode() {
        generatedCode.setText("");
        expiry.setText(" ");
    }

    private void clearPreview() {
        revision = null;
        previewName.setText(" ");
        exercises.setRowCount(0);
        updateButtons();
    }

    private void copyCode() {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(generatedCode.getText()), null);
            status.setText("Share code copied.");
        } catch (HeadlessException | IllegalStateException | SecurityException failure) {
            generatedCode.requestFocusInWindow();
            generatedCode.selectAll();
            status.setText("Clipboard unavailable. Copy the selected code manually.");
        }
    }

    private void updateButtons() {
        share.setEnabled(!busy && selectedPlan != null);
        revoke.setEnabled(!busy && selectedPlan != null);
        copyCode.setEnabled(!busy && !generatedCode.getText().isBlank());
        enterCode.setEnabled(!busy);
        enteredCode.setEnabled(!busy);
        preview.setEnabled(!busy && !enteredCode.getText().isBlank());
        save.setEnabled(!busy && revision != null);
    }

    private record PendingCopy(UUID viewer, long generation, String code, UUID id) {
        private boolean matches(UUID currentViewer, long currentGeneration, String currentCode) {
            return generation == currentGeneration && java.util.Objects.equals(viewer, currentViewer)
                    && code.equals(currentCode);
        }
    }
}
