package view;

import interface_adapter.ViewManagerModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Component;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

/** Checks the sidebar: signed-in screens show next to it, log in fills the whole window. */
class ViewManagerTest {
    private final ViewManagerModel viewManagerModel = new ViewManagerModel("log in");

    private ViewManager views;
    private JPanel logIn;
    private JPanel home;
    private JPanel following;
    private JPanel guarded;
    private boolean allowLeaving;
    private int leaveAsked;

    @BeforeEach
    void buildViews() throws Exception {
        onEdt(() -> {
            logIn = new JPanel();
            home = new JPanel();
            following = new JPanel();

            views = new ViewManager(viewManagerModel);
            views.addView("log in", logIn);
            views.addSignedInView("home", "Dashboard", home);
            views.addSignedInView("following", "Following", following);
            guarded = new JPanel();
            views.addSignedInDetailView("guarded", "home", guarded, () -> {
                leaveAsked++;
                return allowLeaving;
            });
        });
    }

    @Test
    void logInFillsTheWindowWithoutTheSidebar() throws Exception {
        onEdt(() -> {
            assertTrue(onScreen(logIn));
            assertFalse(onScreen(home));
            assertFalse(onScreen(sidebarButton("Dashboard")));
        });
    }

    @Test
    void signedInScreenShowsNextToTheSidebarWithItsButtonSelected() throws Exception {
        onEdt(() -> {
            viewManagerModel.setState("home");

            assertTrue(onScreen(home));
            assertTrue(onScreen(sidebarButton("Dashboard")));
            assertFalse(onScreen(logIn));
            assertTrue(sidebarButton("Dashboard").isSelected());
        });
    }

    @Test
    void clickingASidebarButtonSwitchesTheScreen() throws Exception {
        onEdt(() -> {
            viewManagerModel.setState("home");
            sidebarButton("Following").doClick(0);

            assertEquals("following", viewManagerModel.getState());
            assertTrue(onScreen(following));
            assertFalse(onScreen(home));
            assertTrue(sidebarButton("Following").isSelected());
            assertFalse(sidebarButton("Dashboard").isSelected());
        });
    }

    @Test
    void signedInScreenIsShownOnEverySignInAndHiddenOnSignOut() throws Exception {
        final AtomicInteger shown = new AtomicInteger();
        final AtomicInteger hidden = new AtomicInteger();
        onEdt(() -> home.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                shown.incrementAndGet();
            }

            @Override
            public void componentHidden(ComponentEvent event) {
                hidden.incrementAndGet();
            }
        }));

        onEdt(() -> viewManagerModel.setState("home"));
        await(() -> shown.get() == 1);
        onEdt(() -> viewManagerModel.setState("log in"));
        await(() -> hidden.get() == 1);
        onEdt(() -> viewManagerModel.setState("home"));
        await(() -> shown.get() == 2);
    }

    @Test
    void sidebarStaysWhenTheScreenSaysNo() throws Exception {
        onEdt(() -> {
            viewManagerModel.setState("guarded");
            sidebarButton("Following").doClick(0);

            assertEquals(1, leaveAsked);
            assertEquals("guarded", viewManagerModel.getState());
            assertTrue(onScreen(guarded));
            assertTrue(sidebarButton("Dashboard").isSelected());
            assertFalse(sidebarButton("Following").isSelected());
        });
    }

    @Test
    void sidebarLeavesWhenTheScreenSaysYes() throws Exception {
        onEdt(() -> {
            allowLeaving = true;
            viewManagerModel.setState("guarded");
            sidebarButton("Following").doClick(0);

            assertEquals(1, leaveAsked);
            assertEquals("following", viewManagerModel.getState());
            assertTrue(onScreen(following));
        });
    }

    @Test
    void sidebarDoesNotAskScreensWithoutACheck() throws Exception {
        onEdt(() -> {
            viewManagerModel.setState("home");
            sidebarButton("Following").doClick(0);

            assertEquals(0, leaveAsked);
            assertEquals("following", viewManagerModel.getState());
        });
    }

    private JToggleButton sidebarButton(String label) {
        return find(views, JToggleButton.class, button -> label.equals(button.getText()));
    }

    // Cards hide screens with setVisible, so a screen is on screen only if it and every parent up to views are visible
    private boolean onScreen(Component component) {
        for (Component current = component; current != views; current = current.getParent()) {
            if (!current.isVisible()) {
                return false;
            }
        }

        return true;
    }
}
