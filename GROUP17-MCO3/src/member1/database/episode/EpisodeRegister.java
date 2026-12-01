package member1.database.episode;

import member1.database.woman.Woman;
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

import static member1.database.episode.EpisodeDAO.*;

public class EpisodeRegister extends JFrame {
    public static final List<String> STATES = List.of("Monitoring", "Transferred", "Closed");

    private JTextField pregField, womanField, fromField, toField, leadField;
    private JComboBox<BrgyItem> brgyCombo;
    private JComboBox<String> stateCombo;
    private JTable episodeTable;
    private DefaultTableModel tableModel;

    public EpisodeRegister() {
        setTitle("Pregnancy Episodes");
        setSize(1100, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        // main panel
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // heading
        JLabel heading = new JLabel("PREGNANCY EPISODES");
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        // filter fields
        pregField = new JTextField();
        womanField = new JTextField();
        fromField = new JTextField();
        toField = new JTextField();
        leadField = new JTextField();
        brgyCombo = new JComboBox<>();
        fillBarangays(brgyCombo, true);
        stateCombo = new JComboBox<>();
        stateCombo.addItem("All");
        for (String s : STATES) stateCombo.addItem(s);

        // filter panels
        JPanel filterPanel = new JPanel(new GridLayout(2, 7, 5, 5));
        filterPanel.add(new JLabel("Episode Ref:"));
        filterPanel.add(new JLabel("Woman Ref:"));
        filterPanel.add(new JLabel("Enrolled From (YYYY-MM-DD):"));
        filterPanel.add(new JLabel("Enrolled To (YYYY-MM-DD):"));
        filterPanel.add(new JLabel("Barangay:"));
        filterPanel.add(new JLabel("Lead Worker:"));
        filterPanel.add(new JLabel("State:"));
        filterPanel.add(pregField);
        filterPanel.add(womanField);
        filterPanel.add(fromField);
        filterPanel.add(toField);
        filterPanel.add(brgyCombo);
        filterPanel.add(leadField);
        filterPanel.add(stateCombo);

        // search and clear buttons
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(searchButton);
        searchPanel.add(clearButton);

        JPanel topPanel = new JPanel(new BorderLayout(5, 5));
        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(filterPanel, BorderLayout.CENTER);
        topPanel.add(searchPanel, BorderLayout.SOUTH);

        String[] columns = {
                "Episode",
                "Woman",
                "Enrolled",
                "EDD",
                "EDD Source",
                "State",
                "Ended",
                "Reason"
        };

        // make the table read-only
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        episodeTable = new JTable(tableModel);
        episodeTable.setRowHeight(25);
        episodeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(episodeTable);

        // action buttons at the bottom
        JButton refreshButton = new JButton("Refresh");
        JButton enrolButton = new JButton("Enrol");
        JButton correctButton = new JButton("Correct");
        JButton closeButton = new JButton("Transfer / Close");
        JButton deleteButton = new JButton("Delete");
        JButton viewButton = new JButton("View Details");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(refreshButton);
        buttonPanel.add(enrolButton);
        buttonPanel.add(correctButton);
        buttonPanel.add(closeButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(viewButton);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(mainPanel);

        // connect each button to its method
        searchButton.addActionListener(e -> runSearch(true));
        clearButton.addActionListener(e -> clearFilters());
        refreshButton.addActionListener(e -> runSearch(false));
        enrolButton.addActionListener(e -> showEnrolForm());
        correctButton.addActionListener(e -> showCorrectForm());
        closeButton.addActionListener(e -> showCloseForm());
        deleteButton.addActionListener(e -> showDeleteEpisode());
        viewButton.addActionListener(e -> showEpisodeDetails());

        // load all episodes on start
        runSearch(false);
    }

    // search with the filters and fill the table
    private void runSearch(boolean showEmptyMessage) {
        try (Connection con = DBconnection.getConnection()) {
            LocalDate from = parseDate(fromField.getText());
            LocalDate to = parseDate(toField.getText());
            BrgyItem brgy = (BrgyItem) brgyCombo.getSelectedItem();
            String state = (String) stateCombo.getSelectedItem();

            List<String[]> rows = searchEpisodes(con, pregField.getText(), womanField.getText(),
                    from, to, brgy == null ? null : brgy.code, leadField.getText(),
                    "All".equals(state) ? null : state);

            // refill the table
            tableModel.setRowCount(0);
            for (String[] r : rows) tableModel.addRow(r);

            if (rows.isEmpty() && showEmptyMessage)
                JOptionPane.showMessageDialog(this, "No episodes match those filters.");
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-10-13.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // reset every filter
    private void clearFilters() {
        pregField.setText("");
        womanField.setText("");
        fromField.setText("");
        toField.setText("");
        leadField.setText("");
        brgyCombo.setSelectedIndex(0);
        stateCombo.setSelectedIndex(0);
        runSearch(false);
    }

    // get the selected episode ref
    private String selectedRef() {
        int row = episodeTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an episode first.");
            return null;
        }
        return (String) tableModel.getValueAt(row, 0);
    }

    private String pickWoman(Connection con) throws SQLException {
        while (true) {
            String name = JOptionPane.showInputDialog(this, "Search the woman by family or given name:");
            if (name == null) { return null; }      // cancelled
            if (isBlank(name)) continue;

            List<String[]> rows = WomanDAO.searchWomen(con, null, name.trim(), null, null, null, null);
            if (rows.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No women match. Try again.");
                continue;
            }

            // let the user pick from the matches
            JComboBox<String> choice = new JComboBox<>();
            for (String[] r : rows)
                choice.addItem(r[0] + " | " + r[1] + ", " + r[2] + " " + r[3] + " | born " + r[4]
                        + " | " + r[5] + " | " + r[7]);

            int result = JOptionPane.showConfirmDialog(this, choice, "Choose the woman",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result == JOptionPane.OK_OPTION) { return rows.get(choice.getSelectedIndex())[0]; }
        }
    }

    private void showEnrolForm() {
        try (Connection con = DBconnection.getConnection()){
            String woman_no = pickWoman(con);
            if (woman_no == null) { return; }

            // warn if she is not currently Active
            Woman picked = WomanDAO.getWoman(con, woman_no);
            if (picked != null && !"Active".equals(picked.getRegstat())) {
                int go = JOptionPane.showConfirmDialog(this,
                        "This woman's registration state is " + picked.getRegstat() + ".\nEnrol a new episode anyway?",
                        "Registration Not Active", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (go != JOptionPane.YES_OPTION) { return; }
            }

            // her current barangay and any open episode
            String current = findMonitoring(con, woman_no);
            String homeBrgy = currentBrgyCode(con, woman_no);

            JTextField pregF = new JTextField();
            JTextField enrollF = new JTextField(LocalDate.now().toString());
            JComboBox<BrgyItem> brgyBox = new JComboBox<>();
            fillBarangays(brgyBox, false);
            selectBrgy(brgyBox, homeBrgy);
            JTextField eddF = new JTextField();
            JTextField srcF = new JTextField();
            JTextField leadF = new JTextField();
            JTextField remarksF = new JTextField();

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.add(new JLabel("Woman:"));
            form.add(new JLabel(woman_no));
            form.add(new JLabel("Episode Ref:"));
            form.add(pregF);
            form.add(new JLabel("Enrolment Date (YYYY-MM-DD):"));
            form.add(enrollF);
            form.add(new JLabel("Enrolment Barangay:"));
            form.add(brgyBox);
            form.add(new JLabel("EDD (optional):"));
            form.add(eddF);
            form.add(new JLabel("EDD Source:"));
            form.add(srcF);
            form.add(new JLabel("Lead Worker:"));
            form.add(leadF);
            form.add(new JLabel("Remarks:"));
            form.add(remarksF);

            // warn about a second monitoring episode
            if (current != null) {
                form.add(new JLabel("Note: already Monitoring in"));
                form.add(new JLabel(current + " (explain in remarks)"));
            }

            int result = JOptionPane.showConfirmDialog(
                    this, form, "Enrol Episode",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) { return; }

            // validate dates
            LocalDate enrolldt = parseDate(enrollF.getText());
            LocalDate edd = parseDate(eddF.getText());
            BrgyItem brgy = (BrgyItem) brgyBox.getSelectedItem();

            // save to the database
            String error = addEpisode(con, pregF.getText().trim(), woman_no, enrolldt, edd,
                    srcF.getText(), brgy == null ? null : brgy.code, leadF.getText(), remarksF.getText());

            if (error != null) {
                JOptionPane.showMessageDialog(this, error + "\nNothing was saved.",
                        "Cannot Enrol", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Episode enrolled.");
                runSearch(false);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-10-13.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    private void showCorrectForm() {
        String preg_no = selectedRef();
        if (preg_no == null) { return; }

        try (Connection con = DBconnection.getConnection()) {
            Episode ep = getEpisode(con, preg_no);
            if (ep == null) {
                JOptionPane.showMessageDialog(this, "No episode has that reference.");
                return;
            }

            // prefill with the current values
            JTextField eddF = new JTextField(ep.getEdd() == null ? "" : ep.getEdd().toString());
            JTextField srcF = new JTextField(ep.getEddsrc() == null ? "" : ep.getEddsrc());
            JTextField leadF = new JTextField(ep.getLeadwrk());
            JTextField remarksF = new JTextField(ep.getRemarks() == null ? "" : ep.getRemarks());

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.add(new JLabel("Episode:"));
            form.add(new JLabel(preg_no));
            form.add(new JLabel("EDD (YYYY-MM-DD, blank if unknown):"));
            form.add(eddF);
            form.add(new JLabel("EDD Source:"));
            form.add(srcF);
            form.add(new JLabel("Lead Worker:"));
            form.add(leadF);
            form.add(new JLabel("Remarks:"));
            form.add(remarksF);

            int result = JOptionPane.showConfirmDialog(this, form, "Correct Episode",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) { return; }

            LocalDate edd = parseDate(eddF.getText());

            // save to the database
            String error = correctEpisode(con, preg_no, edd, srcF.getText(),
                    leadF.getText(), remarksF.getText(), ep);

            if (error != null) {
                JOptionPane.showMessageDialog(this, error + "\nNothing was saved.",
                        "Cannot Save", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Episode corrected.");
                runSearch(false);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-10-13.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // transfer or close an episode
    private void showCloseForm(){
        String preg_no = selectedRef();
        if (preg_no == null) { return; }

        try (Connection con = DBconnection.getConnection()) {
            Episode ep = getEpisode(con, preg_no);
            if (ep == null) {
                JOptionPane.showMessageDialog(this, "No episode has that reference.");
                return;
            }

            if (!ep.getPregstat().equals("Monitoring")) {
                JOptionPane.showMessageDialog(this, "Only a Monitoring episode can be transferred or closed.");
                return;
            }

            int pendingAppts = countPendingAppointments(con, preg_no);
            int pendingRefs = countPendingReferrals(con, preg_no);

            JComboBox<String> stateBox = new JComboBox<>(new String[]{"Transferred", "Closed"});
            JTextField dateF = new JTextField(LocalDate.now().toString());
            JTextField reasonF = new JTextField();

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.add(new JLabel("Episode:"));
            form.add(new JLabel(preg_no));
            form.add(new JLabel("New State:"));
            form.add(stateBox);
            form.add(new JLabel("Ending Date (YYYY-MM-DD):"));
            form.add(dateF);
            form.add(new JLabel("Ending Reason:"));
            form.add(reasonF);
            form.add(new JLabel("Will be cancelled:"));
            form.add(new JLabel(pendingAppts + " appointment(s), " + pendingRefs + " referral(s)"));

            int result = JOptionPane.showConfirmDialog(
                    this, form, "Transfer / Close Episode",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) { return; }

            LocalDate closedt = parseDate(dateF.getText());

            // save to the database
            String error = closeEpisode(con, preg_no, (String) stateBox.getSelectedItem(),
                    closedt, reasonF.getText());

            if (error != null) {
                JOptionPane.showMessageDialog(this, error + "\nNothing was saved.",
                        "Cannot Close", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Episode updated.");
                runSearch(false);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-10-13.",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // delete a wrongly entered episode
    private void showDeleteEpisode() {
        String preg_no = selectedRef();
        if (preg_no == null) { return; }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Is episode " + preg_no + " an erroneous record?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm != JOptionPane.YES_OPTION) { return; }

        try (Connection con = DBconnection.getConnection()) {
            String error = deleteEpisode(con, preg_no);
            if (error != null) {
                JOptionPane.showMessageDialog(this, error, "Cannot Delete", JOptionPane.WARNING_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Episode deleted.");
                runSearch(false);
            }
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // show the full episode details
    private void showEpisodeDetails(){
        String preg_no = selectedRef();
        if (preg_no == null) { return; }

        try (Connection con = DBconnection.getConnection()) {
            Episode ep = getEpisode(con, preg_no);
            if (ep == null) {
                JOptionPane.showMessageDialog(this, "No episode has that reference.");
                return;
            }

            // Woman's name for display
            Woman w = WomanDAO.getWoman(con, ep.getWoman_no());
            String womanName = (w == null) ? "" : " (" + w.getLastname() + ", " + w.getFirstname() + ")";

            String details =
                    "Episode:        " + ep.getPreg_no() + "\n" +
                            "Woman:          " + ep.getWoman_no() + womanName + "\n" +
                            "Enrolled:       " + ep.getEnrolldt() + "\n" +
                            "EDD:            " + (ep.getEdd() == null ? "unknown" : ep.getEdd() + " (" + ep.getEddsrc() + ")") + "\n" +
                            "Barangay:       " + WomanDAO.getBrgyName(con, ep.getBrgy_code()) + "\n" +
                            "Lead Worker:    " + ep.getLeadwrk() + "\n" +
                            "State:          " + ep.getPregstat() + "\n" +
                            (ep.getClosedt() == null ? "" : "Ended:          " + ep.getClosedt() + " - " + ep.getClosersn() + "\n") +
                            "Remarks:        " + (isBlank(ep.getRemarks()) ? "none" : ep.getRemarks()) + "\n" +
                            "Appointments:   " + countLinked(con, "appointments", preg_no) + "\n" +
                            "Referrals:      " + countLinked(con, "referrals", preg_no) + "\n" +
                            "Contacts:       " + countLinked(con, "contacts", preg_no);

            JOptionPane.showMessageDialog(this, details, "Episode Details", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // helper function: blank means no date, bad format throws
    private LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) { return null; }
        return LocalDate.parse(text.trim());
    }

    // helper function: fill the barangay dropdown
    private void fillBarangays(JComboBox<BrgyItem> combo, boolean includeAll) {
        combo.removeAllItems();
        if (includeAll) combo.addItem(new BrgyItem(null, "All"));

        try (Connection con = DBconnection.getConnection()) {
            for (String[] b : WomanDAO.listBarangays(con))
                combo.addItem(new BrgyItem(b[0], b[1]));
        } catch (SQLException ex) {
            showDatabaseError(ex);
        }
    }

    // helper function: pick a barangay by its code
    private void selectBrgy(JComboBox<BrgyItem> combo, String code) {
        if (code == null) { return; }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (code.equals(combo.getItemAt(i).code)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    // helper function: show a database error
    private void showDatabaseError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(),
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
}