package member1.database.report;

import member1.database.episode.EpisodeRegister;
import member1.database.woman.WomanDAO;
import member2.database.DBconnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static member1.database.report.WomanEpisodeReportDAO.*;

public class WomanEpisodeReport extends JFrame {

    // required filters
    private JTextField startField, endField, minField;

    // optional filters
    private JTextField womanField, lastnameField;
    private JComboBox<BrgyItem> brgyCombo;
    private JComboBox<String> regCombo, stateCombo;

    // report table and summary line
    private JTable reportTable;
    private DefaultTableModel tableModel;
    private JLabel summaryLabel;

    public WomanEpisodeReport() {
        setTitle("Registered Women and Episode Enrolment");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // header
        JLabel title = new JLabel("REGISTERED WOMEN AND EPISODE ENROLMENT", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 23));

        JLabel ownerLabel = new JLabel("Report 1 | Member 1", SwingConstants.CENTER);
        ownerLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        // tells the user which date is used
        JLabel dateBasisLabel = new JLabel(
                "Date Basis: Episode Enrolment Date (Inclusive); women registered on or before the end date",
                SwingConstants.CENTER);

        // header panels
        JPanel headerPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 10, 10, 10));
        headerPanel.add(title);
        headerPanel.add(ownerLabel);
        headerPanel.add(dateBasisLabel);

        // filters
        startField = new JTextField();
        endField = new JTextField();
        minField = new JTextField("0");
        womanField = new JTextField();
        lastnameField = new JTextField();
        brgyCombo = new JComboBox<>();
        regCombo = new JComboBox<>();
        stateCombo = new JComboBox<>();

        // hint when hovering at the date fields
        startField.setToolTipText("Enter date in YYYY-MM-DD");
        endField.setToolTipText("Enter date in YYYY-MM-DD");

        // filter panel
        JPanel filterPanel = new JPanel(new GridLayout(4, 4, 10, 10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Report Filters"));

        // dates
        filterPanel.add(new JLabel("Start Date (YYYY-MM-DD):"));
        filterPanel.add(startField);
        filterPanel.add(new JLabel("End Date (YYYY-MM-DD):"));
        filterPanel.add(endField);

        // woman filters
        filterPanel.add(new JLabel("Woman Reference:"));
        filterPanel.add(womanField);
        filterPanel.add(new JLabel("Family Name:"));
        filterPanel.add(lastnameField);

        // barangay and registration state
        filterPanel.add(new JLabel("Current Barangay:"));
        filterPanel.add(brgyCombo);
        filterPanel.add(new JLabel("Registration State:"));
        filterPanel.add(regCombo);

        // episode filters
        filterPanel.add(new JLabel("Episode State:"));
        filterPanel.add(stateCombo);
        filterPanel.add(new JLabel("Minimum Episodes:"));
        filterPanel.add(minField);

        // generate and clear buttons
        JButton generateButton = new JButton("Generate Report");
        JButton clearButton = new JButton("Clear Filters");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(generateButton);
        buttonPanel.add(clearButton);

        // put header, filters, buttons on top
        JPanel northPanel = new JPanel(new BorderLayout(5, 10));
        northPanel.add(headerPanel, BorderLayout.NORTH);
        northPanel.add(filterPanel, BorderLayout.CENTER);
        northPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(northPanel, BorderLayout.NORTH);

        String[] columns = {
                "Reference",
                "Family Name",
                "Given Name",
                "Current Barangay",
                "State",
                "Episodes"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Report Results"));
        add(scrollPane, BorderLayout.CENTER);

        // summary and notes at the bottom
        summaryLabel = new JLabel(" ");
        JLabel notesLabel = new JLabel("Notes: an episode count of 0 does not show that a woman has no "
                + "pregnancy outside this register. States shown are current, not as of the end date.");

        JPanel bottomPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));
        bottomPanel.add(summaryLabel);
        bottomPanel.add(notesLabel);
        add(bottomPanel, BorderLayout.SOUTH);

        loadDropdowns();

        // connect each button to its method
        generateButton.addActionListener(e -> generateReport());
        clearButton.addActionListener(e -> clearFilters());
    }

    // fill all the dropdowns
    private void loadDropdowns() {
        // first choice means no filter
        brgyCombo.addItem(new BrgyItem(null, "All Barangays"));
        regCombo.addItem("All States");
        for (String s : WomanDAO.REGSTAT) regCombo.addItem(s);
        stateCombo.addItem("All States");
        for (String s : EpisodeRegister.STATES) stateCombo.addItem(s);

        // barangays come from the database
        try (Connection con = DBconnection.getConnection()) {
            for (String[] b : WomanDAO.listBarangays(con))
                brgyCombo.addItem(new BrgyItem(b[0], b[1]));
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // check the filters, run the report, fill the table
    private void generateReport() {
        try (Connection con = DBconnection.getConnection()) {
            // validate dates and minimum count
            LocalDate start = parseDate(startField.getText());
            LocalDate end = parseDate(endField.getText());
            String minText = minField.getText().trim();
            int minCount = minText.isEmpty() ? 0 : Integer.parseInt(minText);

            // stop if the inputs are not valid
            String error = checkReport(start, end, minCount);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Invalid Filters", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // optional filters
            BrgyItem brgy = (BrgyItem) brgyCombo.getSelectedItem();
            String regstat = (String) regCombo.getSelectedItem();
            String pregstat = (String) stateCombo.getSelectedItem();

            // run the report ("All States" means no filter)
            List<String[]> rows = reportRows(con, start, end, womanField.getText(), lastnameField.getText(),
                    brgy == null ? null : brgy.code,
                    "All States".equals(regstat) ? null : regstat,
                    "All States".equals(pregstat) ? null : pregstat,
                    minCount);

            // refill the table
            tableModel.setRowCount(0);
            for (String[] r : rows) tableModel.addRow(r);

            // show the period and how many women
            summaryLabel.setText("Period: " + start + " to " + end + " (inclusive)  |  "
                    + rows.size() + " woman/women listed.");

            // tell the user if nothing matched
            if (rows.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No women match these filters. Try widening the dates, "
                                + "removing a filter, or lowering the minimum episode count.",
                        "No Results", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            // minimum is not a number
            JOptionPane.showMessageDialog(this, "Minimum episodes must be a whole number.",
                    "Invalid Number", JOptionPane.WARNING_MESSAGE);
        } catch (DateTimeParseException ex) {
            // date is in the wrong format
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-10-13.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // helper function: reset every filter
    private void clearFilters() {
        startField.setText("");
        endField.setText("");
        minField.setText("0");
        womanField.setText("");
        lastnameField.setText("");
        brgyCombo.setSelectedIndex(0);
        regCombo.setSelectedIndex(0);
        stateCombo.setSelectedIndex(0);

        // also empty the results
        tableModel.setRowCount(0);
        summaryLabel.setText(" ");
    }

    // helper function: blank means no date, bad format throws
    private LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) { return null; }
        return LocalDate.parse(text.trim());
    }

    // helper function: show a database error
    private void showDatabaseError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Could not generate the report: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }

    // helper function: dropdown item: shows the name, keeps the code
    private static class BrgyItem {
        final String code, label;

        BrgyItem(String code, String label) {
            this.code = code;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // run this window alone for testing
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WomanEpisodeReport().setVisible(true));
    }
}