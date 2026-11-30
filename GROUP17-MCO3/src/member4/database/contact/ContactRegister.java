package member4.database.contact;

import member2.database.DBconnection;
import member4.database.contact.ContactDAO.EpisodeInfo;
import member4.database.report.ContactActivityReport;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static member4.database.contact.ContactDAO.*;

// member 4 - contacts screen (home visits, phone calls, service attendance)
public class ContactRegister extends JFrame {

    // numbered choices, the word after the number is what gets saved
    private static final String[] KIND_MENU = {
            "1 - HomeVisit (home visit)",
            "2 - Phone (call or call attempt)",
            "3 - ServiceAttendance (attended an appointment)"
    };
    private static final String[] OUTCOME_MENU = {
            "1 - Reached",
            "2 - NoAnswer (not reached)",
            "3 - Unavailable (not reached)"
    };
    private static final String[] RELEASE_MENU = {
            "1 - Scheduled (needs follow-up)",
            "2 - Missed"
    };

    private JTextField contField, pregField, womanField, workerField, fromField, toField, apptField;
    private JComboBox<BrgyItem> brgyCombo;
    private JComboBox<String> kindCombo, basisCombo;
    private JTable contactTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;

    public ContactRegister() {
        setTitle("Contact Activities");
        setSize(1250, 650);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel heading = new JLabel("CONTACT ACTIVITIES");
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        // filter fields
        contField = new JTextField();
        pregField = new JTextField();
        womanField = new JTextField();
        workerField = new JTextField();
        fromField = new JTextField();
        toField = new JTextField();
        apptField = new JTextField();
        brgyCombo = new JComboBox<>();
        fillBarangays(brgyCombo);
        kindCombo = new JComboBox<>(new String[]{"All", "HomeVisit", "Phone", "ServiceAttendance"});
        basisCombo = new JComboBox<>(new String[]{"Actual activity time", "Recording time"});

        JPanel filterPanel = new JPanel(new GridLayout(4, 5, 5, 5));
        filterPanel.add(new JLabel("Contact Ref:"));
        filterPanel.add(new JLabel("Episode Ref:"));
        filterPanel.add(new JLabel("Woman (ref or name):"));
        filterPanel.add(new JLabel("Enrolment Barangay:"));
        filterPanel.add(new JLabel("Kind:"));
        filterPanel.add(contField);
        filterPanel.add(pregField);
        filterPanel.add(womanField);
        filterPanel.add(brgyCombo);
        filterPanel.add(kindCombo);
        filterPanel.add(new JLabel("Worker:"));
        filterPanel.add(new JLabel("Date Basis:"));
        filterPanel.add(new JLabel("From (YYYY-MM-DD):"));
        filterPanel.add(new JLabel("To, inclusive (YYYY-MM-DD):"));
        filterPanel.add(new JLabel("Appointment Ref (attendance):"));
        filterPanel.add(workerField);
        filterPanel.add(basisCombo);
        filterPanel.add(fromField);
        filterPanel.add(toField);
        filterPanel.add(apptField);

        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(filterPanel, BorderLayout.CENTER);
        topPanel.add(searchPanel, BorderLayout.SOUTH);

        String[] columns = {"Contact", "Episode", "Person", "Actual Time", "Recorded", "Kind", "Worker",
                "Address / Recipient & Outcome / Appointment & Evidence"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        // shows the full text of a cell when you hover over it
        contactTable = new JTable(tableModel) {
            @Override
            public String getToolTipText(MouseEvent e) {
                int r = rowAtPoint(e.getPoint()), c = columnAtPoint(e.getPoint());
                if (r < 0 || c < 0) return null;
                Object v = getValueAt(r, c);
                return v == null ? null : v.toString();
            }
        };
        contactTable.setRowHeight(25);
        contactTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF); // so the long details column can scroll sideways
        int[] widths = {125, 115, 200, 120, 120, 130, 140, 620};
        for (int i = 0; i < widths.length; i++)
            contactTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        // double click a row to view it
        contactTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) showDetails();
            }
        });
        JScrollPane scrollPane = new JScrollPane(contactTable);

        statusLabel = new JLabel(" ");
        JButton refreshButton = new JButton("Refresh");
        JButton addButton = new JButton("Record Contact");
        JButton viewButton = new JButton("View Details");
        JButton correctButton = new JButton("Correct");
        JButton deleteButton = new JButton("Delete Entry Error");
        JButton reportButton = new JButton("Report 4");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(refreshButton);
        buttonPanel.add(addButton);
        buttonPanel.add(viewButton);
        buttonPanel.add(correctButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(reportButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(statusLabel, BorderLayout.WEST);
        bottomPanel.add(buttonPanel, BorderLayout.EAST);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        add(mainPanel);

        searchButton.addActionListener(e -> runSearch(true));
        clearButton.addActionListener(e -> clearFilters());
        refreshButton.addActionListener(e -> runSearch(false));
        addButton.addActionListener(e -> showAddForm());
        viewButton.addActionListener(e -> showDetails());
        correctButton.addActionListener(e -> showCorrectForm());
        deleteButton.addActionListener(e -> showDeleteForm());
        // the report window doesn't show itself, so setVisible(true) is needed here
        reportButton.addActionListener(e -> new ContactActivityReport().setVisible(true));

        runSearch(false);
    }

    // search with the filters and fill the table

    private void runSearch(boolean showEmptyMessage) {
        try (Connection con = DBconnection.getConnection()) {
            LocalDate from = parseDate(fromField.getText());
            LocalDate to = parseDate(toField.getText());
            BrgyItem brgy = (BrgyItem) brgyCombo.getSelectedItem();
            String kind = (String) kindCombo.getSelectedItem();
            String basis = basisCombo.getSelectedIndex() == 1 ? "Recording" : "Actual";

            List<String[]> rows = searchContacts(con, contField.getText(), pregField.getText(),
                    womanField.getText(), brgy == null ? null : brgy.code,
                    "All".equals(kind) ? null : kind, workerField.getText(), basis, from, to,
                    apptField.getText());

            tableModel.setRowCount(0);
            for (String[] r : rows) tableModel.addRow(r);
            statusLabel.setText(rows.size() + " contact(s), newest actual time first."
                    + (from != null || to != null ? " Dates use " + basisCombo.getSelectedItem().toString().toLowerCase() + "." : ""));

            if (rows.isEmpty() && showEmptyMessage)
                JOptionPane.showMessageDialog(this,
                        "No contacts match those filters.\n"
                                + "(This doesn't mean nothing happened, only that nothing matching was recorded.)\n"
                                + "Try fewer filters or a wider date range.");
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2025-01-31.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Dates", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    private void clearFilters() {
        contField.setText("");
        pregField.setText("");
        womanField.setText("");
        workerField.setText("");
        fromField.setText("");
        toField.setText("");
        apptField.setText("");
        brgyCombo.setSelectedIndex(0);
        kindCombo.setSelectedIndex(0);
        basisCombo.setSelectedIndex(0);
        runSearch(false);
    }

    private String selectedRef() {
        int row = contactTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a contact first.");
            return null;
        }
        return (String) tableModel.getValueAt(contactTable.convertRowIndexToModel(row), 0);
    }

    // view details of the selected contact

    private void showDetails() {
        String ref = selectedRef();
        if (ref == null) return;
        try (Connection con = DBconnection.getConnection()) {
            String text = detailsText(con, ref);
            if (text == null) {
                JOptionPane.showMessageDialog(this, "This contact doesn't exist anymore. Please refresh the list.");
                return;
            }
            JTextArea area = new JTextArea(text);
            area.setEditable(false);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Contact Details " + ref,
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // record a new contact

    private EpisodeInfo pickEpisode(Connection con) throws SQLException {
        while (true) {
            String text = JOptionPane.showInputDialog(this,
                    "Search the episode (episode ref, woman ref or name):");
            if (text == null) return null;
            if (isBlank(text)) continue;

            List<EpisodeInfo> rows = findEpisodes(con, text);
            if (rows.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No episodes match \"" + text.trim() + "\". Try again.");
                continue;
            }
            JComboBox<String> choice = new JComboBox<>();
            for (EpisodeInfo e : rows) choice.addItem(e.toString());
            int result = JOptionPane.showConfirmDialog(this, choice, "Choose the episode",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) return rows.get(choice.getSelectedIndex());
        }
    }

    private void showAddForm() {
        try (Connection con = DBconnection.getConnection()) {
            EpisodeInfo ep = pickEpisode(con);
            if (ep == null) return;

            JComboBox<String> kindBox = new JComboBox<>(KIND_MENU);
            int pick = JOptionPane.showConfirmDialog(this, kindBox, "Activity kind for " + ep.pregNo,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (pick != JOptionPane.OK_OPTION) return;
            String kind = KINDS.get(kindBox.getSelectedIndex());

            List<String[]> appts = null;
            if (kind.equals("ServiceAttendance")) {
                appts = listAttendableAppointments(con, ep.pregNo, null);
                if (appts.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "Episode " + ep.pregNo + " has no appointment that can be marked attended.\n"
                                    + "Attendance needs an existing booking, add it first in the appointments module.",
                            "No Eligible Appointment", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }

            String now = formatTime(manilaNow().withSecond(0).withNano(0));
            ContactForm f = new ContactForm(kind, ep, appts);
            f.refF.setText(nextContactRef(con, manilaToday()));
            f.actualF.setText(now);
            f.recordF.setText(now);
            f.workerF.setText(ep.leadWrk);
            if (kind.equals("HomeVisit")) f.addressF.setText(ep.address);
            if (kind.equals("Phone")) f.toF.setText(ep.firstName + " " + ep.lastName);

            while (true) {
                int result = JOptionPane.showConfirmDialog(this, f.panel, "Record " + kind,
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result != JOptionPane.OK_OPTION) return;
                try {
                    Contact c = f.toContact(f.refF.getText().trim(), ep.pregNo);
                    String error = addContact(con, c, f.reviewBox.isSelected());
                    if (error == null) {
                        JOptionPane.showMessageDialog(this, "Contact " + c.getContNo() + " saved."
                                + (c.isAttendance() ? "\nThe appointment is now Attended (and its referral Received, if it has one)." : "")
                                + (c.isPhone() && !"Reached".equals(c.getCallOut()) ? "\nSaved as a call attempt (the person was not reached)." : ""));
                        runSearch(false);
                        return;
                    }
                    JOptionPane.showMessageDialog(this, error + "\nNothing was saved, please fix it and try again.",
                            "Cannot Save", JOptionPane.WARNING_MESSAGE);
                } catch (DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(this, "Times must look like 2025-01-31 14:30.",
                            "Invalid Time", JOptionPane.WARNING_MESSAGE);
                }
            }
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // correct the selected contact

    private void showCorrectForm() {
        String ref = selectedRef();
        if (ref == null) return;
        try (Connection con = DBconnection.getConnection()) {
            Contact original = getContact(con, ref);
            if (original == null) {
                JOptionPane.showMessageDialog(this, "This contact doesn't exist anymore. Please refresh the list.");
                return;
            }
            EpisodeInfo ep = getEpisode(con, original.getPregNo());
            List<String[]> appts = original.isAttendance()
                    ? listAttendableAppointments(con, original.getPregNo(), original.getContNo()) : null;

            ContactForm f = new ContactForm(original.getConType(), ep, appts);
            f.fill(original);

            while (true) {
                int result = JOptionPane.showConfirmDialog(this, f.panel, "Correct " + ref,
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result != JOptionPane.OK_OPTION) return;
                try {
                    Contact changed = f.toContact(original.getContNo(), original.getPregNo());
                    String releaseAs = null;
                    if (changed.isAttendance() && original.getApptNo() != null
                            && !original.getApptNo().equals(changed.getApptNo())) {
                        JComboBox<String> releaseBox = new JComboBox<>(RELEASE_MENU);
                        int ok = JOptionPane.showConfirmDialog(this, new Object[]{
                                "Attendance moves from " + original.getApptNo() + " to " + changed.getApptNo() + ".",
                                "What should " + original.getApptNo() + " become?", releaseBox},
                                "Old appointment", JOptionPane.OK_CANCEL_OPTION);
                        if (ok != JOptionPane.OK_OPTION) continue;
                        releaseAs = releaseBox.getSelectedIndex() == 0 ? "Scheduled" : "Missed";
                    }
                    String error = correctContact(con, original, changed, f.reviewBox.isSelected(), releaseAs);
                    if (error == null) {
                        JOptionPane.showMessageDialog(this, "Contact " + ref + " corrected.");
                        runSearch(false);
                        return;
                    }
                    JOptionPane.showMessageDialog(this, error + "\nNothing was saved.",
                            "Cannot Save", JOptionPane.WARNING_MESSAGE);
                    if (error.contains("Please refresh")) {
                        runSearch(false);
                        return;
                    }
                } catch (DateTimeParseException ex) {
                    JOptionPane.showMessageDialog(this, "Times must look like 2025-01-31 14:30.",
                            "Invalid Time", JOptionPane.WARNING_MESSAGE);
                }
            }
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // delete a contact that was entered by mistake

    private void showDeleteForm() {
        String ref = selectedRef();
        if (ref == null) return;
        try (Connection con = DBconnection.getConnection()) {
            Contact original = getContact(con, ref);
            if (original == null) {
                JOptionPane.showMessageDialog(this, "This contact doesn't exist anymore. Please refresh the list.");
                return;
            }

            JTextArea info = new JTextArea(detailsText(con, ref));
            info.setEditable(false);
            info.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            JTextField reasonF = new JTextField(30);
            JCheckBox errorBox = new JCheckBox(
                    "This was entered by mistake (duplicate, wrong episode, or it didn't happen)");
            JComboBox<String> releaseBox = new JComboBox<>(RELEASE_MENU);

            JPanel form = new JPanel(new BorderLayout(5, 5));
            form.add(new JScrollPane(info), BorderLayout.CENTER);
            JPanel south = new JPanel(new GridLayout(0, 1, 4, 4));
            south.add(new JLabel("Only delete mistakes. Real activities, even unanswered calls, should stay."));
            south.add(errorBox);
            south.add(new JLabel("Reason (required):"));
            south.add(reasonF);
            boolean linked = original.getApptNo() != null;
            if (linked) {
                south.add(new JLabel("Appointment " + original.getApptNo()
                        + " will lose its attendance record. Set it to:"));
                south.add(releaseBox);
            }
            form.add(south, BorderLayout.SOUTH);
            form.setPreferredSize(new Dimension(720, 520));

            int result = JOptionPane.showConfirmDialog(this, form, "Delete Entry Error " + ref,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (result != JOptionPane.OK_OPTION) return;
            if (!errorBox.isSelected()) {
                JOptionPane.showMessageDialog(this, "Please tick the box to confirm it was a mistake. Nothing was deleted.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Delete contact " + ref + " permanently?" + (linked ? "\nThe appointment (and its referral) will be updated too." : ""),
                    "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;

            String error = deleteContact(con, original, reasonF.getText(),
                    linked ? (releaseBox.getSelectedIndex() == 0 ? "Scheduled" : "Missed") : null);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error + "\nNothing was deleted.",
                        "Cannot Delete", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Contact " + ref + " deleted.");
            }
            runSearch(false);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // the form

    // form for adding and correcting, it only shows the fields of the chosen kind
    private class ContactForm {
        final String kind;
        final JPanel panel = new JPanel(new GridLayout(0, 2, 10, 8));
        final JTextField refF = new JTextField(20);
        final JTextField actualF = new JTextField();
        final JTextField recordF = new JTextField();
        final JTextField workerF = new JTextField();
        final JTextField notesF = new JTextField();
        final JTextField addressF = new JTextField();
        final JTextField accessF = new JTextField();
        final JTextField toF = new JTextField();
        final JComboBox<String> outcomeBox = new JComboBox<>(OUTCOME_MENU);
        final JComboBox<String> apptBox = new JComboBox<>();
        final JTextField providerF = new JTextField();
        final JTextField evidenceF = new JTextField();
        final JCheckBox reviewBox = new JCheckBox("Supervisor reviewed this entry");
        final List<String[]> appts;

        ContactForm(String kind, EpisodeInfo ep, List<String[]> appts) {
            this.kind = kind;
            this.appts = appts;

            panel.add(new JLabel("Episode:"));
            panel.add(new JLabel(ep == null ? "?" : ep.pregNo + " - " + ep.womanNo + " " + ep.womanName()));
            panel.add(new JLabel("Enrolment barangay / state:"));
            panel.add(new JLabel(ep == null ? "?" : ep.brgyCode + " " + ep.brgyName + " / " + ep.pregStat
                    + (ep.closeDt == null ? "" : " " + ep.closeDt)));
            panel.add(new JLabel("Kind:"));
            panel.add(new JLabel(kind));
            panel.add(new JLabel("Contact Ref:"));
            panel.add(refF);
            panel.add(new JLabel("Actual time (YYYY-MM-DD HH:MM):"));
            panel.add(actualF);
            panel.add(new JLabel("Recorded time (YYYY-MM-DD HH:MM):"));
            panel.add(recordF);
            panel.add(new JLabel("Worker:"));
            panel.add(workerF);
            panel.add(new JLabel("Notes (optional):"));
            panel.add(notesF);

            switch (kind) {
                case "HomeVisit":
                    panel.add(new JLabel("Visited address (this visit):"));
                    panel.add(addressF);
                    panel.add(new JLabel("Access / context note (optional):"));
                    panel.add(accessF);
                    break;
                case "Phone":
                    panel.add(new JLabel("Intended contact person:"));
                    panel.add(toF);
                    panel.add(new JLabel("Call outcome:"));
                    panel.add(outcomeBox);
                    break;
                default:
                    for (String[] a : appts) apptBox.addItem(a[1]);
                    panel.add(new JLabel("Attended appointment:"));
                    panel.add(apptBox);
                    panel.add(new JLabel("Source provider:"));
                    panel.add(providerF);
                    panel.add(new JLabel("Attendance evidence ref:"));
                    panel.add(evidenceF);
                    if (ep != null && !ep.isMonitoring()) {
                        panel.add(new JLabel("Episode is " + ep.pregStat + " - late attendance:"));
                        panel.add(reviewBox);
                    }
            }
        }

        void fill(Contact c) {
            refF.setText(c.getContNo());
            refF.setEditable(false);
            actualF.setText(formatTime(c.getContDt()));
            recordF.setText(formatTime(c.getRecordDt()));
            workerF.setText(c.getWorker());
            notesF.setText(c.getNotes() == null ? "" : c.getNotes());
            addressF.setText(c.getVisitAdr() == null ? "" : c.getVisitAdr());
            accessF.setText(c.getAccessNt() == null ? "" : c.getAccessNt());
            toF.setText(c.getContTo() == null ? "" : c.getContTo());
            if (c.getCallOut() != null) outcomeBox.setSelectedIndex(CALL_OUTCOMES.indexOf(c.getCallOut()));
            providerF.setText(c.getProvider() == null ? "" : c.getProvider());
            evidenceF.setText(c.getAttendRf() == null ? "" : c.getAttendRf());
            if (appts != null && c.getApptNo() != null) {
                for (int i = 0; i < appts.size(); i++)
                    if (appts.get(i)[0].equals(c.getApptNo())) apptBox.setSelectedIndex(i);
            }
        }

        Contact toContact(String ref, String pregNo) {
            Contact c = new Contact(ref, pregNo, parseDateTime(actualF.getText()), parseDateTime(recordF.getText()),
                    kind, workerF.getText(), notesF.getText());
            switch (kind) {
                case "HomeVisit":
                    c.setHomeVisit(addressF.getText(), accessF.getText());
                    break;
                case "Phone":
                    c.setPhone(toF.getText(), CALL_OUTCOMES.get(outcomeBox.getSelectedIndex()));
                    break;
                default:
                    int i = apptBox.getSelectedIndex();
                    c.setAttendance(i < 0 ? null : appts.get(i)[0], providerF.getText(), evidenceF.getText());
            }
            return c;
        }
    }

    // helper functions

    private LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        return LocalDate.parse(text.trim());
    }

    private void fillBarangays(JComboBox<BrgyItem> combo) {
        combo.removeAllItems();
        combo.addItem(new BrgyItem(null, "All"));
        try (Connection con = DBconnection.getConnection()) {
            for (String[] b : listBarangays(con)) combo.addItem(new BrgyItem(b[0], b[0] + " - " + b[1]));
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    private void showDatabaseError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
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
        SwingUtilities.invokeLater(() -> new ContactRegister().setVisible(true));
    }
}
