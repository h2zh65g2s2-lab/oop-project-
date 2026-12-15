import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window: a form to add/edit infrastructure, a table listing it,
 * and a File menu to save and load the list as a CSV file.
 */
public class InfrastructureGUI extends JFrame {

    private static final String[] TYPES = {"Road", "Bridge", "Factory"};

    private final List<Infrastructure> items = new ArrayList<>();
    private final InfrastructureTableModel tableModel = new InfrastructureTableModel();
    private final JTable table = new JTable(tableModel);

    private final JComboBox<String> typeBox = new JComboBox<>(TYPES);
    private final JTextField nameField = new JTextField(15);
    private final JTextField locationField = new JTextField(15);
    private final JSpinner conditionSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 10, 1));
    private final JLabel extraLabel = new JLabel();
    private final JTextField extraField = new JTextField(15);
    private final JLabel statusLabel = new JLabel();

    private File currentFile;
    private boolean unsavedChanges;

    public InfrastructureGUI() {
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        setJMenuBar(buildMenuBar());

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(new EmptyBorder(10, 10, 10, 10));
        content.add(buildFormPanel(), BorderLayout.WEST);
        content.add(buildTablePanel(), BorderLayout.CENTER);
        content.add(statusLabel, BorderLayout.SOUTH);
        setContentPane(content);

        typeBox.addActionListener(e -> updateExtraLabel());
        updateExtraLabel();
        refresh();

        setSize(1000, 500);
        setMinimumSize(new Dimension(800, 400));
        setLocationRelativeTo(null);
    }

    // ---------- layout ----------

    private JMenuBar buildMenuBar() {
        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        fileMenu.add(menuItem("New", KeyEvent.VK_N, e -> newList()));
        fileMenu.add(menuItem("Open...", KeyEvent.VK_O, e -> openFile()));
        fileMenu.add(menuItem("Save", KeyEvent.VK_S, e -> save()));
        fileMenu.add(menuItem("Save As...", 0, e -> saveAs()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", 0, e -> exit()));

        JMenuBar bar = new JMenuBar();
        bar.add(fileMenu);
        return bar;
    }

    private JMenuItem menuItem(String text, int ctrlKey, java.awt.event.ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        if (ctrlKey != 0) {
            item.setAccelerator(KeyStroke.getKeyStroke(ctrlKey,
                    Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        }
        item.addActionListener(action);
        return item;
    }

    private JPanel buildFormPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Infrastructure details"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        addRow(form, c, 0, new JLabel("Type:"), typeBox);
        addRow(form, c, 1, new JLabel("Name:"), nameField);
        addRow(form, c, 2, new JLabel("Location:"), locationField);
        addRow(form, c, 3, new JLabel("Condition (1-10):"), conditionSpinner);
        addRow(form, c, 4, extraLabel, extraField);

        JButton addButton = new JButton("Add");
        JButton updateButton = new JButton("Update selected");
        JButton deleteButton = new JButton("Delete selected");
        JButton maintenanceButton = new JButton("Schedule maintenance");
        JButton clearButton = new JButton("Clear form");

        addButton.addActionListener(e -> addItem());
        updateButton.addActionListener(e -> updateSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        maintenanceButton.addActionListener(e -> scheduleSelected());
        clearButton.addActionListener(e -> clearForm());

        JPanel buttons = new JPanel(new GridLayout(0, 1, 4, 4));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(maintenanceButton);
        buttons.add(clearButton);

        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 2;
        c.insets = new Insets(12, 4, 4, 4);
        form.add(buttons, c);

        // Push everything to the top of the panel.
        c.gridy = 6;
        c.weighty = 1;
        form.add(Box.createVerticalGlue(), c);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
    }

    private void addRow(JPanel panel, GridBagConstraints c, int row, JComponent label, JComponent field) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        panel.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(field, c);
    }

    private JScrollPane buildTablePanel() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });
        return new JScrollPane(table);
    }

    // ---------- actions ----------

    private void addItem() {
        Infrastructure item = readForm();
        if (item == null) {
            return;
        }
        items.add(item);
        markChanged();
        clearForm();
    }

    private void updateSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to update.");
            return;
        }
        Infrastructure updated = readForm();
        if (updated == null) {
            return;
        }
        if (items.get(index).isMaintenanceScheduled()) {
            updated.scheduleMaintenance();
        }
        items.set(index, updated);
        markChanged();
    }

    private void deleteSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to delete.");
            return;
        }
        Infrastructure item = items.get(index);
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + item.getType() + " \"" + item.getname() + "\"?",
                "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            items.remove(index);
            markChanged();
            clearForm();
        }
    }

    private void scheduleSelected() {
        int index = selectedIndex();
        if (index < 0) {
            showError("Select a row in the table to schedule maintenance for.");
            return;
        }
        items.get(index).scheduleMaintenance();
        markChanged();
    }

    /** Builds an object from the form, or shows an error and returns null if the input is invalid. */
    private Infrastructure readForm() {
        try {
            String type = (String) typeBox.getSelectedItem();
            return FileHandler.createInfrastructure(type,
                    nameField.getText(),
                    locationField.getText(),
                    (Integer) conditionSpinner.getValue(),
                    extraField.getText().trim());
        } catch (NumberFormatException e) {
            String field = extraLabel.getText().replace(":", "");
            showError(extraField.getText().isBlank() ? field + " is required." : field + " must be a number.");
        } catch (InvalidInputException e) {
            showError(e.getMessage());
        }
        return null;
    }

    private void fillFormFromSelection() {
        int index = selectedIndex();
        if (index < 0) {
            return;
        }
        Infrastructure item = items.get(index);
        typeBox.setSelectedItem(item.getType());
        nameField.setText(item.getname());
        locationField.setText(item.getlocation());
        conditionSpinner.setValue(item.getCondition());
        extraField.setText(item.getExtraData());
    }

    private void clearForm() {
        table.clearSelection();
        nameField.setText("");
        locationField.setText("");
        conditionSpinner.setValue(5);
        extraField.setText("");
        nameField.requestFocusInWindow();
    }

    private void updateExtraLabel() {
        switch ((String) typeBox.getSelectedItem()) {
            case "Road":
                extraLabel.setText("Length (km):");
                break;
            case "Bridge":
                extraLabel.setText("Span (m):");
                break;
            default:
                extraLabel.setText("Machine count:");
        }
    }

    // ---------- file handling ----------

    private void newList() {
        if (!confirmDiscardChanges()) {
            return;
        }
        items.clear();
        currentFile = null;
        unsavedChanges = false;
        clearForm();
        refresh();
    }

    private void openFile() {
        if (!confirmDiscardChanges()) {
            return;
        }
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            List<Infrastructure> loaded = FileHandler.load(file);
            items.clear();
            items.addAll(loaded);
            currentFile = file;
            unsavedChanges = false;
            clearForm();
            refresh();
        } catch (IOException e) {
            showError("Could not read the file:\n" + e.getMessage());
        } catch (InvalidInputException e) {
            showError("The file has invalid data.\n" + e.getMessage());
        }
    }

    /** Returns true if the list was saved. */
    private boolean save() {
        if (currentFile == null) {
            return saveAs();
        }
        return writeTo(currentFile);
    }

    private boolean saveAs() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(this,
                    file.getName() + " already exists. Replace it?",
                    "Confirm save", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return false;
            }
        }
        return writeTo(file);
    }

    private boolean writeTo(File file) {
        try {
            FileHandler.save(items, file);
            currentFile = file;
            unsavedChanges = false;
            refresh();
            return true;
        } catch (IOException e) {
            showError("Could not save the file:\n" + e.getMessage());
            return false;
        }
    }

    private JFileChooser createFileChooser() {
        JFileChooser chooser = new JFileChooser(currentFile != null ? currentFile.getParentFile() : null);
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));
        return chooser;
    }

    /** Asks to save unsaved changes. Returns false if the user cancelled. */
    private boolean confirmDiscardChanges() {
        if (!unsavedChanges) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "You have unsaved changes. Save them first?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            return save();
        }
        return answer == JOptionPane.NO_OPTION;
    }

    private void exit() {
        if (confirmDiscardChanges()) {
            dispose();
            System.exit(0);
        }
    }

    // ---------- helpers ----------

    /** Index into {@code items} of the selected row, or -1. Accounts for table sorting. */
    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    private void markChanged() {
        unsavedChanges = true;
        int selected = selectedIndex();
        refresh();
        if (selected >= 0 && selected < items.size()) {
            int viewRow = table.convertRowIndexToView(selected);
            table.setRowSelectionInterval(viewRow, viewRow);
        }
    }

    private void refresh() {
        tableModel.fireTableDataChanged();
        double total = 0;
        for (Infrastructure item : items) {
            total += item.calculateMaintenanceCost();
        }
        statusLabel.setText(String.format("%d item(s)   |   Total maintenance cost: %,.2f", items.size(), total));
        String fileName = currentFile == null ? "Untitled" : currentFile.getName();
        setTitle((unsavedChanges ? "*" : "") + fileName + " - Infrastructure Manager");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ---------- table model ----------

    private class InfrastructureTableModel extends AbstractTableModel {
        private final String[] columns = {"Type", "Name", "Location", "Condition", "Details",
                "Maintenance cost", "Maintenance scheduled"};

        @Override
        public int getRowCount() {
            return items.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            switch (column) {
                case 3:
                    return Integer.class;
                case 5:
                    return Double.class;
                case 6:
                    return Boolean.class;
                default:
                    return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int column) {
            Infrastructure item = items.get(row);
            switch (column) {
                case 0:
                    return item.getType();
                case 1:
                    return item.getname();
                case 2:
                    return item.getlocation();
                case 3:
                    return item.getCondition();
                case 4:
                    return item.getDetails();
                case 5:
                    return item.calculateMaintenanceCost();
                default:
                    return item.isMaintenanceScheduled();
            }
        }
    }
}
