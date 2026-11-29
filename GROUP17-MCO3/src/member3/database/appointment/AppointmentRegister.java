package member3.database.appointment;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.*;
import java.util.List;
import member3.database.report.AppointmentPlanReport;

public class AppointmentRegister extends JFrame {
    private final AppointmentDAO dao = new AppointmentDAO();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Appointment", "Episode", "Woman No.", "Woman", "Facility No.", "Facility", "Booked", "Scheduled", "Service", "State", "Referral"}, 0){

        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextField[] filters = new JTextField[5];
    private final JComboBox<String> basis = new JComboBox<>(new String[]{"Scheduled", "Booking"});
    private final JComboBox<String> state = new JComboBox<>();
    private final JComboBox<AppointmentDAO.Option> service = new JComboBox<>();
    private final JTextField start = new JTextField();
    private final JTextField end = new JTextField();

    public AppointmentRegister() {
        setTitle("Appointment Management | Member 3");
        setSize(1250, 650);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        JPanel top = new JPanel(new GridLayout(0, 4, 5, 5));
        top.setBorder(BorderFactory.createTitledBorder("Search filters (blank = all)"));
        String[] names = {"Appointment No.", "Episode No.", "Woman No.", "Facility No.", "Referral No."};
        for (int i = 0; i < names.length; i++) {
            filters[i] = new JTextField();
            field(top, names[i], filters[i]);
        }
        state.addItem("All");
        for (String s : AppointmentDAO.STATES) state.addItem(s);
        service.addItem(new AppointmentDAO.Option(null, "All"));
        try {
            for (AppointmentDAO.Option o : AppointmentDAO.options("SELECT svc_code,CONCAT(svc_code,' - ',svc_name) FROM services ORDER BY svc_name")) service.addItem(o);
        } catch (Exception e) {
            error(e);
        }
        field(top, "Service", service);
        field(top, "State", state);
        field(top, "Date basis", basis);
        field(top, "From (YYYY-MM-DD)", start);
        field(top, "To (inclusive)", end);
        button(top, "Search", () -> load(true));
        button(top, "Clear", () -> {
            for (JTextField f : filters) f.setText("");
            start.setText("");
            end.setText("");
            state.setSelectedIndex(0);
            service.setSelectedIndex(0);
            basis.setSelectedIndex(0);
            load(false);
        });
        add(top, BorderLayout.NORTH);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        button(buttons, "Add Appointment", () -> form(null));
        button(buttons, "View Details", () -> view());
        button(buttons, "Edit / Record Outcome", () -> form(selected()));
        button(buttons, "Reschedule", () -> reschedule());
        button(buttons, "Delete Error", () -> remove());
        button(buttons, "Refresh", () -> load(false));
        button(buttons, "Report 3", () -> new AppointmentPlanReport());
        add(buttons, BorderLayout.SOUTH);
        load(false);
        setVisible(true);
    }

    private interface Action {

        void run() throws Exception;
    }

    private void button(JPanel panel, String name, Action a) {
        JButton b = new JButton(name);
        b.addActionListener((e) -> {
            try {
                a.run();
            } catch (Exception ex) {
                error(ex);
            }
        });
        panel.add(b);
    }

    static void field(JPanel p, String label, JComponent input) {
        p.add(new JLabel(label));
        p.add(input);
    }

    private void error(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Cannot complete action", JOptionPane.ERROR_MESSAGE);
    }

    private LocalDate date(JTextField f) {
        return f.getText().isBlank() ? null : LocalDate.parse(f.getText().trim());
    }

    private String code(JComboBox<AppointmentDAO.Option> c) {
        AppointmentDAO.Option o = (AppointmentDAO.Option)c.getSelectedItem();
        return o == null ? null : o.getCode();
    }

    private void load(boolean notify) {
        try {
            LocalDate a = date(start);
            LocalDate b = date(end);
            if (a != null && b != null && a.isAfter(b)) throw new IllegalArgumentException("Start date must not follow end date.");
            List<Object[]> rows = dao.search(filters[0].getText().trim(), filters[1].getText().trim(), filters[2].getText().trim(), filters[3].getText().trim(), code(service), filters[4].getText().trim(), state.getSelectedIndex() == 0 ? null : (String)state.getSelectedItem(), (String)basis.getSelectedItem(), a, b);
            model.setRowCount(0);
            for (Object[] row : rows) model.addRow(row);
            if (notify && rows.isEmpty()) JOptionPane.showMessageDialog(this, "No appointments match the filters.");
        } catch (Exception e) {
            error(e);
        }
    }

    private Appointment selected() throws Exception {
        int r = table.getSelectedRow();
        if (r < 0) throw new IllegalArgumentException("Select an exact appointment row first.");
        return dao.get(model.getValueAt(table.convertRowIndexToModel(r), 0).toString());
    }

    private void view() throws Exception {
        Appointment a = selected();
        StringBuilder text = new StringBuilder();
        for (Object[] row : AppointmentDAO.query("SELECT w.woman_no,CONCAT(w.lastname,', ',w.frstname),p.pregstat,f.facname,f.facstat,s.svc_name,r.refstat " +
            "FROM appointments a " +
            "JOIN pregnancies p ON p.preg_no=a.preg_no " +
            "JOIN women w ON w.woman_no=p.woman_no " +
            "JOIN facilities f ON f.fac_no=a.fac_no " +
            "JOIN services s ON s.svc_code=a.svc_code " +
            "LEFT " +
            "JOIN referrals r ON r.ref_no=a.ref_no " +
            "WHERE a.appt_no=?", a.getApptNo())) text.append(java.util.Arrays.toString(row));
        JOptionPane.showMessageDialog(this, "Appointment: " + a.getApptNo() + "\nEpisode: " + a.getPregNo() + "\nFacility: " + a.getFacNo() + "\nBooked: " + a.getBookedAt() + "\nScheduled: " + a.getSchedAt() + "\nService: " + a.getSvcCode() + "\nState: " + a.getState() + "\nReferral: " + a.getRefNo() + "\nRemarks: " + a.getRemarks() + "\nContext (woman, name, episode state, facility, facility state, service, referral state):\n" + text);
    }

    private JComboBox<AppointmentDAO.Option> choices(String sql, String current, boolean optional, Object... args) throws Exception {
        JComboBox<AppointmentDAO.Option> c = new JComboBox<AppointmentDAO.Option>();
        if (optional) c.addItem(new AppointmentDAO.Option(null, "None"));
        boolean found = false;
        for (AppointmentDAO.Option o : AppointmentDAO.options(sql, args)) {
            c.addItem(o);
            if (java.util.Objects.equals(o.getCode(), current)) {
                c.setSelectedItem(o);
                found = true;
            }
        }
        if (current != null && !found) {
            AppointmentDAO.Option o = new AppointmentDAO.Option(current, current + " (saved)");
            c.addItem(o);
            c.setSelectedItem(o);
        }
        return c;
    }

    private LocalDateTime time(JTextField f) {
        return LocalDateTime.parse(f.getText().trim().replace(' ', 'T'));
    }

    private String now() {
        return LocalDateTime.now(ZoneId.of("Asia/Manila")).withNano(0).toString().replace('T', ' ');
    }

    // Use the same form for new bookings and reviewed corrections.

    private void form(Appointment old) throws Exception {
        boolean add = old == null;
        boolean editable = add || "Scheduled".equals(old.getState());
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        JTextField id = new JTextField(add ? "" : old.getApptNo());
        id.setEditable(add);
        field(p, "Appointment reference", id);
        JComboBox<AppointmentDAO.Option> preg = choices("SELECT p.preg_no,CONCAT(p.preg_no,' | ',w.woman_no,' ',w.lastname,', ',w.frstname,' | ',p.pregstat) " +
            "FROM pregnancies p " +
            "JOIN women w ON w.woman_no=p.woman_no " +
            "WHERE p.pregstat='Monitoring' " +
            "ORDER BY p.preg_no", add ? null : old.getPregNo(), false);
        preg.setEnabled(add);
        field(p, "Episode", preg);
        JComboBox<AppointmentDAO.Option> fac = choices("SELECT fac_no,CONCAT(fac_no,' | ',facname,' | ',facstat) FROM facilities WHERE facstat='Active' ORDER BY facname", add ? null : old.getFacNo(), false);
        fac.setEnabled(editable);
        field(p, "Facility", fac);
        JComboBox<AppointmentDAO.Option> svc = choices("SELECT svc_code,CONCAT(svc_code,' | ',svc_name) FROM services WHERE active=1 ORDER BY svc_name", add ? null : old.getSvcCode(), false);
        svc.setEnabled(editable);
        field(p, "Service", svc);
        JComboBox<AppointmentDAO.Option> ref = new JComboBox<AppointmentDAO.Option>();
        Action refresh = () -> {
            ref.removeAllItems();
            ref.addItem(new AppointmentDAO.Option(null, "None"));
            boolean found = false;
            for (AppointmentDAO.Option o : AppointmentDAO.options("SELECT ref_no,CONCAT(ref_no,' | ',refstat,' | ',purpose) FROM referrals WHERE preg_no=? AND fac_no=? AND refstat<>'Cancelled' ORDER BY ref_no", code(preg), code(fac))) {
                ref.addItem(o);
                if (!add && o.getCode().equals(old.getRefNo())) {
                    ref.setSelectedItem(o);
                    found = true;
                }
            }
            if (!add && !found && old.getRefNo() != null && old.getPregNo().equals(code(preg)) && old.getFacNo().equals(code(fac))) {
                AppointmentDAO.Option o = new AppointmentDAO.Option(old.getRefNo(), old.getRefNo() + " (saved)");
                ref.addItem(o);
                ref.setSelectedItem(o);
            }
        };
        refresh.run();
        preg.addActionListener((e) -> {
            try {
                refresh.run();
            } catch (Exception ex) {
                error(ex);
            }
        });
        fac.addActionListener((e) -> {
            try {
                refresh.run();
            } catch (Exception ex) {
                error(ex);
            }
        });
        ref.setEnabled(editable);
        field(p, "Optional referral", ref);
        JTextField booked = new JTextField(add ? now() : old.getBookedAt().toString().replace('T', ' '));
        JTextField scheduled = new JTextField(add ? "" : old.getSchedAt().toString().replace('T', ' '));
        booked.setEditable(editable);
        scheduled.setEditable(editable);
        field(p, "Booked (YYYY-MM-DD HH:MM)", booked);
        field(p, "Scheduled (YYYY-MM-DD HH:MM)", scheduled);
        JComboBox<String> outcome = new JComboBox<>(add ? new String[]{"Scheduled"} : editable ? new String[]{"Scheduled", "Missed", "Cancelled"} : new String[]{old.getState()});
        field(p, "State (attendance: Member 4)", outcome);
        JTextField remarks = new JTextField(add || old.getRemarks() == null ? "" : old.getRemarks());
        field(p, "Remarks / confirmed outcome reason", remarks);
        JCheckBox confirmed = new JCheckBox("Confirmed actual arrangement or correction/outcome");
        p.add(confirmed);
        p.add(new JLabel("No automatic missed or attended status"));
        while (JOptionPane.showConfirmDialog(this, p, add ? "Add Appointment" : "Correct Saved Appointment", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                if (!confirmed.isSelected()) throw new IllegalArgumentException("Confirm the arrangement or reviewed correction/outcome.");
                Appointment a = new Appointment(id.getText().trim(), code(preg), code(fac), time(booked), time(scheduled), code(svc), code(ref), (String)outcome.getSelectedItem(), remarks.getText().isBlank() ? null : remarks.getText().trim());
                if (add) dao.create(a); else dao.correct(old, a);
                load(false);
                return;
            } catch (Exception e) {
                error(e);
            }
        }
    }

    private void reschedule() throws Exception {
        Appointment old = selected();
        JPanel p = new JPanel(new GridLayout(0, 2));
        JTextField id = new JTextField();
        JTextField book = new JTextField(now());
        JTextField sched = new JTextField();
        JTextField reason = new JTextField();
        field(p, "New reference", id);
        field(p, "Actual booking (YYYY-MM-DD HH:MM)", book);
        field(p, "New schedule (YYYY-MM-DD HH:MM)", sched);
        field(p, "Confirmed change reason", reason);
        if (JOptionPane.showConfirmDialog(this, p, "Reschedule: " + old.getApptNo(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            dao.reschedule(old, id.getText().trim(), time(book), time(sched), reason.getText().trim());
            load(false);
        }
    }

    private void remove() throws Exception {
        Appointment old = selected();
        if (JOptionPane.showConfirmDialog(this, "Confirm " + old.getApptNo() + " is an erroneous booking with no evidence or preservation need. Genuine plans must not be deleted.", "Verify erroneous booking", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            dao.delete(old);
            load(false);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(AppointmentRegister::new);
    }
}
