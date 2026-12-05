package view;

import org.junit.jupiter.api.Test;

import javax.swing.CellRendererPane;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.plaf.basic.BasicComboPopup;
import java.awt.Dimension;
import java.awt.Font;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FontScalerTest {
    private static final Dimension BASE = new Dimension(1000, 600);

    @Test
    void scaleFollowsTheTighterSideAndStaysInRange() {
        assertEquals(1.0, FontScaler.scaleFor(BASE, new Dimension(1000, 600)), 1e-9);
        // Wider only: height limits it
        assertEquals(1.0, FontScaler.scaleFor(BASE, new Dimension(2000, 600)), 1e-9);
        assertEquals(1.5, FontScaler.scaleFor(BASE, new Dimension(1500, 900)), 1e-9);
        assertEquals(1.25, FontScaler.scaleFor(BASE, new Dimension(1270, 760)), 1e-9);
        assertEquals(FontScaler.MAX_SCALE, FontScaler.scaleFor(BASE, new Dimension(4000, 3000)), 1e-9);
        assertEquals(1.0, FontScaler.scaleFor(BASE, new Dimension(800, 500)), 1e-9);
    }

    @Test
    void dropdownListsKeepTheDropdownsFont() {
        final JComboBox<Object> combo = new JComboBox<>(new Object[] {"Any"});
        final BasicComboPopup popup = new BasicComboPopup(combo);
        final float listSize = popup.getList().getFont().getSize2D();

        FontScaler.scaleTree(popup, 1.5);

        assertEquals(listSize, popup.getList().getFont().getSize2D(), 0.01);
    }

    @Test
    void textKeepsItsStyleAndRelativeSizeAndScalesBackDown() {
        final JPanel page = new JPanel();
        final JLabel title = new JLabel("Title");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        final JLabel body = new JLabel("Body");
        body.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        final JTable table = new JTable(1, 1);
        table.setRowHeight(20);
        page.add(title);
        page.add(body);
        page.add(table);

        // A renderer last painted with the table's font must not be scaled on top of it
        final CellRendererPane renderers = new CellRendererPane();
        final JLabel renderer = new JLabel("cell");
        renderer.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        renderers.add(renderer);
        page.add(renderers);

        FontScaler.scaleTree(page, 1.5);
        assertEquals(12f, renderer.getFont().getSize2D(), 0.01);
        assertEquals(30f, title.getFont().getSize2D(), 0.01);
        assertEquals(Font.BOLD, title.getFont().getStyle());
        assertEquals(15f, body.getFont().getSize2D(), 0.01);
        assertEquals(30, table.getRowHeight());

        // Applying the same scale again changes nothing; going back to 1 restores the original sizes
        FontScaler.scaleTree(page, 1.5);
        assertEquals(30f, title.getFont().getSize2D(), 0.01);
        FontScaler.scaleTree(page, 1);
        assertEquals(20f, title.getFont().getSize2D(), 0.01);
        assertEquals(10f, body.getFont().getSize2D(), 0.01);
        assertEquals(20, table.getRowHeight());
    }
}
