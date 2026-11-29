
package member2.database.referral;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import javax.swing.table.DefaultTableModel;

public class ReferralRegister extends JFrame {

    private final ReferralDAO referralDAO = new ReferralDAO();
    private JTable referralTable;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private JButton searchButton;
    private JButton clearButton;

    public ReferralRegister() {
        setTitle("Supporting Referrals");
        setSize(1100, 550);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        //table columns
        String[] columns = {
                "Referral Reference",
                "Pregnancy Episode",
                "Woman Reference",
                "Receiving Facility",
                "Issue Date",
                "Purpose",
                "Issued By",
                "State",
                "Remarks"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        referralTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(referralTable);

        //buttons
        JButton addButton = new JButton("Add Referral");
        JButton refreshButton = new JButton("Refresh");
        JButton viewButton = new JButton("View Details");
        JButton editButton = new JButton("Edit Referral");
        JButton deleteButton = new JButton("Delete Referral");

        addButton.addActionListener(e -> showAddReferralForm());
        editButton.addActionListener(e -> showEditReferralForm());

        refreshButton.addActionListener(e -> loadReferrals());
        searchField = new JTextField(20);
        searchButton = new JButton("Search");
        clearButton = new JButton("Clear");

        JPanel buttonPanel = new JPanel();

        buttonPanel.add(searchField);
        buttonPanel.add(searchButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(addButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(viewButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);

        add(buttonPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        loadReferrals();

        setVisible(true);
        searchButton.addActionListener(e -> {
            String keyword = searchField.getText().trim();

            tableModel.setRowCount(0);

            List<Object[]> results = referralDAO.searchReferrals(keyword);

            for (Object[] referral : results) {
                tableModel.addRow(referral);
            }

            if (results.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No referrals found matching your search.");
            }
        });

        clearButton.addActionListener(e -> {
            searchField.setText("");
            loadReferrals();
        });
        viewButton.addActionListener(e -> showReferralDetails());
        deleteButton.addActionListener(e -> deleteSelectedReferral());
    }

    private void showAddReferralForm() {

        JTextField refNoField = new JTextField(15);
        JTextField dateField = new JTextField(15);
        JTextField purposeField = new JTextField(15);
        JTextField issuedByField = new JTextField(15);
        JTextArea remarksArea = new JTextArea(3, 15);

        JComboBox<ChoiceItem> episodeCombo = new JComboBox<>();
        JComboBox<ChoiceItem> facilityCombo = new JComboBox<>();

        //load existing pregnancy episodes
        List<String[]> episodes = referralDAO.getPregnancyEpisodes();

        for (String[] episode : episodes) {
            episodeCombo.addItem(new ChoiceItem(episode[0], episode[0] + " - Woman: " + episode[1]));
        }

        //load active receiving facilities only
        List<String[]> facilities = referralDAO.getFacilities();

        for (String[] facility : facilities) {
            if ("Active".equalsIgnoreCase(facility[2])) {
                facilityCombo.addItem(new ChoiceItem(facility[0], facility[0] + " - " + facility[1]));
            }
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Referral Reference:"));
        form.add(refNoField);

        form.add(new JLabel("Pregnancy Episode:"));
        form.add(episodeCombo);

        form.add(new JLabel("Receiving Facility:"));
        form.add(facilityCombo);

        form.add(new JLabel("Issue Date (YYYY-MM-DD):"));
        form.add(dateField);

        form.add(new JLabel("Purpose:"));
        form.add(purposeField);

        form.add(new JLabel("Issued By:"));
        form.add(issuedByField);

        form.add(new JLabel("Initial State:"));
        form.add(new JLabel("Issued"));

        form.add(new JLabel("Remarks:"));
        form.add(new JScrollPane(remarksArea));

        int choice = JOptionPane.showConfirmDialog(
                this, form, "Add New Referral",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        //validate required fields
        if (refNoField.getText().trim().isEmpty()
                || dateField.getText().trim().isEmpty()
                || purposeField.getText().trim().isEmpty()
                || issuedByField.getText().trim().isEmpty()) {

            JOptionPane.showMessageDialog(
                    this, "Please complete all required fields.");
            return;
        }

        if (episodeCombo.getSelectedItem() == null
                || facilityCombo.getSelectedItem() == null) {

            JOptionPane.showMessageDialog(this, "No eligible pregnancy episode or active member2.database.facility is available.");
            return;
        }


        //validate date format
        java.time.LocalDate issueDate;

        try {
            issueDate = java.time.LocalDate.parse(
                    dateField.getText().trim()
            );
        } catch (java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Please enter the date in YYYY-MM-DD format.");
            return;
        }

        //get selected pregnancy episode
        ChoiceItem selectedEpisode =
                (ChoiceItem) episodeCombo.getSelectedItem();

        //retrieve enrollment date
        java.time.LocalDate enrollmentDate =
                referralDAO.getPregnancyEnrollmentDate(selectedEpisode.id);

        if (enrollmentDate == null) {
            JOptionPane.showMessageDialog(this, "Unable to retrieve the pregnancy enrollment date.");
            return;
        }

        //member2.database.referral cannot predate episode enrollment
        if (issueDate.isBefore(enrollmentDate)) {
            JOptionPane.showMessageDialog(this,
                    "The member2.database.referral issue date cannot be earlier than the pregnancy enrollment date.\n"
                            + "Enrollment Date: " + enrollmentDate);
            return;
        }

        //check for duplicate member2.database.referral reference
        String refNo = refNoField.getText().trim();

        if (referralDAO.referralExists(refNo)) {
            JOptionPane.showMessageDialog(this, "This member2.database.referral reference already exists. Please enter a unique reference.");
            return;
        }


        ChoiceItem selectedFacility = (ChoiceItem) facilityCombo.getSelectedItem();

        Referral referral = new Referral(
                refNoField.getText().trim(),
                selectedEpisode.id,
                selectedFacility.id,
                dateField.getText().trim(),
                purposeField.getText().trim(),
                issuedByField.getText().trim(),
                "Issued",
                remarksArea.getText().trim()
        );

        boolean success = referralDAO.addReferral(referral);

        if (success) {
            JOptionPane.showMessageDialog(this, "Referral successfully added!");
            loadReferrals();
        } else {
            JOptionPane.showMessageDialog(this, "Unable to add member2.database.referral. Check the console for details.");
        }
    }

    private void showReferralDetails() {

        int selectedRow = referralTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a member2.database.referral first.");
            return;
        }

        StringBuilder details = new StringBuilder();

        details.append("REFERRAL DETAILS\n\n");

        details.append("Referral Reference: ")
                .append(tableModel.getValueAt(selectedRow, 0)).append("\n");

        details.append("Pregnancy Episode: ")
                .append(tableModel.getValueAt(selectedRow, 1)).append("\n");

        details.append("Woman Reference: ")
                .append(tableModel.getValueAt(selectedRow, 2)).append("\n");

        details.append("Receiving Facility: ")
                .append(tableModel.getValueAt(selectedRow, 3)).append("\n");

        details.append("Issue Date: ")
                .append(tableModel.getValueAt(selectedRow, 4)).append("\n");

        details.append("Purpose: ")
                .append(tableModel.getValueAt(selectedRow, 5)).append("\n");

        details.append("Issued By: ")
                .append(tableModel.getValueAt(selectedRow, 6)).append("\n");

        details.append("State: ")
                .append(tableModel.getValueAt(selectedRow, 7)).append("\n");

        details.append("Remarks: ")
                .append(tableModel.getValueAt(selectedRow, 8));

        JOptionPane.showMessageDialog(
                this, details.toString(),
                "Referral Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showEditReferralForm() {

        int selectedRow = referralTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a member2.database.referral first.");
            return;
        }

        String refNo = tableModel.getValueAt(selectedRow, 0).toString();

        String currentState =
                tableModel.getValueAt(selectedRow, 7).toString();

        String currentRemarks =
                tableModel.getValueAt(selectedRow, 8) == null
                        ? ""
                        : tableModel.getValueAt(selectedRow, 8).toString();

        String[] states = {"Issued", "Arranged", "Received", "Cancelled"};

        JComboBox<String> stateCombo = new JComboBox<>(states);
        stateCombo.setSelectedItem(currentState);

        JTextArea remarksArea = new JTextArea(currentRemarks, 3, 20);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Referral Reference:"));
        form.add(new JLabel(refNo));

        form.add(new JLabel("New State:"));
        form.add(stateCombo);

        form.add(new JLabel("Remarks:"));
        form.add(new JScrollPane(remarksArea));

        int choice = JOptionPane.showConfirmDialog(
                this, form, "Edit Referral",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String newState = stateCombo.getSelectedItem().toString();
        String newRemarks = remarksArea.getText().trim();

        if (newState.equals("Cancelled") && newRemarks.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please provide a cancellation explanation.");
            return;
        }

        boolean success = referralDAO.updateReferralState(refNo, newState, newRemarks);

        if (success) {
            JOptionPane.showMessageDialog(this, "Referral successfully updated!");
            loadReferrals();

        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "The requested state change could not be completed. "
                            + "Check linked appointments, attendance records, "
                            + "and cancellation requirements."
            );
        }
    }
    private void deleteSelectedReferral() {
        int selectedRow = referralTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a member2.database.referral to delete.");
            return;
        }

        String refNo = tableModel.getValueAt(selectedRow, 0).toString();

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure this member2.database.referral is an erroneous record?\n"
                        + "This action cannot be undone.\n\n"
                        + "Referral: " + refNo,
                "Confirm Referral Deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        if (referralDAO.deleteReferral(refNo)) {
            JOptionPane.showMessageDialog(this, "Referral deleted successfully.");
            loadReferrals();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Cannot delete this member2.database.referral.\n"
                            + "It may have linked appointments or an error occurred.");
        }
    }


    //stores member2.database reference separately from  display label
    private static class ChoiceItem {

        private final String id;
        private final String label;

        public ChoiceItem(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
    private void loadReferrals() {

        tableModel.setRowCount(0);
        List<Object[]> referrals = referralDAO.getAllReferrals();

        for (Object[] referral : referrals) {
            tableModel.addRow(referral);
        }
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new ReferralRegister();
        });
    }
}
