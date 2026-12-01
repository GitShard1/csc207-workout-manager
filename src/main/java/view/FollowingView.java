package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.following.FollowingController;
import interface_adapter.following.FollowingState;
import interface_adapter.following.FollowingViewModel;

import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.UUID;

public final class FollowingView extends JPanel {
    private final FollowingViewModel viewModel;
    private final FollowingController controller;
    private final JTextField username = new JTextField(16);
    private final JButton search = new JButton("Search");
    private final JLabel result = new JLabel();
    private final JButton follow = new JButton("Follow");
    private final JLabel status = new JLabel(" ");
    private final JList<FollowingState.Item> accounts = new JList<>();
    private final JButton refresh = new JButton("Refresh");
    private final JButton unfollow = new JButton("Unfollow");
    private List<FollowingState.Item> renderedAccounts = List.of();
    private final PageCalls calls;

    public FollowingView(FollowingViewModel viewModel, FollowingController controller, ViewManagerModel viewManager) {
        super(new BorderLayout(0, 8));
        this.viewModel = viewModel;
        this.controller = controller;
        setBorder(new EmptyBorder(16, 20, 16, 20));

        final JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.PAGE_AXIS));
        final JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setLabelFor(username);
        final JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEADING));
        searchRow.add(usernameLabel);
        searchRow.add(username);
        searchRow.add(search);
        form.add(searchRow);
        final JPanel resultRow = new JPanel(new FlowLayout(FlowLayout.LEADING));
        resultRow.add(follow);
        result.setName("Account result");
        resultRow.add(result);
        form.add(resultRow);
        status.setName("Following status");
        form.add(status);
        final JLabel listLabel = new JLabel("Following");
        listLabel.setLabelFor(accounts);
        form.add(listLabel);
        add(form, BorderLayout.NORTH);

        accounts.setVisibleRowCount(5);
        accounts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        configureAccountRenderer();
        add(new JScrollPane(accounts), BorderLayout.CENTER);
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        actions.add(refresh);
        actions.add(unfollow);
        add(actions, BorderLayout.SOUTH);

        username.addActionListener(event -> search.doClick(0));
        search.addActionListener(event -> {
            final String query = username.getText();
            run("Searching...", () -> controller.findAccount(query));
        });
        follow.addActionListener(event -> {
            final FollowingState.Item account = viewModel.getState().result();
            if (account != null) {
                run("Saving follow...", () -> controller.follow(account.accountId()));
            }
        });
        accounts.addListSelectionListener(event -> updateUnfollowButton());
        unfollow.addActionListener(event -> {
            final FollowingState.Item selected = accounts.getSelectedValue();
            if (selected != null) {
                final UUID selectedId = selected.accountId();
                run("Removing follow...", () -> controller.unfollow(selectedId));
            }
        });
        refresh.addActionListener(event -> loadFollowing());
        // Clear bookmarks and searches when leaving to keep them private across sign-ins.
        calls = new PageCalls(viewModel.getViewName(), viewManager, this::setBusy, this::loadFollowing,
                this::clear, () -> viewModel.setState(FollowingState.empty()));

        viewModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (calls.acceptsResults()) {
                render((FollowingState) event.getNewValue());
            }
        }));
        render(viewModel.getState());
        setBusy(false);
    }

    private void loadFollowing() {
        calls.load(() -> run("Loading Following...", controller::loadFollowing));
    }

    private void configureAccountRenderer() {
        final DefaultListCellRenderer account = new DefaultListCellRenderer();
        account.putClientProperty("html.disable", true);
        final JLabel activity = new JLabel();
        activity.setName("Following activity");
        final JPanel row = new JPanel(new BorderLayout());
        row.add(account, BorderLayout.NORTH);
        row.add(activity, BorderLayout.CENTER);
        activity.setBorder(new EmptyBorder(0, 2, 4, 2));
        accounts.setCellRenderer((list, item, index, selected, focused) -> {
            account.getListCellRendererComponent(list, item.label(), index, selected, focused);
            activity.setText(item.activity());
            activity.setFont(account.getFont());
            activity.setForeground(account.getForeground());
            row.setBackground(account.getBackground());
            return row;
        });
    }

    private void clear() {
        viewModel.setState(FollowingState.empty());
        username.setText("");
    }

    private void run(String message, Runnable action) {
        if (calls.isBusy()) {
            return;
        }
        status.setText(message);
        calls.run(action, () -> status.setText("Something went wrong. Try again."));
    }

    private void render(FollowingState state) {
        final FollowingState.Item account = state.result();
        result.setText(account == null ? "" : account.label());
        follow.setVisible(account != null);
        // Keep the selection when a result only changes the message, including after a failed unfollow.
        if (!renderedAccounts.equals(state.accounts())) {
            renderedAccounts = state.accounts();
            final FollowingState.Item selected = accounts.getSelectedValue();
            accounts.setListData(renderedAccounts.toArray(FollowingState.Item[]::new));
            if (selected != null) {
                for (int index = 0; index < renderedAccounts.size(); index++) {
                    if (selected.accountId().equals(renderedAccounts.get(index).accountId())) {
                        accounts.setSelectedIndex(index);
                        break;
                    }
                }
            }
        }
        status.setText(state.message().isEmpty() ? " " : state.message());
    }

    private void setBusy(boolean busy) {
        username.setEnabled(!busy);
        search.setEnabled(!busy);
        follow.setEnabled(!busy);
        refresh.setEnabled(!busy);
        accounts.setEnabled(!busy);
        updateUnfollowButton();
    }

    private void updateUnfollowButton() {
        unfollow.setEnabled(!calls.isBusy() && !accounts.isSelectionEmpty());
    }
}
