package member4.database.report;

import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// report 4 - recorded coordination activities by enrolment barangay and kind 
// this window does not show itself, always open it with: new ContactActivityReport().setVisible(true)
public class ContactActivityReport extends JFrame {

    private static final String[] KIND_MENU = {
            "All kinds", "1 - HomeVisit", "2 - Phone (includes unanswered attempts)", "3 - ServiceAttendance"};
    private static final String[] KIND_VALUES = {null, "HomeVisit", "Phone", "ServiceAttendance"};

    private final JTextField start = new JTextField("2025-01-01");
    private final JTextField end = new JTextField("2025-12-31");
    private final JComboBox<BrgyItem> barangay = new JComboBox<>();
    private final JTextField episode = new JTextField();
    private final JTextField worker = new JTextField();
    private final JTextField minimum = new JTextField("0");
    private final JComboBox<String> kind = new JComboBox<>(KIND_MENU);
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
        "Barangay Code", "Barangay Name", "Activity Kind", "Activities",
        "Distinct Episodes", "Distinct Women"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTextArea parameters = new JTextArea(3, 80);
    private final JLabel status = new JLabel(" ");

    public ContactActivityReport() {
        super("Report 4 | Recorded Coordination Activities by Enrolment Barangay and Kind");
        setLayout(new BorderLayout(10, 10));

        // header
        JLabel title = new JLabel("RECORDED COORDINATION ACTIVITIES BY ENROLMENT BARANGAY AND KIND", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 20));
        JLabel owner = new JLabel("Report 4 | Member 4", SwingConstants.CENTER);
        owner.setFont(new Font("Arial", Font.PLAIN, 14));
        JLabel basis = new JLabel("Date Basis: Actual Activity Time (inclusive dates), not recording time; "
                + "barangay = episode enrolment barangay, not current residence", SwingConstants.CENTER);
        JPanel header = new JPanel(new GridLayout(3, 1, 5, 5));
        header.setBorder(BorderFactory.createEmptyBorder(15, 10, 5, 10));
        header.add(title);
        header.add(owner);
        header.add(basis);

        // filters
        start.setToolTipText("Enter date in YYYY-MM-DD");
        end.setToolTipText("Enter date in YYYY-MM-DD");
        worker.setToolTipText("Matches worker names containing this text; not a verified staff ID");
        JPanel form = new JPanel(new GridLayout(4, 4, 10, 10));
        form.setBorder(BorderFactory.createTitledBorder("Report Filters"));
        field(form, "Start Date (YYYY-MM-DD):", start);
        field(form, "End Date, inclusive (YYYY-MM-DD):", end);
        field(form, "Enrolment Barangay:", barangay);
        field(form, "Activity Kind:", kind);
        field(form, "Episode Reference (exact):", episode);
        field(form, "Worker Name (text match):", worker);
        field(form, "Minimum Activity Count:", minimum);
        form.add(new JLabel(""));
        form.add(new JLabel(""));

        JButton run = new JButton("Generate Report");
        JButton clear = new JButton("Clear Filters");
        run.addActionListener(e -> generate());
        clear.addActionListener(e -> clearFilters());
        JPanel buttons = new JPanel();
        buttons.add(run);
        buttons.add(clear);

        JPanel north = new JPanel(new BorderLayout(5, 10));
        north.add(header, BorderLayout.NORTH);
        north.add(form, BorderLayout.CENTER);
        north.add(buttons, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        // shows the filters used + the results
        parameters.setEditable(false);
        parameters.setLineWrap(true);
        parameters.setWrapStyleWord(true);
        parameters.setBackground(getBackground());
        parameters.setBorder(BorderFactory.createTitledBorder("Report Parameters"));
        JTable table = new JTable(model);
        table.setRowHeight(25);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("Report Results"));
        JPanel center = new JPanel(new BorderLayout(5, 5));
        center.add(parameters, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JLabel notes = new JLabel("<html>Notes: unanswered calls are counted as activities, but they don't mean the person was reached. "
                + "Repeated activities only add to the activity count, not to distinct episodes or women, so don't add up "
                + "the women column across rows. Worker name is just a text match, not a staff ID.</html>");
        JPanel bottom = new JPanel(new GridLayout(2, 1, 5, 5));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));
        bottom.add(status);
        bottom.add(notes);
        add(bottom, BorderLayout.SOUTH);

        loadBarangays();
        setSize(1150, 720);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private void field(JPanel form, String label, JComponent input) {
        form.add(new JLabel(label));
        form.add(input);
    }

    private void loadBarangays() {
        barangay.addItem(new BrgyItem(null, "All Barangays"));
        try {
            for (String[] b : new ContactActivityReportDAO().barangays())
                barangay.addItem(new BrgyItem(b[0], b[0] + " - " + b[1]));
        } catch (SQLException ex) {
            status.setText("Database error: " + ex.getMessage());
        }
    }

    private void clearFilters() {
        start.setText("");
        end.setText("");
        barangay.setSelectedIndex(0);
        kind.setSelectedIndex(0);
        episode.setText("");
        worker.setText("");
        minimum.setText("0");
        model.setRowCount(0);
        parameters.setText("");
        status.setText(" ");
    }

    private void generate() {
        model.setRowCount(0);
        parameters.setText("");
        LocalDate first, last;
        int min;
        try {
            first = LocalDate.parse(start.getText().trim());
            last = LocalDate.parse(end.getText().trim());
        } catch (DateTimeParseException ex) {
            warn("Enter valid start and end dates in YYYY-MM-DD format (for example 2025-01-31).");
            return;
        }
        if (last.isBefore(first)) {
            warn("The start date can't be after the end date.");
            return;
        }
        try {
            min = Integer.parseInt(minimum.getText().trim());
        } catch (NumberFormatException ex) {
            warn("Minimum activity count must be a nonnegative whole number (0, 1, 2 ...).");
            return;
        }
        if (min < 0) {
            warn("Minimum activity count must be a nonnegative whole number (0, 1, 2 ...).");
            return;
        }

        BrgyItem brgy = (BrgyItem) barangay.getSelectedItem();
        String brgyCode = brgy == null ? null : brgy.code;
        String type = KIND_VALUES[kind.getSelectedIndex()];
        String ep = episode.getText().trim();
        String wk = worker.getText().trim();

        try {
            ContactActivityReportDAO dao = new ContactActivityReportDAO();
            if (!ep.isEmpty() && !dao.episodeExists(ep)) {
                warn("No episode has reference \"" + ep + "\". Leave it blank to include all episodes.");
                return;
            }
            List<Object[]> rows = dao.find(first, last, brgyCode, type, ep, wk, min);
            for (Object[] row : rows) model.addRow(row);

            parameters.setText("Report 4 | Owner: Member 4 | Dates: " + first + " to " + last
                    + " inclusive | Date basis: actual activity time (from " + first + " 00:00 up to but not including "
                    + last.plusDays(1) + " 00:00)\nFilters: enrolment barangay = "
                    + (brgyCode == null ? "all" : brgy.label) + "; kind = " + (type == null ? "all" : type)
                    + "; episode = " + (ep.isEmpty() ? "all" : ep) + "; worker name contains = "
                    + (wk.isEmpty() ? "any" : "\"" + wk + "\"") + " | Minimum activity count: " + min);

            if (rows.isEmpty()) {
                if (min <= 1)
                    status.setText("No recorded activities match these dates and filters. "
                            + "This doesn't prove no care happened, only that none was recorded here.");
                else
                    status.setText("No group has at least " + min + " activities for these dates and filters. "
                            + "This doesn't prove no care happened, only that none was recorded here.");
            } else {
                long total = 0;
                for (Object[] r : rows) total += (Long) r[3];
                status.setText(rows.size() + " group(s), " + total + " recorded activities, ordered by activity "
                        + "count (highest first), barangay code, and kind.");
            }
        } catch (IllegalArgumentException ex) {
            warn(ex.getMessage());
        } catch (SQLException ex) {
            status.setText("Database error: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void warn(String message) {
        status.setText(message);
        JOptionPane.showMessageDialog(this, message, "Check the Filters", JOptionPane.WARNING_MESSAGE);
    }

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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ContactActivityReport().setVisible(true));
    }
}
