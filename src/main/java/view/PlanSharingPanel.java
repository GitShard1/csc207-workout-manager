package view;

import interface_adapter.PageResponses;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingState;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import java.awt.FlowLayout;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/** Owner controls and status for the selected workout plan. */
final class PlanSharingPanel extends JPanel {
    private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault());
    private final JButton share = new JButton("Share plan");
    private final JButton revoke = new JButton("Revoke code");
    private final JButton copyCode = new JButton("Copy code");
    private final JButton retry = new JButton("Retry status");
    private final JTextField generatedCode = new JTextField(25);
    private final JLabel expiry = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final PlanSharingController controller;
    private final PageResponses responses;
    private final Timer expirationTimer = new Timer(0, event -> updateExpiry());
    private UUID selectedPlan;
    private long lookup;
    private Instant expiresAt;
    private boolean busy;

    PlanSharingPanel(PlanSharingController controller, PageResponses responses, Consumer<Runnable> run) {
        this.controller = controller;
        this.responses = responses;
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        setBorder(BorderFactory.createTitledBorder("Share selected plan"));
        final JLabel generatedLabel = new JLabel("Your share code");
        generatedLabel.setLabelFor(generatedCode);
        generatedCode.setEditable(false);
        add(row(share, revoke, retry));
        add(row(new JLabel("Anyone signed in with the code can copy this plan.")));
        add(row(generatedLabel, generatedCode, copyCode));
        expiry.setName("Share code expiration");
        status.setName("Workout plans status");
        add(row(expiry));
        add(row(status));
        retry.setVisible(false);
        expirationTimer.setRepeats(false);
        retry.addActionListener(event -> loadStatus());
        share.addActionListener(event -> {
            final UUID planId = selectedPlan;
            lookup++;
            clearCode();
            expiry.setText("Generating code...");
            run.accept(() -> controller.generate(planId));
        });
        revoke.addActionListener(event -> {
            final UUID planId = selectedPlan;
            lookup++;
            status.setText("Revoking code...");
            run.accept(() -> controller.revoke(planId));
        });
        copyCode.addActionListener(event -> copyCode());
        updateButtons();
    }

    static JPanel row(java.awt.Component... components) {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (java.awt.Component component : components) {
            row.add(component);
        }
        return row;
    }

    void selectPlan(UUID planId) {
        if (!Objects.equals(planId, selectedPlan)) {
            selectedPlan = planId;
            lookup++;
            clearCode();
            status.setText(" ");
            expiry.setText(" ");
            if (planId != null) {
                loadStatus();
            }
        }
        updateButtons();
    }

    private void loadStatus() {
        final UUID planId = selectedPlan;
        final long request = ++lookup;
        final long session = responses.generation();
        retry.setVisible(false);
        expiry.setText("Checking share code...");
        SwingThreads.inBackground(() -> {
            final Runnable publish = responses.capture(session, () -> controller.status(planId));
            SwingThreads.onEdt(() -> {
                if (lookup == request && responses.generation() == session) {
                    publish.run();
                }
            });
        }, () -> {
            if (lookup == request && responses.generation() == session) {
                statusFailed();
            }
        }, () -> { });
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateButtons();
    }

    void generated(PlanSharingState.Generated code) {
        generatedCode.setText(code.code());
        status.setText("Share code generated.");
        showExpiry(code.expiresAt());
    }

    void revoked() {
        status.setText("Share code revoked.");
        showExpiry(null);
    }

    void showExpiry(Instant expiration) {
        expiresAt = expiration;
        retry.setVisible(false);
        updateExpiry();
    }

    private void updateExpiry() {
        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            clearCode();
            expiry.setText("No active code");
        } else {
            expiry.setText("Expires " + EXPIRY.format(expiresAt));
            final long remaining = Duration.between(Instant.now(), expiresAt).toMillis();
            expirationTimer.setInitialDelay((int) Math.clamp(remaining + 1, 1, Integer.MAX_VALUE));
            expirationTimer.restart();
        }
        updateButtons();
    }

    void statusFailed() {
        clearCode();
        expiry.setText("Couldn't check the share code.");
        retry.setVisible(selectedPlan != null);
        updateButtons();
    }

    void ownerFailure(String message) {
        status.setText(message);
        clearCode();
        loadStatus();
        updateButtons();
    }

    private void clearCode() {
        expiresAt = null;
        expirationTimer.stop();
        retry.setVisible(false);
        generatedCode.setText("");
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
        retry.setEnabled(!busy);
        revoke.setEnabled(!busy && expiresAt != null);
        copyCode.setEnabled(!busy && expiresAt != null && !generatedCode.getText().isEmpty());
    }
}
