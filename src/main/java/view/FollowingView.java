package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.following.FollowingController;
import interface_adapter.following.FollowingState;
import interface_adapter.following.FollowingViewModel;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;
import java.util.UUID;

public final class FollowingView extends JPanel {
    private final FollowingViewModel viewModel;
    private final FollowingController controller;
    private final JTextField username = new JTextField(24);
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
        super(new BorderLayout());
        this.viewModel = viewModel;
        this.controller = controller;

        // Same layout as the Dashboard and Workout History: header, then cards that keep their own height
        final JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.PAGE_AXIS));
        page.setBorder(new EmptyBorder(20, 24, 20, 24));
        add(page, BorderLayout.NORTH);
        addLeft(page, PageStyle.bigger(new JLabel(FollowingViewModel.TITLE)));
        final JLabel subtitle = PageStyle.muted(new JLabel("Find people by username and keep up with their workouts."));
        subtitle.setBorder(new EmptyBorder(0, 0, 14, 0));
        addLeft(page, subtitle);

        // Search card: username + Search, then the account found (Follow) and what's happening
        final JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setLabelFor(username);
        final JPanel searchRow = row();
        searchRow.add(usernameLabel);
        searchRow.add(username);
        searchRow.add(search);
        final JPanel resultRow = row();
        resultRow.add(follow);
        result.setName("Account result");
        resultRow.add(result);
        status.setName("Following status");
        // Lined up with the rows above it (they have a 6px gap on the left)
        status.setBorder(new EmptyBorder(2, 6, 0, 0));
        final JPanel searchCard = new JPanel();
        searchCard.setLayout(new BoxLayout(searchCard, BoxLayout.PAGE_AXIS));
        PageStyle.makeCard(searchCard, 14);
        final JLabel searchTitle = PageStyle.cardTitle(new JLabel("Find an account"));
        searchTitle.setBorder(new EmptyBorder(0, 6, 4, 0));
        addLeft(searchCard, searchTitle);
        addLeft(searchCard, searchRow);
        addLeft(searchCard, resultRow);
        addLeft(searchCard, PageStyle.muted(status));
        addLeft(page, searchCard);

        // Following card: the accounts with their last workout, Refresh / Unfollow under them
        final JLabel listLabel = PageStyle.cardTitle(new JLabel("Following"));
        listLabel.setLabelFor(accounts);
        accounts.setVisibleRowCount(5);
        accounts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        accounts.setSelectionBackground(PageStyle.ACCENT_LIGHT);
        accounts.setSelectionForeground(accounts.getForeground());
        configureAccountRenderer();
        final JPanel listHeader = new JPanel(new BorderLayout());
        listHeader.setOpaque(false);
        listHeader.add(listLabel, BorderLayout.WEST);
        listHeader.add(refresh, BorderLayout.EAST);
        final JPanel actions = row();
        actions.add(unfollow);
        final JPanel listCard = new JPanel(new BorderLayout(0, 10));
        PageStyle.makeCard(listCard, 14);
        listCard.add(listHeader, BorderLayout.NORTH);
        listCard.add(new JScrollPane(accounts), BorderLayout.CENTER);
        listCard.add(actions, BorderLayout.SOUTH);
        page.add(Box.createVerticalStrut(14));
        addLeft(page, listCard);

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
        row.setBorder(new EmptyBorder(4, 4, 6, 4));
        row.add(account, BorderLayout.NORTH);
        row.add(activity, BorderLayout.CENTER);
        activity.setBorder(new EmptyBorder(0, 2, 0, 2));
        accounts.setCellRenderer((list, item, index, selected, focused) -> {
            account.getListCellRendererComponent(list, item.label(), index, selected, focused);
            activity.setText(item.activity());
            activity.setFont(account.getFont());
            // Last workout in grey under the name, like the Dashboard's second lines
            activity.setForeground(selected ? account.getForeground() : PageStyle.MUTED_TEXT);
            row.setBackground(account.getBackground());
            return row;
        });
    }

    // A row of parts that lets the card's white show through
    private static JPanel row() {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 4));
        row.setOpaque(false);
        return row;
    }

    // BoxLayout lines things up by each part's alignment, so keep them all on the left
    private static void addLeft(JPanel parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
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
