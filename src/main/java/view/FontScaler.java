package view;

import javax.swing.CellRendererPane;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ContainerEvent;

/**
 * Makes the app's text grow when the window grows (up to {@link #MAX_SCALE}) and shrink back when it shrinks.
 * Swing fonts have a fixed size, so on a full-screen window they look tiny. Each component's own font is
 * remembered the first time it's seen and scaled from there, so bold titles stay bold and keep their relative size.
 * Table rows grow with their text. Components added later (a page's new rows, a dialog) get the current scale.
 */
public final class FontScaler {
    static final double MAX_SCALE = 1.6;
    // Rounded so small resizes don't restyle every component
    private static final double STEP = 0.05;
    private static final String BASE_FONT = "fontScaler.baseFont";
    private static final String APPLIED_FONT = "fontScaler.appliedFont";
    private static final String BASE_ROW_HEIGHT = "fontScaler.baseRowHeight";

    private final Dimension baseSize;
    private double scale = 1;

    private FontScaler(Dimension baseSize) {
        this.baseSize = baseSize;
    }

    /**
     * Scales the text of {@code window} and every window the app opens afterwards. Call it once, after the window
     * has its starting size: that size is where the scale is 1.
     *
     * @param window the app's main window
     */
    public static void install(Window window) {
        final FontScaler scaler = new FontScaler(window.getSize());
        window.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                scaler.rescale(window);
            }
        });
        // Dialogs and components added later start at the current scale
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            final Container parent = ((ContainerEvent) event).getContainer();
            if (event.getID() == ContainerEvent.COMPONENT_ADDED && scaler.scale != 1
                    && !(parent instanceof CellRendererPane) && !insideComboPopup(parent)) {
                scaler.apply(((ContainerEvent) event).getChild());
            }
        }, AWTEvent.CONTAINER_EVENT_MASK);
    }

    /**
     * How much bigger text should be in a window of size {@code now}. The tighter of width and height decides,
     * so text never outgrows the window in one direction.
     *
     * @param base the window's starting size
     * @param now  its current size
     * @return between 1 and {@link #MAX_SCALE}, in steps of 0.05
     */
    static double scaleFor(Dimension base, Dimension now) {
        final double grow = Math.min((double) now.width / base.width, (double) now.height / base.height);
        final double clamped = Math.max(1, Math.min(MAX_SCALE, grow));
        return Math.floor(clamped / STEP) * STEP;
    }

    private void rescale(Window window) {
        final double next = scaleFor(baseSize, window.getSize());
        if (next != scale) {
            scale = next;
            applyWithDialogs(window);
        }
    }

    // Dialogs built once and reused (like the plan editor's Add exercise) belong to the main window
    private void applyWithDialogs(Window window) {
        apply(window);
        window.validate();
        window.repaint();
        for (Window owned : window.getOwnedWindows()) {
            applyWithDialogs(owned);
        }
    }

    // A dropdown's list copies the dropdown's already scaled font when it opens
    private static boolean insideComboPopup(Component component) {
        return component instanceof ComboPopup
                || SwingUtilities.getAncestorOfClass(ComboPopup.class, component) != null;
    }

    /** Scales one component and everything inside it. */
    void apply(Component component) {
        scaleTree(component, scale);
    }

    static void scaleTree(Component component, double scale) {
        // Cell renderers and dropdown lists take their font from their table, list or dropdown; scaling them too
        // would scale their text twice
        if (component instanceof CellRendererPane || component instanceof ComboPopup) {
            return;
        }
        if (component instanceof JComponent swing) {
            scaleComponent(swing, scale);
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                scaleTree(child, scale);
            }
        }
    }

    private static void scaleComponent(JComponent component, double scale) {
        final Font current = component.getFont();
        if (current == null) {
            return;
        }
        Font base = (Font) component.getClientProperty(BASE_FONT);
        // shortcut: a font a view set after we scaled is taken as its new unscaled font; fine while views set fonts
        // in their constructors, revisit if a view starts changing fonts as it runs
        if (base == null || !current.equals(component.getClientProperty(APPLIED_FONT))) {
            base = current;
            component.putClientProperty(BASE_FONT, base);
        }
        final Font scaled = base.deriveFont((float) (base.getSize2D() * scale));
        component.setFont(scaled);
        component.putClientProperty(APPLIED_FONT, scaled);

        if (component instanceof JTable table) {
            Integer baseRowHeight = (Integer) table.getClientProperty(BASE_ROW_HEIGHT);
            if (baseRowHeight == null) {
                baseRowHeight = table.getRowHeight();
                table.putClientProperty(BASE_ROW_HEIGHT, baseRowHeight);
            }
            table.setRowHeight((int) Math.round(baseRowHeight * scale));
        }
    }
}
