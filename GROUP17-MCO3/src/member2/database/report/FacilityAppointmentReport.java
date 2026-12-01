package member2.database.report;
import member2.database.DBconnection;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class FacilityAppointmentReport extends JFrame {
    private final FacilityAppointmentReportDAO reportDAO = new FacilityAppointmentReportDAO();

    //dates and min fields
    private JTextField startDateField;
    private JTextField endDateField;
    private JTextField minAppointmentsField;

    //optional filters
    private JComboBox<Option> facilityCombo;
    private JComboBox<Option> typeCombo;
    private JComboBox<Option> cityCombo;
    private JComboBox<Option> serviceCombo;
    private JComboBox<String> stateCombo;

    //report table
    private JTable reportTable;
    private DefaultTableModel tableModel;

    public FacilityAppointmentReport() {
        setTitle("Facility Appointment Participation Report");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));


        //header
        JLabel title = new JLabel ("FACILITY APPOINTMENT PARTICIPATION", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 23));

        JLabel ownerLabel = new JLabel("Report 2 | Member 2", SwingConstants.CENTER);
        ownerLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        JLabel dateBasisLabel = new JLabel("Date Basis: Appointment Scheduled Date (Inclusive)", SwingConstants.CENTER);

        JPanel headerPanel = new JPanel(new GridLayout(3,1,5,5));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15,10,10,10));
        headerPanel.add(title);
        headerPanel.add(ownerLabel);
        headerPanel.add(dateBasisLabel);

        //filter panel
        JPanel filterPanel = new JPanel(new GridLayout(4, 4,10,10));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Report Filters"));

        startDateField = new JTextField();
        endDateField = new JTextField();
        minAppointmentsField = new JTextField("0");

        startDateField.setToolTipText("Enter date in YYYY-MM-DD");
        endDateField.setToolTipText("Enter date in YYYY-MM-DD");

        facilityCombo = new JComboBox<>();
        typeCombo = new JComboBox<>();
        cityCombo = new JComboBox<>();
        serviceCombo = new JComboBox<>();
        stateCombo = new JComboBox<>(new String[]{"All States", "Scheduled", "Attended", "Missed", "Cancelled", "Rescheduled"});

        //date filter
        filterPanel.add(new JLabel("Start Date (YYYY-MM-DD):"));
        filterPanel.add(startDateField);

        filterPanel.add(new JLabel("End Date (YYYY-MM-DD):"));
        filterPanel.add(endDateField);

        //facility filter
        filterPanel.add(new JLabel("Facility:"));
        filterPanel.add(facilityCombo);

        filterPanel.add(new JLabel("Facility Type:"));
        filterPanel.add(typeCombo);

        filterPanel.add(new JLabel("City:"));
        filterPanel.add(cityCombo);
        filterPanel.add(new JLabel("Service Type:"));
        filterPanel.add(serviceCombo);

        //appt filters
        filterPanel.add(new JLabel("Current Appointment State:"));
        filterPanel.add(stateCombo);

        filterPanel.add(new JLabel("Minimum Appointments:"));
        filterPanel.add(minAppointmentsField);

        //buttons
        JButton generateButton = new JButton("Generate Report");
        JButton clearButton = new JButton("Clear Filters");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(generateButton);
        buttonPanel.add(clearButton);

        JPanel northPanel = new JPanel(new BorderLayout(5,10));

        northPanel.add(headerPanel, BorderLayout.NORTH);
        northPanel.add(filterPanel, BorderLayout.CENTER);
        northPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);

        //results table
        String[] columns = {"Facility Reference", "Facility Name", "Facility Type",
        "Current State", "Total Appointments", "Unique Pregnancies", "Unique Women"};
        tableModel = new DefaultTableModel(columns, 0){
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        reportTable = new JTable(tableModel);
        reportTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        reportTable.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(reportTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Report Results"));

        JLabel notesLabel = new JLabel(
                "Notes: Facility states shown are current, not as of the end date. "
                        + "Appointment counts are based on the selected scheduled-date range. "
                        + "Historical appointment activity does not establish current facility availability."
        );

        notesLabel.setFont(new Font("Arial", Font.PLAIN, 11));

        JPanel resultsPanel = new JPanel(new BorderLayout());
        resultsPanel.add(scrollPane, BorderLayout.CENTER);
        resultsPanel.add(notesLabel, BorderLayout.SOUTH);

        add(resultsPanel, BorderLayout.CENTER);

        //load filter optionss
        loadDropdownOptions();
        //button actions
        generateButton.addActionListener(e -> generateReport());
        clearButton.addActionListener(e->clearFilters());
        setVisible(true);
    }

    //loads availab,e filter options from db
    private void loadDropdownOptions() {
        facilityCombo.addItem(new Option("All Facilities", null));
        typeCombo.addItem(new Option("All Types", null));
        cityCombo.addItem(new Option("All Cities", null));
        serviceCombo.addItem(new Option("All Services", null));

        try(Connection connection = DBconnection.getConnection()){
            //load all registered facilities
            String facilitySQL = """
                    SELECT fac_no, facname
                    FROM facilities
                    ORDER BY facname, fac_no
                    """;
            try(PreparedStatement statement = connection.prepareStatement(facilitySQL);
                ResultSet rs = statement.executeQuery()){
                while(rs.next()){
                    facilityCombo.addItem(new Option(rs.getString("facname"), rs.getString("fac_no")));
                }
            }
            //load facility types
            String typeSQL = """
                    SELECT ft_code, ft_name
                    FROM factype
                    ORDER BY ft_name
                    """;
            try (PreparedStatement statement = connection.prepareStatement(typeSQL);
                        ResultSet rs = statement.executeQuery()){
                while(rs.next()){
                    typeCombo.addItem(new Option(rs.getString("ft_name"), rs.getString("ft_code")));
                }
            }

            //load cities
            String citySQL = """
                    SELECT citycode, cityname
                    FROM city
                    ORDER BY cityname
                    """;

            try (PreparedStatement statement = connection.prepareStatement(citySQL);
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    cityCombo.addItem(new Option(rs.getString("cityname"), rs.getString("citycode")));
                }
            }

            //load services
            String serviceSQL = """
                    SELECT svc_code, svc_name
                    FROM services
                    ORDER BY svc_name
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(serviceSQL);
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    serviceCombo.addItem(new Option(rs.getString("svc_name"), rs.getString("svc_code")));
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                    this, "Unable to load report filters:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    //generate facilitiy appt participation report
    private void generateReport() {
        try{
            String startText = startDateField.getText().trim();
            String endText = endDateField.getText().trim();

            if(startText.isEmpty() || endText.isEmpty()){
                JOptionPane.showMessageDialog(this, "Please enter a valid date");
                return;
            }
            LocalDate startDate = LocalDate.parse(startText);
            LocalDate endDate = LocalDate.parse(endText);

            if(startDate.isAfter(endDate)){
                JOptionPane.showMessageDialog(this, "Please enter a valid date. Start date cannot be later than end date");
                return;
            }

            //validate min appt count
            String minimumText =  minAppointmentsField.getText().trim();
            if(minimumText.isEmpty()){
                JOptionPane.showMessageDialog(this, "Please enter the minimum appointment count.");
                return;
            }

            int minAppointments = Integer.parseInt(minimumText);
            if(minAppointments < 0){
                JOptionPane.showMessageDialog(this, "Please enter a valid minimum appointment count. Minimum appointment count cannot be negative.");
                return;
            }

            //get optional facility filter
            Option selectedFacility = (Option) facilityCombo.getSelectedItem();
            String facilityNo = selectedFacility == null ? null : selectedFacility.value;
            //optional type filter
            Option selectedType = (Option) typeCombo.getSelectedItem();
            String facilityType = selectedType == null ? null : selectedType.value;
            //optional city filter
            Option selectedCity = (Option) cityCombo.getSelectedItem();
            String cityCode = selectedCity == null ? null : selectedCity.value;
            //optional service filter
            Option selectedService = (Option) serviceCombo.getSelectedItem();
            String serviceCode = selectedService == null ? null : selectedService.value;
            //optional appt state
            String appointmentState = (String)  stateCombo.getSelectedItem();
            if("All States".equals(appointmentState)){
                appointmentState = null;
            }

            //retrieve report results
            List<Object[]> results = reportDAO.getFacilityAppointmentReport(startDate, endDate, minAppointments, facilityNo,
                                    facilityType, cityCode, serviceCode, appointmentState);

            //clear prev reuslts
            tableModel.setRowCount(0);

            //display new result
            for(Object[] row : results){
                tableModel.addRow(row);
            }

            //no result feedbacl
            if (results.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this, "No facilities matched the selected report filters.", "No Results",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(
                    this,
                    "Report generated successfully.\n"
                            + "Facilities displayed: " + results.size(),
                    "Report Generated", JOptionPane.INFORMATION_MESSAGE
            );
        } catch(NumberFormatException e){
            JOptionPane.showMessageDialog(this, "Minimum appointments must be a valid whole number.");

        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Please enter valid dates in YYYY-MM-DD format.");
        }
    }

    //reset report filters
    private void clearFilters(){
        startDateField.setText("");
        endDateField.setText("");
        minAppointmentsField.setText("0");
        facilityCombo.setSelectedIndex(0);
        typeCombo.setSelectedIndex(0);
        cityCombo.setSelectedIndex(0);
        serviceCombo.setSelectedIndex(0);
        stateCombo.setSelectedIndex(0);
        tableModel.setRowCount(0);
    }

    //stores display label and database value of dropdown option
    private static class Option {
        String label;
        String value;
        public Option(String label, String value) {
            this.label = label;
            this.value = value;
        }
        @Override
        public String toString() {
            return label;
        }
    }

    // Temporary main method for GUI testing
    public static void main(String[] args) {

        SwingUtilities.invokeLater(
                FacilityAppointmentReport::new
        );
    }
}
