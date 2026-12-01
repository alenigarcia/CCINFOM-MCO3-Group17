
package member2.database.facility;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class FacilityRegister extends JFrame {

    private JTable facilityTable;
    private DefaultTableModel tableModel;
    private FacilityDAO facilityDAO;

    public FacilityRegister() {

        facilityDAO = new FacilityDAO();

        setTitle("Facility Register");
        setSize(1100, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        //main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        //heading
        JLabel heading = new JLabel("FACILITY REGISTER");
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        //search bar
        JTextField searchField = new JTextField(20);
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        searchPanel.add(new JLabel("Search member2.database.facility:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

        //heading and search bar
        JPanel topPanel = new JPanel(new BorderLayout(5, 10));
        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(searchPanel, BorderLayout.SOUTH);

        mainPanel.add(topPanel, BorderLayout.NORTH);

        //table columns
        String[] columns = {
                "Reference",
                "Facility Name",
                "Type",
                "Address",
                "City",
                "Contact",
                "Phone",
                "State"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        facilityTable = new JTable(tableModel);
        facilityTable.setRowHeight(25);

        JScrollPane scrollPane = new JScrollPane(facilityTable);

        mainPanel.add(scrollPane, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh");
        JButton addButton = new JButton("Add Facility");
        JButton editButton = new JButton("Edit Facility");
        JButton deleteButton = new JButton("Delete Facility");
        JButton viewButton = new JButton("View Details");

        // search facilities
        searchButton.addActionListener(e -> {
            String keyword = searchField.getText().trim();
            tableModel.setRowCount(0);
            List<Object[]> results = facilityDAO.searchFacilities(keyword);

            for (Object[] facility : results) {
                tableModel.addRow(facility);
            }

            if (results.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this, "No facilities found matching your search."
                );
            }
        });

        // clear search
        clearButton.addActionListener(e -> {
            searchField.setText("");
            loadFacilities();
        });

        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(viewButton);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // refresh table
        refreshButton.addActionListener(e -> loadFacilities());
        // add member2.database.facility
        addButton.addActionListener(e -> showAddFacilityForm());
        //edit
        editButton.addActionListener(e -> showEditFacilityForm());
        //delete
        deleteButton.addActionListener(e -> showDeleteFacility());
        //view
        viewButton.addActionListener(e -> showFacilityDetails());
        // load records when window opens
        loadFacilities();
    }

    private void loadFacilities() {
        tableModel.setRowCount(0);
        List<Object[]> facilities = facilityDAO.getAllFacilities();
        for (Object[] facility : facilities) {
            tableModel.addRow(facility);
        }
    }

    private void showAddFacilityForm() {
        JTextField refField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField addressField = new JTextField();
        JTextField contactField = new JTextField();
        JTextField phoneField = new JTextField();

        JComboBox<LookupItem> typeCombo = new JComboBox<>();
        JComboBox<LookupItem> cityCombo = new JComboBox<>();
        JComboBox<String> stateCombo = new JComboBox<>(new String[]{"Active", "Inactive"});

        //load member2.database.facility types from member2.database
        for (LookupItem type : facilityDAO.getFacilityTypes()) {
            typeCombo.addItem(type);
        }

        //load cities from member2.database
        for (LookupItem city : facilityDAO.getCities()) {
            cityCombo.addItem(city);
        }

        //form layout
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));

        form.add(new JLabel("Facility Reference:"));
        form.add(refField);

        form.add(new JLabel("Facility Name:"));
        form.add(nameField);

        form.add(new JLabel("Facility Type:"));
        form.add(typeCombo);

        form.add(new JLabel("Address:"));
        form.add(addressField);

        form.add(new JLabel("City:"));
        form.add(cityCombo);

        form.add(new JLabel("Contact Person:"));
        form.add(contactField);

        form.add(new JLabel("Phone (Optional):"));
        form.add(phoneField);

        form.add(new JLabel("State:"));
        form.add(stateCombo);

        //check if dropdowns have available options
        if (typeCombo.getItemCount() == 0 || cityCombo.getItemCount() == 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to load member2.database.facility types or cities.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add New Facility",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {return;}

        //validate required field
        if (refField.getText().trim().isEmpty()
                || nameField.getText().trim().isEmpty()
                || addressField.getText().trim().isEmpty()
                || contactField.getText().trim().isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please fill in all required fields."
            );
            return;
        }

        //get selected dropdown values
        LookupItem selectedType = (LookupItem) typeCombo.getSelectedItem();

        LookupItem selectedCity = (LookupItem) cityCombo.getSelectedItem();

        //create member2.database.facility object
        Facility facility = new Facility(
                refField.getText().trim(),
                nameField.getText().trim(),
                selectedType.getCode(),
                addressField.getText().trim(),
                selectedCity.getCode(),
                contactField.getText().trim(),
                phoneField.getText().trim(),
                (String) stateCombo.getSelectedItem()
        );

        //save to member2.database
        if (facilityDAO.addFacility(facility)) {

            JOptionPane.showMessageDialog(
                    this,
                    "Facility successfully added!");

            loadFacilities();

        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to add member2.database.facility. Check the reference number and member2.database details.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
    private void showEditFacilityForm() {

        //check if a member2.database.facility is selected
        int selectedRow = facilityTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a member2.database.facility to edit.");
            return;
        }

        //get selected member2.database.facility reference
        String facNo = tableModel.getValueAt(selectedRow, 0).toString();

        //retrieve saved member2.database.facility details
        Facility facility = facilityDAO.getFacilityById(facNo);

        if (facility == null) {
            JOptionPane.showMessageDialog(this, "Unable to retrieve member2.database.facility details.");
            return;
        }

        //create form fields with existing values
        JTextField nameField = new JTextField(facility.getFacName());
        JTextField addressField = new JTextField(facility.getAddress());
        JTextField contactField = new JTextField(facility.getContact());
        JTextField phoneField = new JTextField(
                facility.getPhone() == null ? "" : facility.getPhone()
        );

        JComboBox<LookupItem> typeCombo = new JComboBox<>();
        JComboBox<LookupItem> cityCombo = new JComboBox<>();

        JComboBox<String> stateCombo =
                new JComboBox<>(new String[]{"Active", "Inactive"});

        //load member2.database.facility types
        for (LookupItem type : facilityDAO.getFacilityTypesForEdit()) {
            typeCombo.addItem(type);

            if (type.getCode().equals(facility.getFtCode())) {
                typeCombo.setSelectedItem(type);
            }
        }

        //load cities
        for (LookupItem city : facilityDAO.getCities()) {
            cityCombo.addItem(city);

            if (city.getCode().equals(facility.getCityCode())) {
                cityCombo.setSelectedItem(city);
            }
        }

        stateCombo.setSelectedItem(facility.getFacStat());

        //form layout
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));

        form.add(new JLabel("Facility Reference:"));
        form.add(new JLabel(facNo));

        form.add(new JLabel("Facility Name:"));
        form.add(nameField);

        form.add(new JLabel("Facility Type:"));
        form.add(typeCombo);

        form.add(new JLabel("Address:"));
        form.add(addressField);

        form.add(new JLabel("City:"));
        form.add(cityCombo);

        form.add(new JLabel("Contact Person:"));
        form.add(contactField);

        form.add(new JLabel("Phone (Optional):"));
        form.add(phoneField);

        form.add(new JLabel("State:"));
        form.add(stateCombo);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Edit Facility - " + facNo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {return;}

        //validate required fields
        if (nameField.getText().trim().isEmpty()
                || addressField.getText().trim().isEmpty()
                || contactField.getText().trim().isEmpty()) {

            JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
            return;
        }

        LookupItem selectedType = (LookupItem) typeCombo.getSelectedItem();
        LookupItem selectedCity = (LookupItem) cityCombo.getSelectedItem();

        //create updated member2.database.facility object
        Facility updatedFacility = new Facility(
                facNo,
                nameField.getText().trim(),
                selectedType.getCode(),
                addressField.getText().trim(),
                selectedCity.getCode(),
                contactField.getText().trim(),
                phoneField.getText().trim(),
                (String) stateCombo.getSelectedItem()
        );

        // ud member2.database
        if (facilityDAO.updateFacility(updatedFacility, facility)) {

            JOptionPane.showMessageDialog(this, "Facility successfully updated!");
            loadFacilities();
         } else {
        JOptionPane.showMessageDialog(
                this,
                "Unable to update facility. It may have been modified by another user. Please refresh and try again.",
                "Update Failed",
                JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showDeleteFacility(){
        //check if selected
        int selectedRow = facilityTable.getSelectedRow();

        if(selectedRow == -1){
            JOptionPane.showMessageDialog(this, "Please select a member2.database.facility to delete.");
            return;
        }

        //get member2.database.facility ref and name
        String facNo = tableModel.getValueAt(selectedRow, 0).toString();
        String facName = tableModel.getValueAt(selectedRow, 1).toString();

        //check for linked appts and referrals
        if(facilityDAO.hasLinkedRecords(facNo)){
            JOptionPane.showMessageDialog(
                    this,
                    "This member2.database.facility cannot be deleted because it has linked appointments or referrals.\n\n"
                            + "You may mark it as Inactive instead.",
                    "Deletion Not Allowed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        //confirm erroneous
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure this is an erroneous member2.database.facility record?\n\n"
                        + "Reference: " + facNo + "\n"
                        + "Facility: " + facName
                        + "\n\nThis action cannot be undone.",
                "Confirm Facility Deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) {return;}

        //delete
        if (facilityDAO.deleteFacility(facNo)) {

            JOptionPane.showMessageDialog(this, "Facility successfully deleted!");
            loadFacilities();
        } else{
            JOptionPane.showMessageDialog(
                    this, "Unable to delete member2.database.facility.",
                    "Error", JOptionPane.ERROR_MESSAGE
            );
        }

    }

    //view member2.database.facility
    private void showFacilityDetails() {
        int selectedRow = facilityTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a member2.database.facility first.");
            return;
        }

        StringBuilder details = new StringBuilder();

        details.append("FACILITY DETAILS\n\n");
        details.append("Reference: ")
                .append(tableModel.getValueAt(selectedRow, 0)).append("\n");
        details.append("Facility Name: ")
                .append(tableModel.getValueAt(selectedRow, 1)).append("\n");
        details.append("Type: ")
                .append(tableModel.getValueAt(selectedRow, 2)).append("\n");
        details.append("Address: ")
                .append(tableModel.getValueAt(selectedRow, 3)).append("\n");
        details.append("City: ")
                .append(tableModel.getValueAt(selectedRow, 4)).append("\n");
        details.append("Contact: ")
                .append(tableModel.getValueAt(selectedRow, 5)).append("\n");
        details.append("Phone: ")
                .append(tableModel.getValueAt(selectedRow, 6)).append("\n");
        details.append("State: ")
                .append(tableModel.getValueAt(selectedRow, 7));

        //get the selected member2.database.facility reference
        String facNo = tableModel.getValueAt(selectedRow, 0).toString();

        //retrieve linked referrals and appointments
        List<String> references =
                facilityDAO.getLinkedCoordinationReferences(facNo);

        details.append("\n\nLINKED COORDINATION REFERENCES\n");

        if (references.isEmpty()) {
            details.append("No linked referrals or appointments.");
        } else {
            for (String reference : references) {
                details.append("\n").append(reference);
            }
        }

        JOptionPane.showMessageDialog(this, details.toString(),
                "Facility Details", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FacilityRegister window = new FacilityRegister();
            window.setVisible(true);
        });
    }
}
