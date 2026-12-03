package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.login.LogInViewModel;
import interface_adapter.register.RegisterController;
import interface_adapter.register.RegisterState;
import interface_adapter.register.RegisterViewModel;

import javax.swing.JPasswordField;
import javax.swing.JTextField;

public final class RegisterView extends AccountForm {
    static final String TITLE = "Create an account";
    static final String SUBTITLE = "Create an account to start tracking your workouts.";
    static final String BACK_TO_LOG_IN = "Log in";

    private final RegisterController controller;
    private final JTextField email;
    private final JTextField username;
    private final JTextField displayName;
    private final JPasswordField password;
    private final JPasswordField confirmation;

    public RegisterView(RegisterViewModel viewModel, RegisterController controller, ViewManagerModel viewManager) {
        super(TITLE, SUBTITLE);
        this.controller = controller;
        email = addTextField("Email", 'E');
        username = addTextField("Username", 'U');
        displayName = addTextField("Display name", 'D');
        password = addPasswordField("Password", 'P');
        confirmation = addPasswordField("Confirm password", 'C');
        addActions("Register", "Already have an account?", BACK_TO_LOG_IN,
                () -> viewManager.setState(LogInViewModel.VIEW_NAME));
        viewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> render((RegisterState) event.getNewValue())));
    }

    @Override
    protected void submit() {
        final String submittedEmail = email.getText();
        final String submittedUsername = username.getText();
        final String submittedDisplayName = displayName.getText();
        final String submittedPassword = takePassword(password);
        final String submittedConfirmation = takePassword(confirmation);
        startAction("Registering…");
        SwingThreads.inBackground(() -> controller.register(submittedEmail, submittedUsername, submittedDisplayName,
                        submittedPassword, submittedConfirmation),
                () -> showFormError("Registration was interrupted. Try logging in before registering again.", password),
                this::finishAction);
    }

    private void render(RegisterState state) {
        clearMessages();
        if (state.error() == null) {
            return;
        }
        switch (state.errorField()) {
            case EMAIL -> showFieldError(email, state.error());
            case USERNAME -> showFieldError(username, state.error());
            case DISPLAY_NAME -> showFieldError(displayName, state.error());
            case PASSWORD -> showFieldError(password, state.error());
            case CONFIRM_PASSWORD -> showFieldError(confirmation, state.error());
            case FORM -> showFormError(state.error(), password);
        }
    }
}
