package view;

import interface_adapter.build_ai_plan.BuildAiPlanController;
import interface_adapter.build_ai_plan.BuildAiPlanState;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import use_case.build_ai_plan.AiPlanLimits;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.function.Consumer;

/**
 * The content of the Build with AI dialog on Workout Plans: the user describes their goals and asks for a plan.
 * A failure is shown here and the text stays, so the user can change it and try again.
 */
final class AiPlanPanel extends JPanel {
    static final String PRIVACY_NOTICE = "Your description is sent to OpenAI to build the plan. "
            + "Nothing else about you is sent.";

    private final JTextArea goals = new JTextArea(8, 48);
    private final JLabel length = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JButton cancel = new JButton("Cancel");
    private final JButton build = new JButton("Build plan");

    /**
     * @param runner   runs a controller call off the Swing thread, with the page busy meanwhile
     * @param onCancel closes the dialog
     */
    AiPlanPanel(BuildAiPlanViewModel viewModel, BuildAiPlanController controller, Consumer<Runnable> runner,
                Runnable onCancel) {
        super(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        final JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.PAGE_AXIS));
        final JLabel prompt = new JLabel("Describe your goals");
        prompt.setLabelFor(goals);
        header.add(prompt);
        header.add(new JLabel(wrapped("For example, what you want to improve, how often you train, "
                + "what equipment you have and how experienced you are.")));
        add(header, BorderLayout.NORTH);

        goals.setName("AI plan goals");
        goals.setLineWrap(true);
        goals.setWrapStyleWord(true);
        add(new JScrollPane(goals), BorderLayout.CENTER);

        final JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.PAGE_AXIS));
        length.setName("AI plan length");
        footer.add(length);
        footer.add(new JLabel(wrapped(PRIVACY_NOTICE)));
        status.setName("AI plan status");
        footer.add(status);
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel);
        actions.add(build);
        actions.setAlignmentX(LEFT_ALIGNMENT);
        footer.add(actions);
        add(footer, BorderLayout.SOUTH);

        goals.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                showLength();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                showLength();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                showLength();
            }
        });
        showLength();

        build.addActionListener(event -> {
            final String text = goals.getText();
            status.setText("Building your plan...");
            runner.accept(() -> controller.execute(text));
        });
        cancel.addActionListener(event -> onCancel.run());

        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() ->
                showState((BuildAiPlanState) event.getNewValue())));
    }

    void focusGoals() {
        goals.requestFocusInWindow();
    }

    /** Disables the controls while a request is out, so it can't be sent twice or the dialog closed under it. */
    void setBusy(boolean busy) {
        goals.setEnabled(!busy);
        build.setEnabled(!busy);
        cancel.setEnabled(!busy);
    }

    boolean isBusy() {
        return !cancel.isEnabled();
    }

    void showRequestFailure() {
        status.setText("Something went wrong. Please try again.");
    }

    /** Forgets the text and any message, so the next visit (maybe another account) starts empty. */
    void clear() {
        goals.setText("");
        status.setText(" ");
    }

    private void showState(BuildAiPlanState state) {
        status.setText(state.error() == null ? " " : state.error());
    }

    private void showLength() {
        final String text = goals.getText().strip();
        length.setText(text.codePointCount(0, text.length()) + " / " + AiPlanLimits.MAX_GOALS_LENGTH + " characters");
    }

    private static String wrapped(String text) {
        return "<html><body style='width: 380px'>" + text + "</body></html>";
    }
}
