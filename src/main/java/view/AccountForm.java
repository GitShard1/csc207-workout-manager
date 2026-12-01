package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Layout and behaviour shared by the account forms. Subclasses add their fields, then call
 * {@link #addActions}. A form clears itself whenever it is hidden. A form made with a subtitle is shown as a white
 * card in the middle of the window, with a full-width submit button (the log-in screen).
 */
abstract class AccountForm extends JPanel {
    private static final int COLUMNS = 34;
    private static final Color BRAND = new Color(0x33603F);
    private static final Color CARD_BORDER = new Color(0xD9DDD9);
    private static final Color MUTED_TEXT = new Color(0x6B6F6B);
    private static final Color ERROR_TEXT = new Color(0xB3261E);

    private final GridBagConstraints row = new GridBagConstraints();
    // Everything the form shows; the form itself, or a card centered in it
    private final JPanel content;
    private final boolean card;
    private final Map<JTextField, JLabel> fieldErrors = new LinkedHashMap<>();
    private final JTextArea status = new JTextArea(3, COLUMNS);
    private JButton submit;
    private JButton navigate;
    private JTextField pendingFocus;

    AccountForm(String title) {
        this(title, null);
    }

    /**
     * A form shown as a centered card: the title large in the brand colour, the subtitle under it.
     *
     * @param title    the card's heading
     * @param subtitle one line under the heading, or {@code null} for a plain full-width form
     */
    AccountForm(String title, String subtitle) {
        super(new GridBagLayout());
        card = subtitle != null;
        content = card ? new JPanel(new GridBagLayout()) : this;
        setBorder(new EmptyBorder(16, 20, 16, 20));
        row.gridx = 0;
        row.weightx = 1;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.anchor = GridBagConstraints.NORTHWEST;
        final JLabel heading = new JLabel(title);
        heading.setName("Form title");
        content.add(heading, row);
        if (card) {
            heading.setFont(heading.getFont().deriveFont(Font.BOLD, heading.getFont().getSize2D() + 14));
            heading.setForeground(BRAND);
            final JLabel under = new JLabel(subtitle);
            under.setForeground(MUTED_TEXT);
            row.insets = new Insets(6, 0, 6, 0);
            content.add(under, row);
            row.insets = new Insets(0, 0, 0, 0);
            buildCard();
        }
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                focusFirstField();
            }

            @Override
            public void componentHidden(ComponentEvent event) {
                reset();
            }
        });
    }

    /** Called when the user submits the form. */
    protected abstract void submit();

    protected JTextField addTextField(String label, char mnemonic) {
        return addField(label, mnemonic, new JTextField(COLUMNS));
    }

    protected JPasswordField addPasswordField(String label, char mnemonic) {
        return addField(label, mnemonic, new JPasswordField(COLUMNS));
    }

    private <T extends JTextField> T addField(String labelText, char mnemonic, T input) {
        final JLabel label = new JLabel(labelText);
        label.setLabelFor(input);
        label.setDisplayedMnemonic(mnemonic);
        row.insets = new Insets(5, 0, 0, 0);
        content.add(label, row);
        row.insets = new Insets(0, 0, 0, 0);
        content.add(input, row);
        input.addActionListener(event -> submit());

        final JLabel error = new JLabel(" ");
        error.setName(labelText + " error");
        content.add(error, row);
        fieldErrors.put(input, error);
        return input;
    }

    protected void addActions(String submitText) {
        addActions(submitText, null, null);
    }

    /**
     * Adds the status line and the buttons. On a card, the submit button spans the card, and the navigate button
     * sits under a line with {@code navigatePrompt} beside it.
     */
    protected void addActions(String submitText, String navigatePrompt, String navigateText,
                              Runnable navigateAction) {
        if (!card) {
            addActions(submitText, navigateText, navigateAction);
            return;
        }
        addStatus();
        submit = new JButton(submitText);
        submit.addActionListener(event -> submit());
        styleAsPrimary(submit);
        row.insets = new Insets(4, 0, 12, 0);
        content.add(submit, row);
        row.insets = new Insets(0, 0, 12, 0);
        final JSeparator divider = new JSeparator();
        divider.setForeground(CARD_BORDER);
        content.add(divider, row);
        row.insets = new Insets(0, 0, 0, 0);

        navigate = new JButton(navigateText);
        navigate.addActionListener(event -> navigateAction.run());
        final JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        final JLabel prompt = new JLabel(navigatePrompt);
        prompt.setForeground(MUTED_TEXT);
        footer.add(prompt, BorderLayout.WEST);
        footer.add(navigate, BorderLayout.EAST);
        content.add(footer, row);
    }

    protected void addActions(String submitText, String navigateText, Runnable navigateAction) {
        addStatus();

        submit = new JButton(submitText);
        submit.addActionListener(event -> submit());
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        actions.add(submit);
        if (navigateAction != null) {
            navigate = new JButton(navigateText);
            navigate.addActionListener(event -> navigateAction.run());
            actions.add(navigate);
        }
        add(actions, row);
        row.weighty = 1;
        add(new JPanel(), row);
    }

    private void addStatus() {
        status.setName("Form status");
        status.setEditable(false);
        status.setFocusable(false);
        status.setOpaque(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setFont(new JLabel().getFont());
        content.add(status, row);
    }

    // The card sits in the middle of the window, as wide as its fields, whatever the window's size
    private void buildCard() {
        content.setOpaque(true);
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createEmptyBorder(24, 26, 22, 26)));
        final GridBagConstraints center = new GridBagConstraints();
        center.anchor = GridBagConstraints.CENTER;
        add(content, center);
        // One line is enough for an error; longer ones wrap and grow
        status.setRows(1);
    }

    // Filled with the brand colour; the system look ignores a button's background unless it paints its own
    private static void styleAsPrimary(JButton button) {
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBackground(BRAND);
        button.setForeground(Color.WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD));
        button.setBorder(new EmptyBorder(7, 12, 7, 12));
    }

    /** Disables the form and shows progress while a controller call runs. */
    protected void startAction(String progressMessage) {
        clearMessages();
        status.setForeground(getForeground());
        status.setText(progressMessage);
        setBusy(true);
    }

    protected void finishAction() {
        setBusy(false);
        if (pendingFocus != null) {
            pendingFocus.requestFocusInWindow();
            pendingFocus = null;
        }
    }

    protected void showNotice(String message) {
        status.setForeground(getForeground());
        status.setText(message);
    }

    protected void showFieldError(JTextField field, String message) {
        final String text = "Error: " + message;
        fieldErrors.get(field).setText(text);
        field.getAccessibleContext().setAccessibleDescription(text);
        focus(field);
    }

    /** Shows an error that isn't about one field, then moves focus to {@code retryField}. */
    protected void showFormError(String message, JTextField retryField) {
        status.setForeground(ERROR_TEXT);
        status.setText("Error: " + message);
        focus(retryField);
    }

    // Disabled fields can't take focus, so wait until the running action finishes.
    private void focus(JTextField field) {
        if (field.isEnabled()) {
            field.requestFocusInWindow();
        } else {
            pendingFocus = field;
        }
    }

    protected void clearMessages() {
        status.setText("");
        fieldErrors.forEach((field, error) -> {
            error.setText(" ");
            field.getAccessibleContext().setAccessibleDescription(null);
        });
    }

    /** Reads a password without clearing the field, so the user can fix a typo after an error. */
    protected static String readPassword(JPasswordField field) {
        return new String(field.getPassword());
    }

    /** Reads a password and clears the field, so it is never left on screen after a submission. */
    protected static String takePassword(JPasswordField field) {
        final String password = readPassword(field);
        field.setText("");
        return password;
    }

    public void focusFirstField() {
        if (getRootPane() != null) {
            getRootPane().setDefaultButton(submit);
        }
        fieldErrors.keySet().iterator().next().requestFocusInWindow();
    }

    private void reset() {
        pendingFocus = null;
        fieldErrors.keySet().forEach(field -> field.setText(""));
        clearMessages();
        setBusy(false);
    }

    private void setBusy(boolean busy) {
        submit.setEnabled(!busy);
        if (navigate != null) {
            navigate.setEnabled(!busy);
        }
        fieldErrors.keySet().forEach(field -> field.setEnabled(!busy));
    }
}
