package member3.database.appointment;

import member2.database.DBconnection;
import java.sql.*;
import java.time.*;
import java.util.*;

public class AppointmentDAO {
    public static final String[] STATES = {"Scheduled", "Attended", "Missed", "Cancelled", "Rescheduled"};

    public static class Option {
        private final String code;
        private final String label;

        public Option(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public String getCode() {
            return code;
        }

        public String toString() {
            return label;
        }
    }

    public static List<Object[]> query(String sql, Object... args) throws SQLException {
        try (Connection c = DBconnection.getConnection();
        PreparedStatement p = prepare(c, sql, args);
            ResultSet r = p.executeQuery();) {
            List<Object[]> rows = new ArrayList<>();
            while (r.next()) {
                Object[] row = new Object[r.getMetaData().getColumnCount()];
                for (int i = 0; i < row.length; i++) row[i] = r.getObject(i + 1);
                rows.add(row);
            }
            return rows;
        }
    }

    static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
        return p;
    }

    static Object[] one(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = prepare(c, sql, args);
            ResultSet r = p.executeQuery();) {
            if (!r.next()) return null;
            Object[] a = new Object[r.getMetaData().getColumnCount()];
            for (int i = 0; i < a.length; i++) a[i] = r.getObject(i + 1);
            return a;
        }
    }

    static void write(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = prepare(c, sql, args);) {
            p.executeUpdate();
        }
    }

    public static List<Option> options(String sql, Object... args) throws SQLException {
        List<Option> list = new ArrayList<>();
        for (Object[] row : query(sql, args)) list.add(new Option(row[0].toString(), row[1].toString()));
        return list;
    }

    public List<Object[]> search(String appt, String preg, String woman, String facility, String service, String referral, String state, String basis, LocalDate start, LocalDate end) throws SQLException {
        String sql = "SELECT a.appt_no,a.preg_no,p.woman_no,CONCAT(w.lastname, ', ',w.frstname),f.fac_no,f.facname,a.bookedat,a.schedat,s.svc_name,a.apptstat,a.ref_no " +
            "FROM appointments a " +
            "JOIN pregnancies p ON p.preg_no=a.preg_no " +
            "JOIN women w ON w.woman_no=p.woman_no " +
            "JOIN facilities f ON f.fac_no=a.fac_no " +
            "JOIN services s ON s.svc_code=a.svc_code " +
            "WHERE 1=1";
        List<Object> args = new ArrayList<>();
        String[] fields = {"a.appt_no", "a.preg_no", "p.woman_no", "a.fac_no", "a.svc_code", "a.ref_no", "a.apptstat"};
        String[] values = {appt, preg, woman, facility, service, referral, state};
        for (int i = 0; i < fields.length; i++) if (values[i] != null && !values[i].isBlank()) {
            sql += " AND " + fields[i] + " = ?";
            args.add(values[i]);
        }
        String date = "Booking".equals(basis) ? "a.bookedat" : "a.schedat";
        if (start != null) {
            sql += " AND " + date + " >= ?";
            args.add(start.atStartOfDay());
        }
        if (end != null) {
            sql += " AND " + date + " < ?";
            args.add(end.plusDays(1).atStartOfDay());
        }
        return query(sql + " ORDER BY a.schedat,a.appt_no", args.toArray());
    }

    private Appointment read(Connection c, String id, boolean lock) throws SQLException {
        try (PreparedStatement p = prepare(c, "SELECT * FROM appointments WHERE appt_no=?" + (lock ? " FOR UPDATE" : ""), id);
            ResultSet r = p.executeQuery();) {
            if (!r.next()) throw new IllegalArgumentException("Appointment not found.");
            return new Appointment(r.getString("appt_no"), r.getString("preg_no"), r.getString("fac_no"), r.getObject("bookedat", LocalDateTime.class), r.getObject("schedat", LocalDateTime.class), r.getString("svc_code"), r.getString("ref_no"), r.getString("apptstat"), r.getString("remarks"));
        }
    }

    public Appointment get(String id) throws SQLException {
        try (Connection c = DBconnection.getConnection();) {
            return read(c, id, false);
        }
    }

    private interface Work {

        void run(Connection c) throws SQLException;
    }

    // Save related changes together or roll them back.

    private void transaction(Work work) throws SQLException {
        try (Connection c = DBconnection.getConnection();) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                work.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }

    // Check booking dates and the selected references.

    private void validate(Connection c, Appointment a, Appointment old) throws SQLException {
        require(a.getApptNo() != null && !a.getApptNo().isBlank() && a.getApptNo().length() <= 24, "Enter a reference of 1\u201324 characters.");
        require(a.getRemarks() == null || a.getRemarks().length() <= 500, "Remarks exceed 500 characters.");
        require(a.getBookedAt() != null && a.getSchedAt() != null && !a.getBookedAt().isAfter(a.getSchedAt()), "Booking cannot follow scheduled time.");
        require(!a.getBookedAt().isAfter(LocalDateTime.now(ZoneId.of("Asia/Manila"))), "Booking cannot be in the future.");
        Object[] p = one(c, "SELECT enrolldt,pregstat FROM pregnancies WHERE preg_no=? FOR UPDATE", a.getPregNo());
        require(p != null && "Monitoring".equals(p[1]), "Select a monitoring episode.");
        require(!a.getBookedAt().toLocalDate().isBefore(((java.sql.Date)p[0]).toLocalDate()), "Booking precedes enrolment.");
        Object[] f = one(c, "SELECT facstat FROM facilities WHERE fac_no=? FOR UPDATE", a.getFacNo());
        require(f != null, "Facility not found.");
        // Earlier bookings can keep their saved facility even if it is now inactive.
        if (old == null || !Objects.equals(old.getFacNo(), a.getFacNo())) {
            require("Active".equals(f[0]), "Select an active facility.");
        }
        Object[] s = one(c, "SELECT active FROM services WHERE svc_code=? FOR UPDATE", a.getSvcCode());
        require(s != null, "Service not found.");
        if (old == null || !Objects.equals(old.getSvcCode(), a.getSvcCode())) {
            require(Boolean.TRUE.equals(s[0]) || "1".equals(String.valueOf(s[0])), "Select an active service.");
        }
        if (a.getRefNo() != null) {
            Object[] r = one(c, "SELECT preg_no,fac_no,refdate,refstat FROM referrals WHERE ref_no=? FOR UPDATE", a.getRefNo());
            require(r != null && a.getPregNo().equals(r[0]) && a.getFacNo().equals(r[1]) && !"Cancelled".equals(r[3]), "Referral must match episode and facility and not be cancelled.");
            require(!a.getBookedAt().toLocalDate().isBefore(((java.sql.Date)r[2]).toLocalDate()), "Booking precedes referral issuance.");
        }
    }

    private void insert(Connection c, Appointment a) throws SQLException {
        validate(c, a, null);
        write(c, "INSERT INTO appointments(appt_no,preg_no,fac_no,bookedat,schedat,svc_code,ref_no,apptstat,remarks) VALUES(?,?,?,?,?,?,?,'Scheduled',?)", a.getApptNo(), a.getPregNo(), a.getFacNo(), a.getBookedAt(), a.getSchedAt(), a.getSvcCode(), a.getRefNo(), a.getRemarks());
        sync(c, a.getRefNo());
    }

    // Keep the referral state consistent with its plans and attendance.

    private void sync(Connection c, String ref) throws SQLException {
        if (ref == null) return;
        Object[] r = one(c, "SELECT refstat FROM referrals WHERE ref_no=? FOR UPDATE", ref);
        if (r == null || "Cancelled".equals(r[0])) return;
        Object[] counts = one(c, "SELECT COUNT(*),COUNT(s.cont_no) " +
            "FROM appointments a " +
            "LEFT " +
            "JOIN service_attendance s ON s.appt_no=a.appt_no " +
            "WHERE a.ref_no=? AND a.apptstat<>'Cancelled'", ref);
        long plans = ((Number)counts[0]).longValue();
        long attended = ((Number)counts[1]).longValue();
        write(c, "UPDATE referrals SET refstat=? WHERE ref_no=?", attended > 0 ? "Received" : plans > 0 ? "Arranged" : "Issued", ref);
    }

    // Reject a save if another user changed the record.

    private void unchanged(Connection c, Appointment old) throws SQLException {
        require(old.sameValues(read(c, old.getApptNo(), true)), "Record changed. Refresh and reopen it.");
    }

    private void noEvidence(Connection c, Appointment old) throws SQLException {
        require(!"Attended".equals(old.getState()) && one(c, "SELECT cont_no FROM service_attendance WHERE appt_no=? FOR UPDATE", old.getApptNo()) == null, "Attendance is managed by Member 4.");
    }

    public void create(Appointment a) throws SQLException {
        transaction((c) -> insert(c, a));
    }

    public void correct(Appointment old, Appointment a) throws SQLException {
        transaction((c) -> {
            unchanged(c, old);
            require(old.getApptNo().equals(a.getApptNo()) && old.getPregNo().equals(a.getPregNo()), "Identity and episode cannot change.");
            require(a.getRemarks() == null || a.getRemarks().length() <= 500, "Remarks exceed 500 characters.");
            if (!"Scheduled".equals(old.getState())) {
                require(old.getState().equals(a.getState()) && old.getFacNo().equals(a.getFacNo()) && old.getBookedAt().equals(a.getBookedAt()) && old.getSchedAt().equals(a.getSchedAt()) && old.getSvcCode().equals(a.getSvcCode()) && Objects.equals(old.getRefNo(), a.getRefNo()), "Historical plans allow remarks-only corrections.");
                require(!"Rescheduled".equals(old.getState()) || Objects.equals(old.getRemarks(), a.getRemarks()), "Preserve replacement link.");
                write(c, "UPDATE appointments SET remarks=? WHERE appt_no=?", a.getRemarks(), a.getApptNo());
                return;
            }
            noEvidence(c, old);
            validate(c, a, old);
            require(Arrays.asList("Scheduled", "Missed", "Cancelled").contains(a.getState()), "Use reschedule or Member 4 attendance workflow.");
            if (!"Scheduled".equals(a.getState())) {
                require(a.getRemarks() != null && !a.getRemarks().isBlank(), "Record the confirmed outcome reason.");
                require(old.getFacNo().equals(a.getFacNo()) && old.getSvcCode().equals(a.getSvcCode()) && Objects.equals(old.getRefNo(), a.getRefNo()) && old.getBookedAt().equals(a.getBookedAt()) && old.getSchedAt().equals(a.getSchedAt()), "Record outcome separately from corrections.");
            }
            if ("Missed".equals(a.getState())) require(!a.getSchedAt().isAfter(LocalDateTime.now(ZoneId.of("Asia/Manila"))), "Future appointment cannot be missed.");
            write(c, "UPDATE appointments SET fac_no=?,bookedat=?,schedat=?,svc_code=?,ref_no=?,apptstat=?,remarks=? WHERE appt_no=?", a.getFacNo(), a.getBookedAt(), a.getSchedAt(), a.getSvcCode(), a.getRefNo(), a.getState(), a.getRemarks(), a.getApptNo());
            sync(c, old.getRefNo());
            sync(c, a.getRefNo());
        });
    }

    private String append(String old, String addition) {
        String result = (old == null || old.isBlank() ? "" : old + " | ") + addition;
        require(result.length() <= 500, "Not enough space for history in remarks.");
        return result;
    }

    // Keep the original booking and create a replacement.

    public void reschedule(Appointment old, String id, LocalDateTime booked, LocalDateTime scheduled, String reason) throws SQLException {
        transaction((c) -> {
            unchanged(c, old);
            noEvidence(c, old);
            require("Scheduled".equals(old.getState()), "Only scheduled plans can be rescheduled.");
            require(!reason.isBlank(), "Enter rescheduling reason.");
            require(!booked.isBefore(old.getBookedAt()), "Replacement booking precedes original booking.");
            Appointment next = new Appointment(id, old.getPregNo(), old.getFacNo(), booked, scheduled, old.getSvcCode(), old.getRefNo(), "Scheduled", append(null, "Replaces " + old.getApptNo() + ": " + reason));
            insert(c, next);
            write(c, "UPDATE appointments SET apptstat='Rescheduled',remarks=? WHERE appt_no=?", append(old.getRemarks(), "Replaced by " + id + ": " + reason), old.getApptNo());
            sync(c, old.getRefNo());
        });
    }

    public void delete(Appointment old) throws SQLException {
        transaction((c) -> {
            unchanged(c, old);
            noEvidence(c, old);
            require("Scheduled".equals(old.getState()) && (old.getRemarks() == null || old.getRemarks().isBlank()), "Only erroneous scheduled bookings without preserved remarks may be deleted.");
            require(one(c, "SELECT appt_no FROM appointments WHERE apptstat='Rescheduled' AND LOCATE(?,remarks)>0 LIMIT 1 FOR UPDATE", "Replaced by " + old.getApptNo() + ":") == null, "Replacement plans must be retained.");
            write(c, "DELETE FROM appointments WHERE appt_no=?", old.getApptNo());
            sync(c, old.getRefNo());
        });
    }
}
