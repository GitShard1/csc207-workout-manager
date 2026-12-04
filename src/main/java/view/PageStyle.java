package view;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;

/**
 * The look and page layout the screens share (Dashboard, Workout History, Following, log in), so they match and
 * change in one place. Plain Swing on purpose: white cards with a thin grey line, and slightly bigger text for
 * what matters.
 */
final class PageStyle {
    // The app's one colour (the log in card's green), used lightly: picked rows and personal records
    static final Color ACCENT = new Color(0x33603F);
    static final Color ACCENT_LIGHT = new Color(0xDCEBDF);
    static final Color CARD_LINE = new Color(0xD4D4D4);
    static final Color MUTED_TEXT = new Color(0x6B6F6B);

    // Space between cards, and inside them
    static final int GAP = 14;

    // Every cell gets the same space before its text, so one border is shared
    private static final EmptyBorder CELL_PADDING = new EmptyBorder(0, 5, 0, 5);

    private PageStyle() { }

    /**
     * Gives this page one column at the top and returns it to add to. The column sits in NORTH, which only gets
     * the height it needs, so a bigger window never stretches the page's cards.
     */
    static JPanel page(JPanel view) {
        view.setLayout(new BorderLayout());
        final JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.PAGE_AXIS));
        column.setBorder(new EmptyBorder(20, 24, 20, 24));
        view.add(column, BorderLayout.NORTH);
        return column;
    }

    /** Adds to a BoxLayout column on the left (BoxLayout lines things up by each part's own alignment). */
    static void addLeft(JComponent parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }

    /** Makes this panel a white box with a thin grey line and this much space inside. */
    static void makeCard(JComponent panel, int padding) {
        panel.setOpaque(true);
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CARD_LINE),
                new EmptyBorder(padding, padding, padding, padding)));
    }

    /**
     * A table people read but don't edit, exactly this many rows tall (it scrolls past that), like the Figma's:
     * roomy rows with a little space before the text, a line between rows only, white under the last row.
     * Rows go in through its DefaultTableModel. widths are the columns' starting widths (they keep that ratio).
     */
    static JTable readOnlyTable(String[] columns, int rowsShown, int... widths) {
        final JTable table = new JTable(new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        table.setRowHeight(table.getRowHeight() + 8);
        table.setShowVerticalLines(false);
        table.setGridColor(CARD_LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(ACCENT_LIGHT);
        table.setSelectionForeground(table.getForeground());
        table.setDefaultRenderer(Object.class, new PaddedCell());
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        table.setPreferredScrollableViewportSize(new Dimension(400, table.getRowHeight() * rowsShown));
        return table;
    }

    /** Second lines under the main text ("+2 from last month"), in grey so the main text stands out. */
    static JLabel muted(JLabel label) {
        label.setForeground(MUTED_TEXT);
        return label;
    }

    /** Titles and the numbers that matter, a bit bigger (not bold). */
    static JLabel bigger(JLabel label) {
        label.setFont(label.getFont().deriveFont(label.getFont().getSize2D() + 6));
        return label;
    }

    /** A card's title: a little bigger than the text under it (not bold). */
    static JLabel cardTitle(JLabel label) {
        label.setFont(label.getFont().deriveFont(label.getFont().getSize2D() + 2));
        return label;
    }

    // The normal cell, with some space before the text (Swing resets the border every time, so it's set here)
    private static final class PaddedCell extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setBorder(CELL_PADDING);
            return this;
        }
    }
}
