import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;

/** Dialog for adding, viewing, changing the status of and removing innovation ideas. */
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
    private final JTextField titleField = new JTextField(20);
    private final JTextField descField = new JTextField(20);
    private final JComboBox<String> statusBox = new JComboBox<>(STATUSES);

    public IdeaDialog(Frame owner, IdeaManager manager) {
        super(owner, "Innovation ideas", true);
        this.manager = manager;
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Title:"));
        form.add(titleField);
        form.add(new JLabel("Description:"));
        form.add(descField);
        form.add(new JLabel("Status:"));
        form.add(statusBox);

        JButton add = new JButton("Add idea");
        JButton setStatus = new JButton("Set status of selected");
        JButton remove = new JButton("Remove selected");
        JButton close = new JButton("Close");
        add.addActionListener(e -> addIdea());
        setStatus.addActionListener(e -> changeStatus());
        remove.addActionListener(e -> removeIdea());
        close.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(add);
        buttons.add(setStatus);
        buttons.add(remove);
        buttons.add(close);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(form, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);
        setContentPane(content);

        setSize(720, 450);
        setLocationRelativeTo(owner);
    }

    private void addIdea() {
        try {
            manager.addIdea(titleField.getText(), descField.getText(), (String) statusBox.getSelectedItem());
            titleField.setText("");
            descField.setText("");
            model.fireTableDataChanged();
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
        manager.getIdea(row).setStatus((String) statusBox.getSelectedItem());
        model.fireTableRowsUpdated(row, row);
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
            model.fireTableDataChanged();
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
