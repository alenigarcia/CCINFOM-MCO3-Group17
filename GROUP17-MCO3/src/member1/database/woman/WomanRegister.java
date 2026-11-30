package member1.database.woman;

import member2.database.DBconnection;
import static member1.database.woman.WomanDAO.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class WomanRegister extends JFrame {
    private JTable womanTable;
    private DefaultTableModel tableModel;

    private JTextField refField;
    private JTextField nameField;
    private JTextField birthField;
    private JTextField addressField;
    private JTextField phoneField;
    private JComboBox<BrgyItem> brgyCombo;

    public WomanRegister() {
        setTitle("Woman Registration");
        setSize(1200, 650);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // heading
        JLabel heading = new JLabel("WOMAN REGISTER");
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        // filters
        refField = new JTextField();
        nameField = new JTextField();
        birthField = new JTextField();
        addressField = new JTextField();
        phoneField = new JTextField();
        brgyCombo = new JComboBox<>();
        fillBarangays(brgyCombo, true);

        // filter panels
        JPanel filterPanel = new JPanel(new GridLayout(0, 4, 10, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Search Filters (leave blank to skip)"));

        filterPanel.add(new JLabel("Reference:"));
        filterPanel.add(refField);
        filterPanel.add(new JLabel("Family or Given Name:"));
        filterPanel.add(nameField);
        filterPanel.add(new JLabel("Birth Date (YYYY-MM-DD):"));
        filterPanel.add(birthField);
        filterPanel.add(new JLabel("Barangay:"));
        filterPanel.add(brgyCombo);
        filterPanel.add(new JLabel("Address:"));
        filterPanel.add(addressField);
        filterPanel.add(new JLabel("Phone:"));
        filterPanel.add(phoneField);

        // search and clear buttons
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

        // top panel
        JPanel topPanel = new JPanel(new BorderLayout(5, 10));
        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(filterPanel, BorderLayout.CENTER);
        topPanel.add(searchPanel, BorderLayout.SOUTH);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        String[] columns = {
                "Reference",
                "Family Name",
                "Given Name",
                "Middle Name",
                "Birth Date",
                "Barangay",
                "Registered",
                "State"
        };

        // make the table read-only
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false;}
        };

        womanTable = new JTable(tableModel);
        womanTable.setRowHeight(25);
        mainPanel.add(new JScrollPane(womanTable), BorderLayout.CENTER);

        // action buttons at the bottom
        JButton refreshButton = new JButton("Refresh");
        JButton addButton = new JButton("Add Woman");
        JButton editButton = new JButton("Edit Woman");
        JButton deleteButton = new JButton("Delete Woman");
        JButton viewButton = new JButton("View Details");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(viewButton);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // connect each button to its method
        searchButton.addActionListener(e -> runSearch(true));
        clearButton.addActionListener(e -> clearFilters());
        refreshButton.addActionListener(e -> loadWomen());
        addButton.addActionListener(e -> showAddWomanForm());
        editButton.addActionListener(e -> showEditWomanForm());
        deleteButton.addActionListener(e -> showDeleteWoman());
        viewButton.addActionListener(e -> showWomanDetails());

        // fill the table when the window opens
        loadWomen();
    }

    // show every registered woman in the table
    private void loadWomen() {
        try (Connection con = DBconnection.getConnection()){
            List<String[]> rows = searchWomen(con, "","", null, null, "", "");
            tableModel.setRowCount(0);

            for(String[] r: rows){
                tableModel.addRow(r);
            }
        } catch (SQLException e){
            showDatabaseError(e);
        }
    }

    // show only the woman that matches the filters
    private void runSearch(boolean showNote) {
        // validate birth date format first
        LocalDate birthdt;

        try {
            birthdt = parseDate(birthField.getText());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Birth Date must be in the format YYYY-MM-DD.");
            return;
        }

        // get chose brgy code
        BrgyItem brgy = (BrgyItem) brgyCombo.getSelectedItem();
        String brgyCode = (brgy == null) ? null : brgy.code;

        try (Connection con = DBconnection.getConnection()) {
            List<String[]> rows = searchWomen(con, refField.getText(), nameField.getText(),
                    birthdt, brgyCode, addressField.getText(), phoneField.getText());
            tableModel.setRowCount(0);
            for (String[] r : rows) {
                tableModel.addRow(r);
            }

            if (rows.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No data found matching your search.");
                return;
            }

            // same names
            if (showNote && hasSameNames(rows)) {
                JOptionPane.showMessageDialog(this, "Some women share the same name.\nCheck the reference or birth date before choosing.");
            }
        } catch(SQLException e){
            showDatabaseError(e);
        }
    }

    // empty search boxes and show everyone again
    private void clearFilters(){
        refField.setText("");
        nameField.setText("");
        birthField.setText("");
        addressField.setText("");
        phoneField.setText("");
        brgyCombo.setSelectedIndex(0);
        loadWomen();
    }

    // pop up form to register a new woman
    private void showAddWomanForm(){
        JTextField noInput = new JTextField();
        JTextField lastInput = new JTextField();
        JTextField firstInput = new JTextField();
        JTextField midInput = new JTextField();
        JTextField birthInput = new JTextField();
        JTextField addressInput = new JTextField();
        JTextField phoneInput = new JTextField();
        JTextField regInput = new JTextField(LocalDate.now().toString());

        // barangay dropdowns
        JComboBox<BrgyItem> brgyInput = new JComboBox<>();
        fillBarangays(brgyInput, false);
        JComboBox<String> stateInput = new JComboBox<>(REGSTAT.toArray(new String[0]));

        if(brgyInput.getItemCount() == 0){
            JOptionPane.showMessageDialog(this, "Unable to load barangays.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // form layout, label on the left input on the right
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Woman Reference:"));
        form.add(noInput);
        form.add(new JLabel("Family Name:"));
        form.add(lastInput);
        form.add(new JLabel("Given Name:"));
        form.add(firstInput);
        form.add(new JLabel("Middle Name (Optional):"));
        form.add(midInput);
        form.add(new JLabel("Birth Date:"));
        form.add(birthInput);
        form.add(new JLabel("Current Address:"));
        form.add(addressInput);
        form.add(new JLabel("Current Barangay:"));
        form.add(brgyInput);
        form.add(new JLabel("Phone (Optional):"));
        form.add(phoneInput);
        form.add(new JLabel("Registration Date(YYYY-MM-DD):"));
        form.add(regInput);
        form.add(new JLabel("Registration State:"));
        form.add(stateInput);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Register New Woman",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if(result != JOptionPane.OK_OPTION){return;}

        // read typed values
        String womanNo = noInput.getText().trim();
        String lastname = lastInput.getText().trim();
        String firstname = firstInput.getText().trim();
        String midname = midInput.getText().trim();
        String address = addressInput.getText().trim();
        String phone = phoneInput.getText().trim();

        // check required fields are filled
        if (womanNo.isEmpty() || lastname.isEmpty() || firstname.isEmpty()
                || address.isEmpty() || regInput.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
            return;
        }

        // check date formats
        LocalDate birthdt;
        LocalDate regdate;
        try {
            birthdt = parseDate(birthInput.getText());
            regdate = parseDate(regInput.getText());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Please enter dates in YYYY-MM-DD format.");
            return;
        }

        BrgyItem brgy = (BrgyItem) brgyInput.getSelectedItem();
        String regstat = (String) stateInput.getSelectedItem();

        try (Connection con = DBconnection.getConnection()) {
            // reject a reference that already exists
            if(referenceExists(con, womanNo)){
                JOptionPane.showMessageDialog(this, "A woman with this reference already exists.");
                return;
            }

            List<String[]> matches = findPossibleMatches(con, lastname, firstname);
            if(!matches.isEmpty()){
                StringBuilder sb = new StringBuilder("Possible matches already registered:\n\n");

                for(String[] m : matches){
                    sb.append(m[0]).append(" | ").append(m[1]).append(", ").append(m[2])
                            .append(" ").append(m[3]).append(" | born ").append(m[4])
                            .append(" | ").append(m[5]).append("\n");
                }
                sb.append("\nIs the new woman a different person from the above?");

                int confirm = JOptionPane.showConfirmDialog(
                        this, sb.toString(), "Possible Matches",
                        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

                if (confirm != JOptionPane.YES_OPTION){
                    JOptionPane.showMessageDialog(this, "Cancelled. Please use the existing record instead.");
                    return;
                }
            }

            // save to the database
            String error = register(con, womanNo, lastname, firstname, midname, birthdt, address, brgy.code, phone, regdate, regstat);

            if(error != null){
                JOptionPane.showMessageDialog(this, error + " Nothing was saved.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            JOptionPane.showMessageDialog(this, "Woman successfully registered.");
            loadWomen();
        } catch (SQLException e){
            showDatabaseError(e);
        }
    }

    // pop-up form to edit the selected woman
    private void showEditWomanForm() {
        // make sure a row is selected
        int selectedRow = womanTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a woman to edit.");
            return;
        }

        String womanNo = tableModel.getValueAt(selectedRow, 0).toString();

        // read a woman's saved details from the database
        Woman w;
        try (Connection con = DBconnection.getConnection()) {
            w = getWoman(con, womanNo);
        } catch (SQLException e) {
            showDatabaseError(e);
            return;
        }

        if (w == null) {
            JOptionPane.showMessageDialog(this, "Unable to retrieve details.");
            return;
        }

        JTextField lastInput = new JTextField(w.getLastname());
        JTextField firstInput = new JTextField(w.getFirstname());
        JTextField midInput = new JTextField(w.getMidname());
        JTextField birthInput = new JTextField(w.getBirthdt() == null ? "" : w.getBirthdt().toString());
        JTextField addressInput = new JTextField(w.getAddress());
        JTextField phoneInput = new JTextField(w.getPhone());
        JTextField regInput = new JTextField(w.getRegdate().toString());

        JComboBox<BrgyItem> brgyInput = new JComboBox<>();
        fillBarangays(brgyInput, false);
        for(int i=0; i<brgyInput.getItemCount(); i++){
            if (brgyInput.getItemAt(i).code.equals(w.getBrgyCode())){
                brgyInput.setSelectedIndex(i);
            }
        }

        JComboBox<String> stateInput = new JComboBox<>(REGSTAT.toArray(new String[0]));
        stateInput.setSelectedItem(w.getRegstat());

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Reference:"));
        form.add(new JLabel(womanNo));
        form.add(new JLabel("Family Name:"));
        form.add(lastInput);
        form.add(new JLabel("Given Name:"));
        form.add(firstInput);
        form.add(new JLabel("Middle Name (Optional):"));
        form.add(midInput);
        form.add(new JLabel("Birth Date (YYYY-MM-DD, blank if unknown):"));
        form.add(birthInput);
        form.add(new JLabel("Current Address:"));
        form.add(addressInput);
        form.add(new JLabel("Current Barangay:"));
        form.add(brgyInput);
        form.add(new JLabel("Phone (Optional):"));
        form.add(phoneInput);
        form.add(new JLabel("Registration Date (YYYY-MM-DD):"));
        form.add(regInput);
        form.add(new JLabel("Registration State:"));
        form.add(stateInput);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Edit Woman - " + womanNo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) {return;}

        String lastname = lastInput.getText().trim();
        String firstname = firstInput.getText().trim();
        String midname = midInput.getText().trim();
        String address = addressInput.getText().trim();
        String phone = phoneInput.getText().trim();

        // validate required fields
        if (lastname.isEmpty() || firstname.isEmpty() || address.isEmpty()
                || regInput.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
            return;
        }

        // validate dates
        LocalDate birthdt;
        LocalDate regdate;
        try {
            birthdt = parseDate(birthInput.getText());
            regdate = parseDate(regInput.getText());
        } catch (DateTimeParseException e){
            JOptionPane.showMessageDialog(this, "Please enter dates in YYYY-MM-DD format.");
            return;
        }

        BrgyItem brgy = (BrgyItem) brgyInput.getSelectedItem();
        String regstat = (String) stateInput.getSelectedItem();

        try (Connection con = DBconnection.getConnection()){
            String error = updateWoman(con, womanNo, lastname, firstname, midname, birthdt,
                    address, brgy.code, phone, regdate, regstat,
                    w);

            if (error != null){
                JOptionPane.showMessageDialog(this, error + " Nothing was saved.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            JOptionPane.showMessageDialog(this, "Woman successfully updated!");
            loadWomen();
        } catch (SQLException e){
            showDatabaseError(e);
        }
    }

    private void showDeleteWoman() {
        int selectedRow = womanTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a woman to delete.");
            return;
        }

        String womanNo = tableModel.getValueAt(selectedRow, 0).toString();
        String name = tableModel.getValueAt(selectedRow, 1) + ", " + tableModel.getValueAt(selectedRow, 2);

        try (Connection con = DBconnection.getConnection()){

            // a woman with episodes cannot be deleted
            List<String[]> episodes = listEpisodesRefs(con, womanNo);
            if (!episodes.isEmpty()){
                JOptionPane.showMessageDialog(
                        this, "This registration cannot be deleted because she has " + episodes.size()
                                + " pregnancy episode(s).\n\n" + "You may change her registration state to Inactive or MovedOut instead.", "Deletion Not Allowed", JOptionPane.WARNING_MESSAGE);
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(
                    this, "Are you sure this is an erroneous registration?\n\n"
                            + "Reference: " + womanNo + "\n"
                            + "Name: " + name
                            + "\n\nThis action cannot be undone.",
                    "Confirm Deletion",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

            if (confirm != JOptionPane.YES_OPTION) {return;}

            String error = deleteWoman(con, womanNo);

            if (error != null){
                JOptionPane.showMessageDialog(this, error, "Deletion Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            JOptionPane.showMessageDialog(this, "Registration successfully deleted!");
            loadWomen();
        } catch (SQLException e){
            showDatabaseError(e);
        }
    }

    private void showWomanDetails() {
        int  selectedRow = womanTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a woman first.");
            return;
        }

        String womanNo = tableModel.getValueAt(selectedRow, 0).toString();

        try (Connection con = DBconnection.getConnection()){
            Woman w = getWoman(con, womanNo);

            if (w == null) {
                JOptionPane.showMessageDialog(this, "No woman has that reference.");
                return;
            }

            String born = (w.getBirthdt() == null) ? "unknown" : w.getBirthdt().toString();
            String phone = w.getPhone().isEmpty() ? "none" : w.getPhone();

            StringBuilder details = new StringBuilder();
            details.append("WOMAN DETAILS\n\n");
            details.append("Reference: ").append(w.getWomanNo()).append("\n");
            details.append("Name: ").append(w.getLastname()).append(", ")
                    .append(w.getFirstname()).append(" ").append(w.getMidname()).append("\n");
            details.append("Birth Date: ").append(born).append("\n");
            details.append("Address: ").append(w.getAddress()).append("\n");
            details.append("Barangay: ").append(getBrgyName(con, w.getBrgyCode())).append("\n");
            details.append("Phone: ").append(phone).append("\n");
            details.append("Registered: ").append(w.getRegdate()).append("\n");
            details.append("State: ").append(w.getRegstat()).append("\n");

            details.append("\nPREGNANCY EPISODES\n");
            List<String[]> episodes = listEpisodesRefs(con, womanNo);

            if(episodes.isEmpty()){
                details.append("None");
            } else {
                for (String[] episode : episodes) {
                    details.append("\n").append(episode[0]).append(" | enrolled ").append(episode[1]).append(" | ").append(episode[2]);
                }
            }

            JOptionPane.showMessageDialog(this, details.toString(), "WOMAN DETAILS", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException e){
            showDatabaseError (e);
        }
    }

    // helper function: blank text means "no date"; wrong format throws DateTimeParseException
    private LocalDate parseDate(String text) {
        String t = text.trim();
        return t.isEmpty() ? null : LocalDate.parse(t);
    }

    // helper function: fill a dropdown with the barangays from the database
    private void fillBarangays(JComboBox<BrgyItem> combo, boolean includeAll) {
        combo.removeAllItems();
        if (includeAll) {
            combo.addItem(new BrgyItem(null, "All Barangays"));
        }

        try (Connection con = DBconnection.getConnection()) {
            for (String[] b : listBarangays(con)) {
                combo.addItem(new BrgyItem(b[0], b[0] + " - " + b[1]));
            }
        } catch (SQLException e) {
            showDatabaseError(e);
        }
    }

    // helper function: true when two rows have the same family and given name
    private boolean hasSameNames(List<String[]> rows) {
        for (int i = 0; i < rows.size(); i++) {
            for (int j = i + 1; j < rows.size(); j++) {
                if (rows.get(i)[1].equalsIgnoreCase(rows.get(j)[1])
                        && rows.get(i)[2].equalsIgnoreCase(rows.get(j)[2])) {
                    return true;
                }
            }
        }
        return false;
    }

    // helper function: show a database error
    private void showDatabaseError(SQLException e) {
        JOptionPane.showMessageDialog(this, "Database error:\n" + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }

    // helper function: keeps the barangay code separate from the text shown in the dropdown
    private static class BrgyItem {
        final String code;
        final String label;

        BrgyItem(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}