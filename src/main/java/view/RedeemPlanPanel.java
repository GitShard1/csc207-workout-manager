package view;

import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingState;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

import static view.PlanSharingPanel.row;

/** Code entry, preview and idempotent saving in the Add from code dialog. */
final class RedeemPlanPanel extends JPanel {
    private final PlanSharingController controller;
    private final Consumer<Runnable> run;
    private final LongSupplier sessionGeneration;
    private final JButton preview = new JButton("Preview plan");
    private final JButton save = new JButton("Save copy");
    private final JButton cancel = new JButton("Cancel");
    private final JTextField enteredCode = new JTextField(26);
    private final JLabel previewName = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel exercises =
            new DefaultTableModel(new String[]{"Exercise", "Sets", "Reps", "Weight (kg)"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final Map<String, UUID> pendingCopies = new HashMap<>();
    private long generation;
    private String revision;
    private boolean busy;

    RedeemPlanPanel(PlanSharingController controller, Consumer<Runnable> run, LongSupplier sessionGeneration,
                    Runnable close) {
        this.controller = controller;
        this.run = run;
        this.sessionGeneration = sessionGeneration;
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        final JLabel codeLabel = new JLabel("Share code");
        codeLabel.setLabelFor(enteredCode);
        add(row(codeLabel, enteredCode, preview));
        previewName.setName("Shared plan name");
        previewName.putClientProperty("html.disable", true);
        add(row(previewName));
        final JTable previewTable = new JTable(exercises);
        previewTable.setName("Shared plan exercises");
        previewTable.setPreferredScrollableViewportSize(new Dimension(350, 145));
        final var renderer = new DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", true);
        previewTable.setDefaultRenderer(Object.class, renderer);
        add(new JScrollPane(previewTable));
        add(row(status));
        status.setName("Redemption status");
        add(row(save, cancel));
        cancel.addActionListener(event -> close.run());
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
        updateButtons();
    }

    void clear() {
        if (generation != sessionGeneration.getAsLong()) {
            pendingCopies.clear();
            generation = sessionGeneration.getAsLong();
        }
        enteredCode.setText("");
        clearPreview();
        status.setText(" ");
    }

    void focusCode() {
        enteredCode.requestFocusInWindow();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateButtons();
    }

    private void previewCode() {
        final String code = enteredCode.getText();
        clearPreview();
        status.setText("Opening preview...");
        run.accept(() -> controller.preview(code));
    }

    private void saveCopy() {
        final String code = enteredCode.getText().strip().toLowerCase(Locale.ROOT);
        final UUID requestId = pendingCopies.computeIfAbsent(code, ignored -> UUID.randomUUID());
        final String shownRevision = revision;
        status.setText("Saving copy...");
        run.accept(() -> controller.copy(code, shownRevision, requestId));
    }

    void saved() {
        pendingCopies.remove(enteredCode.getText().strip().toLowerCase(Locale.ROOT));
    }

    void showFailure(String message, boolean discardPreview) {
        if (discardPreview) {
            clearPreview();
        }
        status.setText(message);
    }

    void showPreview(PlanSharingState.Preview plan) {
        revision = plan.revision();
        previewName.setText(plan.name());
        for (var exercise : plan.exercises()) {
            exercises.addRow(new Object[]{exercise.name(), exercise.sets(), exercise.reps(), exercise.weight()});
        }
        status.setText(" ");
        updateButtons();
    }

    private void clearPreview() {
        revision = null;
        previewName.setText(" ");
        exercises.setRowCount(0);
        updateButtons();
    }

    private void updateButtons() {
        cancel.setEnabled(!busy);
        enteredCode.setEnabled(!busy);
        preview.setEnabled(!busy && !enteredCode.getText().isBlank());
        save.setEnabled(!busy && revision != null);
    }
}
