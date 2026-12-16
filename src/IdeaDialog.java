import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;

/**
 * Dialog for adding, viewing, changing the status of and removing innovation ideas.
 * Uses the same Theme as the main window: dark header, rounded cards and pill status labels.
 */
public class IdeaDialog extends JDialog {
    private static final String[] STATUSES = {"Submitted", "Under review"};

    private final IdeaManager manager;
    private final AbstractTableModel model = new AbstractTableModel() {
        private final String[] cols = {"Title", "Description", "Status"};
        @Override public int getRowCount() { return manager.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }
        @Override public Object getValueAt(int r, int c) {
            InovationIdea i = manager.getIdea(r);
            return c == 0 ? i.getTitle() : c == 1 ? i.getDescreption() : i.getStatus();
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField titleField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JComboBox<String> statusBox = new JComboBox<>(STATUSES);
    private final JLabel countLabel = Theme.hint(" ");
    private final CardLayout tableCards = new CardLayout();
    private final JPanel tableHolder = new JPanel(tableCards);

    public IdeaDialog(Frame owner, IdeaManager manager) {
        super(owner, "Innovation ideas", true);
        this.manager = manager;

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(16, 24, 16, 24));
        main.add(buildFormCard(), BorderLayout.WEST);
        main.add(buildTableCard(), BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);

        refresh();
        setSize(960, 560);
        setMinimumSize(new Dimension(820, 480));
        setLocationRelativeTo(owner);
    }

    /** Dark bar across the top, like the main window: title and subtitle on the left, Close on the right. */
    private JPanel buildHeader() {
        JLabel title = new JLabel("Innovation ideas");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Collect ideas and follow them from submitted to under review");
        subtitle.setFont(Theme.font(Font.PLAIN, 13));
        subtitle.setForeground(Theme.HEADER_MUTED);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(title);
        titles.add(subtitle);

        Theme.StyledButton close = new Theme.StyledButton("Close", Theme.StyledButton.Kind.GHOST);
        close.addActionListener(e -> dispose());
        Box actions = Box.createHorizontalBox();
        actions.add(close);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER);
        header.setBorder(new EmptyBorder(10, 24, 10, 24));
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    /** Card on the left with the input fields and action buttons. */
    private JPanel buildFormCard() {
        Theme.RoundedPanel card = new Theme.RoundedPanel(new GridBagLayout());
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setPreferredSize(new Dimension(320, 300));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        card.add(Theme.heading("Idea details"), c);
        c.gridwidth = 1;

        addField(card, c, 1, Theme.fieldLabel("Title"), Theme.styleInput(titleField));
        addField(card, c, 2, Theme.fieldLabel("Description"), Theme.styleInput(descField));
        Theme.styleInput(statusBox);
        addField(card, c, 3, Theme.fieldLabel("Status"), statusBox);

        Theme.StyledButton add = new Theme.StyledButton("Add idea", Theme.StyledButton.Kind.PRIMARY);
        Theme.StyledButton setStatus = new Theme.StyledButton("Set status of selected", Theme.StyledButton.Kind.SECONDARY);
        Theme.StyledButton remove = new Theme.StyledButton("Remove selected", Theme.StyledButton.Kind.DANGER);
        add.addActionListener(e -> addIdea());
        setStatus.addActionListener(e -> changeStatus());
        remove.addActionListener(e -> removeIdea());

        c.gridx = 0;
        c.gridwidth = 2;
        c.gridy = 4;
        c.insets = new Insets(4, 0, 8, 0);
        card.add(add, c);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 8, 0);
        card.add(setStatus, c);
        c.gridy = 6;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(remove, c);

        c.gridy = 7;
        c.weighty = 1;
        card.add(Box.createVerticalGlue(), c);
        return card;
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, JComponent label, JComponent input) {
        c.gridy = row;
        c.insets = new Insets(0, 0, 8, 12);
        c.gridx = 0;
        c.weightx = 0;
        label.setPreferredSize(new Dimension(80, label.getPreferredSize().height));
        panel.add(label, c);
        c.insets = new Insets(0, 0, 8, 0);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(input, c);
    }

    /** Card on the right: heading with the idea count, then the table (or an empty message). */
    private JPanel buildTableCard() {
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        titleBox.add(Theme.heading("Ideas"));
        titleBox.add(countLabel);

        configureTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new LineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Theme.SURFACE);

        JLabel empty = new JLabel("<html><div style='text-align:center'>"
                + "<span style='font-size:14px'><b>No ideas yet</b></span><br><br>"
                + "Fill in the form on the left and click <b>Add idea</b>."
                + "</div></html>", SwingConstants.CENTER);
        empty.setFont(Theme.font(Font.PLAIN, 13));
        empty.setForeground(Theme.MUTED);

        tableHolder.setOpaque(false);
        tableHolder.add(scroll, "table");
        tableHolder.add(empty, "empty");

        Theme.RoundedPanel card = new Theme.RoundedPanel(new BorderLayout(0, 14));
        card.add(titleBox, BorderLayout.NORTH);
        card.add(tableHolder, BorderLayout.CENTER);
        return card;
    }

    private void configureTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowHeight(48);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Theme.SURFACE);
        table.setFont(Theme.font(Font.PLAIN, 14));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setReorderingAllowed(false);

        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setCellRenderer(new TextRenderer(true, Theme.TEXT));
        columns.getColumn(1).setCellRenderer(new TextRenderer(false, Theme.MUTED));
        columns.getColumn(2).setCellRenderer(new StatusRenderer());
        columns.getColumn(0).setPreferredWidth(160);
        columns.getColumn(1).setPreferredWidth(260);
        columns.getColumn(2).setPreferredWidth(120);
    }

    private void refresh() {
        model.fireTableDataChanged();
        int n = manager.size();
        countLabel.setText(n + (n == 1 ? " idea" : " ideas"));
        tableCards.show(tableHolder, n == 0 ? "empty" : "table");
    }

    private void addIdea() {
        try {
            manager.addIdea(titleField.getText(), descField.getText(), (String) statusBox.getSelectedItem());
            titleField.setText("");
            descField.setText("");
            refresh();
        } catch (InvalidInputException e) {
            error(e.getMessage());
        }
    }

    private void changeStatus() {
        int row = table.getSelectedRow();
        if (row < 0) {
            error("Select an idea first.");
            return;
        }
        try {
            manager.getIdea(row).setStatus((String) statusBox.getSelectedItem());
            model.fireTableRowsUpdated(row, row);
        } catch (InvalidInputException e) {
            error(e.getMessage());
        }
    }

    private void removeIdea() {
        int row = table.getSelectedRow();
        if (row < 0) {
            error("Select an idea to remove.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Remove \"" + manager.getIdea(row).getTitle() + "\"?",
                "Confirm remove", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            manager.removeIdea(row);
            refresh();
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static Color rowBackground(boolean selected, int row) {
        if (selected) {
            return Theme.SELECTION;
        }
        return row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT;
    }

    private static Color statusColor(String status) {
        return "Under review".equals(status) ? Theme.WARNING : Theme.PRIMARY;
    }

    /** Column titles in small grey capitals, like the main table. */
    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value == null ? "" : value.toString().toUpperCase(),
                    false, false, row, column);
            setFont(Theme.font(Font.BOLD, 11));
            setForeground(Theme.MUTED);
            setBackground(Theme.SURFACE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new CompoundBorder(new javax.swing.border.MatteBorder(0, 0, 1, 0, Theme.BORDER),
                    new EmptyBorder(12, 12, 12, 12)));
            return this;
        }
    }

    /** Padded text cells with zebra rows. */
    private static class TextRenderer extends DefaultTableCellRenderer {
        private final boolean bold;
        private final Color color;

        TextRenderer(boolean bold, Color color) {
            this.bold = bold;
            this.color = color;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, 14));
            setForeground(color);
            setBackground(rowBackground(isSelected, row));
            setBorder(new EmptyBorder(0, 12, 0, 12));
            return this;
        }
    }

    /** Draws the status as a small coloured pill. */
    private static class StatusRenderer extends DefaultTableCellRenderer {
        private Color pillColor = Theme.MUTED;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            pillColor = statusColor(String.valueOf(value));
            setFont(Theme.font(Font.BOLD, 12));
            setBackground(rowBackground(isSelected, row));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int width = fm.stringWidth(getText()) + 20;
            int height = fm.getHeight() + 6;
            int y = (getHeight() - height) / 2;
            g2.setColor(Theme.tint(pillColor, 0.15));
            g2.fillRoundRect(12, y, width, height, height, height);
            g2.setColor(pillColor.darker());
            g2.drawString(getText(), 22, y + 3 + fm.getAscent());
            g2.dispose();
        }
    }
}
