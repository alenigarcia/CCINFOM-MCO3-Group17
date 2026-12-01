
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
    private JTextField startDateField;
    private JTextField endDateField;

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
        deleteButton.addActionListener(e -> deleteSelectedReferral());
        refreshButton.addActionListener(e -> loadReferrals());
        viewButton.addActionListener(e -> showReferralDetails());

        searchField = new JTextField(15);
        startDateField = new JTextField(10);
        endDateField = new JTextField(10);

        searchButton = new JButton("Search");
        clearButton = new JButton("Clear");

        // Search panel
        JPanel searchPanel = new JPanel();

        searchPanel.add(new JLabel("Keyword:"));
        searchPanel.add(searchField);

        searchPanel.add(new JLabel("Issue Date From:"));
        searchPanel.add(startDateField);

        searchPanel.add(new JLabel("Issue Date To:"));
        searchPanel.add(endDateField);

        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

// Action buttons panel
        JPanel actionPanel = new JPanel();

        actionPanel.add(addButton);
        actionPanel.add(refreshButton);
        actionPanel.add(viewButton);
        actionPanel.add(editButton);
        actionPanel.add(deleteButton);

// Combine both panels
        JPanel topPanel = new JPanel(new BorderLayout());

        topPanel.add(searchPanel, BorderLayout.NORTH);
        topPanel.add(actionPanel, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        loadReferrals();
        setVisible(true);
        searchButton.addActionListener(e -> {
            String keyword = searchField.getText().trim();
            String startText = startDateField.getText().trim();
            String endText = endDateField.getText().trim();

            java.time.LocalDate startDate = null;
            java.time.LocalDate endDate = null;

            try {
                if (!startText.isEmpty()) {
                    startDate = java.time.LocalDate.parse(startText);
                }

                if (!endText.isEmpty()) {
                    endDate = java.time.LocalDate.parse(endText);
                }

                if (startDate != null && endDate != null
                        && startDate.isAfter(endDate)) {
                    JOptionPane.showMessageDialog(this,
                            "Start date cannot be later than end date.");
                    return;
                }

            } catch (java.time.format.DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this,
                        "Please enter dates in YYYY-MM-DD format.");
                return;
            }

            List<Object[]> results =
                    referralDAO.searchReferrals(keyword, startDate, endDate);

            tableModel.setRowCount(0);

            for (Object[] referral : results) {
                tableModel.addRow(referral);
            }

            if (results.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "No referrals found matching your search.");
            }
        });

        clearButton.addActionListener(e -> {
            searchField.setText("");
            startDateField.setText("");
            endDateField.setText("");
            loadReferrals();
        });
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
            String displayText = episode[0] + " | Woman Reference: " + episode[1];

            episodeCombo.addItem(
                    new ChoiceItem(episode[0], displayText)
            );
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
            issueDate = java.time.LocalDate.parse(dateField.getText().trim());
        } catch (java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Please enter the date in YYYY-MM-DD format.");
            return;
        }
        //referral issue date cannot be in the future
        if (issueDate.isAfter(java.time.LocalDate.now())) {
            JOptionPane.showMessageDialog(this, "The referral issue date cannot be in the future.");
            return;
        }

        //get selected pregnancy episode
        ChoiceItem selectedEpisode = (ChoiceItem) episodeCombo.getSelectedItem();

        //retrieve enrollment date
        java.time.LocalDate enrollmentDate = referralDAO.getPregnancyEnrollmentDate(selectedEpisode.id);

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
            JOptionPane.showMessageDialog(this,
                    "Please select a referral first.");
            return;
        }

        int modelRow = referralTable.convertRowIndexToModel(selectedRow);

        // Original referral information
        String refNo = tableModel.getValueAt(modelRow, 0).toString();
        String pregNo = tableModel.getValueAt(modelRow, 1).toString();

        String oldDate = tableModel.getValueAt(modelRow, 4).toString();
        String oldPurpose = tableModel.getValueAt(modelRow, 5).toString();
        String oldIssuer = tableModel.getValueAt(modelRow, 6).toString();
        String oldState = tableModel.getValueAt(modelRow, 7).toString();

        String oldRemarks = tableModel.getValueAt(modelRow, 8) == null
                ? ""
                : tableModel.getValueAt(modelRow, 8).toString();

        // Editable fields
        JTextField dateField = new JTextField(oldDate, 15);
        JTextField purposeField = new JTextField(oldPurpose, 15);
        JTextField issuerField = new JTextField(oldIssuer, 15);
        JTextArea remarksArea = new JTextArea(oldRemarks, 3, 15);

        String[] states = {"Issued", "Arranged", "Received", "Cancelled"};

        JComboBox<String> stateCombo = new JComboBox<>(states);
        stateCombo.setSelectedItem(oldState);

        // Form layout
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("Referral Reference:"));
        form.add(new JLabel(refNo));

        form.add(new JLabel("Pregnancy Episode:"));
        form.add(new JLabel(pregNo));

        form.add(new JLabel("Issue Date (YYYY-MM-DD):"));
        form.add(dateField);

        form.add(new JLabel("Purpose:"));
        form.add(purposeField);

        form.add(new JLabel("Issued By:"));
        form.add(issuerField);

        form.add(new JLabel("State:"));
        form.add(stateCombo);

        form.add(new JLabel("Remarks:"));
        form.add(new JScrollPane(remarksArea));

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                "Edit Referral",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        // New values
        String newDate = dateField.getText().trim();
        String newPurpose = purposeField.getText().trim();
        String newIssuer = issuerField.getText().trim();
        String newState = stateCombo.getSelectedItem().toString();
        String newRemarks = remarksArea.getText().trim();

        // Required fields
        if (newDate.isEmpty() || newPurpose.isEmpty()
                || newIssuer.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please complete all required fields.");
            return;
        }

        // Validate date
        java.time.LocalDate issueDate;

        try {
            issueDate = java.time.LocalDate.parse(newDate);
        } catch (java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this,
                    "Please enter the date in YYYY-MM-DD format.");
            return;
        }

        if (issueDate.isAfter(java.time.LocalDate.now())) {
            JOptionPane.showMessageDialog(this,
                    "The referral issue date cannot be in the future.");
            return;
        }

        java.time.LocalDate enrollmentDate =
                referralDAO.getPregnancyEnrollmentDate(pregNo);

        if (enrollmentDate == null || issueDate.isBefore(enrollmentDate)) {
            JOptionPane.showMessageDialog(this,
                    "The issue date cannot be earlier than the pregnancy enrollment date.");
            return;
        }
        //validate issue date against linked appointment booking dates
        if (!referralDAO.isValidReferralDate(refNo, issueDate)) {
            JOptionPane.showMessageDialog(this,
                    "The issue date cannot be later than an appointment's booking date linked to this referral.",
                    "Invalid Issue Date",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        //cancellation requires remarks
        if ("Cancelled".equals(newState) && newRemarks.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please provide a cancellation explanation.");
            return;
        }

        // Save changes with stale-save protection
        boolean success = referralDAO.updateReferral(
                refNo,
                newDate,
                newPurpose,
                newIssuer,
                newState,
                newRemarks,
                oldDate,
                oldPurpose,
                oldIssuer,
                oldState,
                oldRemarks
        );

        if (success) {
            JOptionPane.showMessageDialog(this,
                    "Referral successfully updated!");
            loadReferrals();
        } else {
            JOptionPane.showMessageDialog(this,
                    "Update failed. The referral may have been modified "
                            + "by another user, or the requested state is invalid.",
                    "Update Failed",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deleteSelectedReferral() {

        int selectedRow = referralTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a referral to delete.");
            return;
        }

        int modelRow = referralTable.convertRowIndexToModel(selectedRow);

        String refNo = tableModel.getValueAt(modelRow, 0).toString();

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "You are about to delete referral " + refNo + ".\n\n"
                        + "Before proceeding, confirm that:\n"
                        + "1. This referral is a verified erroneous record.\n"
                        + "2. It has no preservation requirement.\n"
                        + "3. You understand that deletion cannot be undone.\n\n"
                        + "Do you confirm all three conditions?",
                "Confirm Referral Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        if (referralDAO.deleteReferral(refNo)) {

            JOptionPane.showMessageDialog(this,
                    "Referral deleted successfully.");

            loadReferrals();

        } else {

            JOptionPane.showMessageDialog(this,
                    "Referral cannot be deleted.\n"
                            + "It may have linked appointments, or the record may no longer exist.",
                    "Deletion Not Allowed",
                    JOptionPane.WARNING_MESSAGE);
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
