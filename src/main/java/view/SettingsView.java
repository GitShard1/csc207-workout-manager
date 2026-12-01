package view;

import interface_adapter.logout.LogOutController;
import interface_adapter.settings.ChangePasswordController;
import interface_adapter.settings.SettingsState;
import interface_adapter.settings.SettingsViewModel;

import javax.swing.JPasswordField;

/**
 * The View for Settings: Change Password (#22) and Log Out.
 * Built on AccountForm, so it gets the same layout, errors and busy state as Log In.
 */
public final class SettingsView extends AccountForm {
    private final ChangePasswordController changePasswordController;
    private final LogOutController logOutController;

    private final JPasswordField currentPasswordField;
    private final JPasswordField newPasswordField;
    private final JPasswordField confirmPasswordField;

    public SettingsView(SettingsViewModel settingsViewModel, ChangePasswordController changePasswordController,
                        LogOutController logOutController) {
        super(SettingsViewModel.TITLE);
        this.changePasswordController = changePasswordController;
        this.logOutController = logOutController;

        currentPasswordField = addPasswordField("Current password", 'C');
        newPasswordField = addPasswordField("New password", 'N');
        confirmPasswordField = addPasswordField("Confirm new password", 'M');
        // Log Out sits in the form's second button slot (Register on Log In), so it's off while a change runs
        addActions("Change Password", "Log Out", this::logOut);

        // Redraw whenever the presenter updates the view model
        settingsViewModel.addPropertyChangeListener(event ->
                SwingThreads.onEdt(() -> render((SettingsState) event.getNewValue())));
    }

    /** Change Password button (or Enter in a field). */
    @Override
    protected void submit() {
        // Read without clearing, so a typo doesn't make you retype everything (cleared on success in render)
        final String currentPassword = readPassword(currentPasswordField);
        final String newPassword = readPassword(newPasswordField);
        final String confirmPassword = readPassword(confirmPasswordField);

        startAction("Changing password…");

        // Off the Swing thread, since this goes over the network
        SwingThreads.inBackground(
                () -> changePasswordController.execute(currentPassword, newPassword, confirmPassword),
                this::showUnexpectedError,
                this::finishAction);
    }

    /** Log Out button. Moved here from the Dashboard. */
    private void logOut() {
        startAction("Logging out…");

        // The presenter switches to Log In, and leaving this page clears the typed passwords
        SwingThreads.inBackground(logOutController::logOut, this::showUnexpectedError, this::finishAction);
    }

    private void showUnexpectedError() {
        showFormError("Something went wrong. Please try again.", currentPasswordField);
    }

    private void render(SettingsState state) {
        clearMessages();

        if (state.getPasswordError() != null) {
            showFormError(state.getPasswordError(), currentPasswordField);

        } else if (state.getPasswordMessage() != null) {
            showNotice(state.getPasswordMessage());

            // Changed, so the old typed passwords aren't needed anymore
            currentPasswordField.setText("");
            newPasswordField.setText("");
            confirmPasswordField.setText("");
        }
    }
}
