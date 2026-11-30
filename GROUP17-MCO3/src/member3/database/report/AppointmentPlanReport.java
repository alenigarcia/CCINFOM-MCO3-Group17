package member3.database.report;

import member3.database.appointment.AppointmentDAO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class AppointmentPlanReport extends JFrame {
    private final AppointmentPlanReportDAO dao = new AppointmentPlanReportDAO();
    private final JTextField start = new JTextField("2024-11-01");
    private final JTextField end = new JTextField("2026-10-31");
    private final JTextField minimum = new JTextField("0");
    private final JComboBox<AppointmentDAO.Option> facility = new JComboBox<>();
    private final JComboBox<AppointmentDAO.Option> service = new JComboBox<>();
    private final JComboBox<AppointmentDAO.Option> barangay = new JComboBox<>();
    private final JComboBox<String> state = new JComboBox<>();
    private final JLabel summary = new JLabel("Select filters and generate report.");
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Facility No.", "Facility Name", "Service", "Current State", "Appointment Count", "Distinct Episodes", "Distinct Women"}, 0){

        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public AppointmentPlanReport() {
        setTitle("Appointment Plans by Facility, Service, and Current State");
        setSize(1150, 650);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        JPanel top = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new GridLayout(0, 1));
        header.add(new JLabel("APPOINTMENT PLANS BY FACILITY, SERVICE, AND CURRENT STATE", SwingConstants.CENTER));
        header.add(new JLabel("Report 3 | Member 3 | Date basis: scheduled time (inclusive days)", SwingConstants.CENTER));
        top.add(header, BorderLayout.NORTH);
        JPanel p = new JPanel(new GridLayout(0, 4, 5, 5));
        p.setBorder(BorderFactory.createTitledBorder("Report Filters"));
        field(p, "Start date (YYYY-MM-DD)", start);
        field(p, "End date (YYYY-MM-DD)", end);
        field(p, "Minimum group count", minimum);
        field(p, "Facility", facility);
        field(p, "Service", service);
        field(p, "Current state", state);
        field(p, "Enrolment barangay", barangay);
        state.addItem("All");
        for (String s : AppointmentDAO.STATES) state.addItem(s);
        try {
            fill(facility, "SELECT fac_no,CONCAT(fac_no,' - ',facname) FROM facilities ORDER BY facname");
            fill(service, "SELECT svc_code,svc_name FROM services ORDER BY svc_name");
            fill(barangay, "SELECT brgycode,CONCAT(brgycode,' - ',brgyname) FROM barangay ORDER BY brgyname");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
        JButton generate = new JButton("Generate Report");
        generate.addActionListener((e) -> generate());
        p.add(generate);
        top.add(p, BorderLayout.CENTER);
        top.add(summary, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(new JLabel("Current states are not period-end states. Distinct women across groups cannot be summed as unique women or clinical outcomes."), BorderLayout.SOUTH);
        setVisible(true);
    }

    private void field(JPanel p, String name, JComponent c) {
        p.add(new JLabel(name));
        p.add(c);
    }

    private void fill(JComboBox<AppointmentDAO.Option> c, String sql) throws Exception {
        c.addItem(new AppointmentDAO.Option(null, "All"));
        for (AppointmentDAO.Option o : AppointmentDAO.options(sql)) c.addItem(o);
    }

    private String code(JComboBox<AppointmentDAO.Option> c) {
        AppointmentDAO.Option o = (AppointmentDAO.Option)c.getSelectedItem();
        return o == null ? null : o.getCode();
    }

    private LocalDate readDate(JTextField field, String name) {
        try {
            return LocalDate.parse(field.getText().trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid " + name + " in YYYY-MM-DD format.");
        }
    }

    private int readMinimum() {
        try {
            int count = Integer.parseInt(minimum.getText().trim());
            if (count < 0) throw new NumberFormatException();
            return count;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Minimum group count must be a nonnegative whole number.");
        }
    }

    // Read the selected filters and refresh the report table.

    private void generate() {
        try {
            LocalDate a = readDate(start, "start date");
            LocalDate b = readDate(end, "end date");
            if (a.isAfter(b)) {
                throw new IllegalArgumentException("Start date must not be after the end date.");
            }
            int n = readMinimum();
            java.util.List<Object[]> rows = dao.getReport(a, b, code(facility), code(service), state.getSelectedIndex() == 0 ? null : (String)state.getSelectedItem(), code(barangay), n);
            model.setRowCount(0);
            for (Object[] r : rows) model.addRow(r);
            summary.setText(a + " to " + b + " | Facility: " + facility.getSelectedItem() + " | Service: " + service.getSelectedItem() + " | State: " + state.getSelectedItem() + " | Barangay: " + barangay.getSelectedItem() + " | Min: " + n);
            if (rows.isEmpty()) JOptionPane.showMessageDialog(this, "No recorded appointment groups match the selected dates, filters and minimum count.\n" +
                "Try a wider date range, fewer filters or a lower minimum count.\n" +
                "This does not prove that no appointments or services occurred outside these records.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Invalid report or database error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(AppointmentPlanReport::new);
    }
}
