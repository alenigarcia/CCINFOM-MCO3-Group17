package member4.database.contact;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

// database methods for the contacts module (member 4)
// methods that save something return null if it worked, or an error message (then nothing was saved)
public class ContactDAO {

    public static final List<String> KINDS = List.of("HomeVisit", "Phone", "ServiceAttendance");
    public static final List<String> CALL_OUTCOMES = List.of("Reached", "NoAnswer", "Unavailable");

    // same time zone as member 3, so "now" doesn't depend on the computer's time zone setting
    public static final ZoneId MANILA = ZoneId.of("Asia/Manila");

    public static LocalDateTime manilaNow() {
        return LocalDateTime.now(MANILA);
    }

    public static LocalDate manilaToday() {
        return LocalDate.now(MANILA);
    }

    // STRICT so a wrong date like 2025-02-30 gets rejected instead of turning into 2025-02-28
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME_FORMAT_SEC =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    // blank text is saved as null
    static String clean(String s) {
        return isBlank(s) ? null : s.trim();
    }

    // helper function: reads a time like 2025-01-31 14:30 (seconds are optional)
    // blank means no value, a wrong format throws DateTimeParseException
    public static LocalDateTime parseDateTime(String text) {
        if (isBlank(text)) return null;
        String t = text.trim();
        if (t.length() > 16) return LocalDateTime.parse(t, TIME_FORMAT_SEC);
        return LocalDateTime.parse(t, TIME_FORMAT);
    }

    // helper function: shows a time like 2025-01-31 14:30 (seconds only if they're not zero)
    public static String formatTime(LocalDateTime t) {
        if (t == null) return "";
        if (t.getSecond() != 0) return t.format(TIME_FORMAT_SEC);
        return t.format(TIME_FORMAT);
    }

    private static LocalDateTime toLocal(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    // helper function: value for a LIKE search, % and _ are escaped so they are searched as normal text
    static String likeValue(String s) {
        String t = s.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + t + "%";
    }

    // helper function: adds a note at the end of the remarks (max 500 characters).
    // if it doesn't fit this returns null and the save is refused. old text is never cut,
    // because old notes like "Replaced by ..." are the only record of some changes (same as member 3's append)
    static String addRemark(String old, String note) {
        String text = isBlank(old) ? note : old + " | " + note;
        if (text.length() > 500) return null;
        return text;
    }

    // error message when a note doesn't fit in the remarks
    private static String remarksFull(String what, String ref, String screen) {
        return "The remarks of " + what + " " + ref + " are full (max 500 characters), so the note for this "
                + "change doesn't fit. Shorten them in the " + screen + " screen first (keep any \"Replaced by\" note), "
                + "then try again.";
    }

    // episode details that the contact screens need
    public static class EpisodeInfo {
        public String pregNo, womanNo, lastName, firstName, address, brgyCode, brgyName, pregStat, leadWrk;
        public LocalDate enrollDt, closeDt;

        public String womanName() {
            return lastName + ", " + firstName;
        }

        public boolean isMonitoring() {
            return "Monitoring".equals(pregStat);
        }

        // text shown in the episode dropdown
        @Override
        public String toString() {
            String text = pregNo + " | " + womanNo + " " + womanName() + " | enrolled " + enrollDt
                    + " in " + brgyCode + " " + brgyName + " | " + pregStat;
            if (closeDt != null) text += " since " + closeDt;
            return text;
        }
    }

    // appointment details, plus its referral and attendance record if it has one
    static class ApptInfo {
        String apptNo, pregNo, facNo, facName, svcName, apptStat, remarks;
        String refNo, refStat, refPreg, refFac;
        String evidenceContNo;   // contact that already uses this appointment as attendance
        LocalDateTime bookedAt, schedAt;
    }

    // ---------- episodes and dropdowns ----------

    private static final String EPISODE_QUERY =
            "SELECT p.preg_no, p.woman_no, w.lastname, w.frstname, w.address, p.enrolldt, p.brgycode, " +
            "b.brgyname, p.pregstat, p.closedt, p.leadwrk " +
            "FROM pregnancies p " +
            "JOIN women w ON w.woman_no = p.woman_no " +
            "JOIN barangay b ON b.brgycode = p.brgycode ";

    private static EpisodeInfo readEpisode(ResultSet rs) throws SQLException {
        EpisodeInfo ep = new EpisodeInfo();
        ep.pregNo = rs.getString("preg_no");
        ep.womanNo = rs.getString("woman_no");
        ep.lastName = rs.getString("lastname");
        ep.firstName = rs.getString("frstname");
        ep.address = rs.getString("address");
        ep.enrollDt = rs.getDate("enrolldt").toLocalDate();
        ep.brgyCode = rs.getString("brgycode");
        ep.brgyName = rs.getString("brgyname");
        ep.pregStat = rs.getString("pregstat");
        Date closed = rs.getDate("closedt");
        ep.closeDt = (closed == null) ? null : closed.toLocalDate();
        ep.leadWrk = rs.getString("leadwrk");
        return ep;
    }

    public static EpisodeInfo getEpisode(Connection con, String pregNo) throws SQLException {
        String query = EPISODE_QUERY + "WHERE p.preg_no = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, pregNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return readEpisode(rs);
            }
        }
    }

    // finds episodes by episode ref, woman ref, or the woman's family/given name
    public static List<EpisodeInfo> findEpisodes(Connection con, String text) throws SQLException {
        List<EpisodeInfo> list = new ArrayList<>();
        String query = EPISODE_QUERY +
                "WHERE p.preg_no LIKE ? OR p.woman_no LIKE ? OR w.lastname LIKE ? OR w.frstname LIKE ? " +
                "ORDER BY w.lastname, w.frstname, p.enrolldt DESC, p.preg_no";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            String value = likeValue(text == null ? "" : text);
            for (int i = 1; i <= 4; i++) ps.setString(i, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(readEpisode(rs));
            }
        }
        return list;
    }

    public static List<String[]> listBarangays(Connection con) throws SQLException {
        List<String[]> list = new ArrayList<>();
        String query = "SELECT brgycode, brgyname FROM barangay ORDER BY brgycode";
        try (PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new String[]{rs.getString("brgycode"), rs.getString("brgyname")});
        }
        return list;
    }

    // suggests the next contact ref like CN-2026-001431 (the user can still type another one)
    public static String nextContactRef(Connection con, LocalDate today) throws SQLException {
        int highest = 0;
        String query = "SELECT cont_no FROM contacts WHERE cont_no LIKE 'CN-%'";
        try (PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String ref = rs.getString("cont_no");
                String number = ref.substring(ref.lastIndexOf('-') + 1);
                try {
                    highest = Math.max(highest, Integer.parseInt(number));
                } catch (NumberFormatException ex) {
                    // not a numbered ref, skip it
                }
            }
        }
        return String.format("CN-%d-%06d", today.getYear(), highest + 1);
    }

    // ---------- appointments ----------

    private static final String APPT_QUERY =
            "SELECT a.appt_no, a.preg_no, a.fac_no, f.facname, a.bookedat, a.schedat, s.svc_name, " +
            "a.apptstat, a.remarks, a.ref_no, r.refstat, r.preg_no AS ref_preg, r.fac_no AS ref_fac, " +
            "sa.cont_no AS evidence " +
            "FROM appointments a " +
            "JOIN facilities f ON f.fac_no = a.fac_no " +
            "JOIN services s ON s.svc_code = a.svc_code " +
            "LEFT JOIN referrals r ON r.ref_no = a.ref_no " +
            "LEFT JOIN service_attendance sa ON sa.appt_no = a.appt_no ";

    private static ApptInfo readAppt(ResultSet rs) throws SQLException {
        ApptInfo a = new ApptInfo();
        a.apptNo = rs.getString("appt_no");
        a.pregNo = rs.getString("preg_no");
        a.facNo = rs.getString("fac_no");
        a.facName = rs.getString("facname");
        a.bookedAt = toLocal(rs.getTimestamp("bookedat"));
        a.schedAt = toLocal(rs.getTimestamp("schedat"));
        a.svcName = rs.getString("svc_name");
        a.apptStat = rs.getString("apptstat");
        a.remarks = rs.getString("remarks");
        a.refNo = rs.getString("ref_no");
        a.refStat = rs.getString("refstat");
        a.refPreg = rs.getString("ref_preg");
        a.refFac = rs.getString("ref_fac");
        a.evidenceContNo = rs.getString("evidence");
        return a;
    }

    static ApptInfo getAppointment(Connection con, String apptNo) throws SQLException {
        String query = APPT_QUERY + "WHERE a.appt_no = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, apptNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return readAppt(rs);
            }
        }
    }

    // locks the appointment row and its referral row until commit/rollback
    // so two people can't accept attendance for the same appointment at the same time
    private static void lockAppointment(Connection con, String apptNo) throws SQLException {
        String query = "SELECT appt_no FROM appointments WHERE appt_no = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, apptNo);
            ps.executeQuery().close();
        }
        query = "SELECT r.ref_no FROM referrals r JOIN appointments a ON a.ref_no = r.ref_no " +
                "WHERE a.appt_no = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, apptNo);
            ps.executeQuery().close();
        }
    }

    // appointments of this episode that can still get an attendance record:
    // Scheduled or Missed (a wrong Missed can be fixed) and no attendance record yet.
    // when correcting, the appointment that keepContNo already has is included too.
    // each row = { appt_no, text for the dropdown }
    public static List<String[]> listAttendableAppointments(Connection con, String pregNo, String keepContNo)
            throws SQLException {
        List<String[]> list = new ArrayList<>();
        String query = APPT_QUERY +
                "WHERE a.preg_no = ? AND a.apptstat IN ('Scheduled', 'Missed', 'Attended') " +
                "AND (sa.cont_no IS NULL OR sa.cont_no = ?) " +
                "ORDER BY a.schedat, a.appt_no";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, pregNo);
            ps.setString(2, keepContNo == null ? "" : keepContNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApptInfo a = readAppt(rs);
                    String text = a.apptNo + " | " + a.facName + " | " + a.svcName
                            + " | sched " + formatTime(a.schedAt) + " | booked " + formatTime(a.bookedAt)
                            + " | " + a.apptStat;
                    if (a.refNo != null) text += " | referral " + a.refNo + " (" + a.refStat + ")";
                    list.add(new String[]{a.apptNo, text});
                }
            }
        }
        return list;
    }

    // ---------- search ----------

    // basis is "Actual" (contdt) or "Recording" (recorddt). from and to are inclusive days, both optional
    public static List<String[]> searchContacts(Connection con, String contNo, String pregNo, String woman,
                                                String brgyCode, String kind, String worker, String basis,
                                                LocalDate from, LocalDate to, String apptNo) throws SQLException {
        if (from != null && to != null && to.isBefore(from))
            throw new IllegalArgumentException("The From date can't be after the To date.");

        String timeColumn = "Recording".equals(basis) ? "c.recorddt" : "c.contdt";
        List<Object> params = new ArrayList<>();   // values for the ? in order

        String query = "SELECT c.cont_no, c.preg_no, w.woman_no, w.lastname, w.frstname, c.contdt, c.recorddt, " +
                "c.contype, c.worker, hv.visitadr, hv.accessnt, pc.contto, pc.callout, " +
                "sa.appt_no, sa.provider, sa.attendrf " +
                "FROM contacts c " +
                "JOIN pregnancies p ON p.preg_no = c.preg_no " +
                "JOIN women w ON w.woman_no = p.woman_no " +
                "LEFT JOIN home_visit hv ON hv.cont_no = c.cont_no " +
                "LEFT JOIN phone_contact pc ON pc.cont_no = c.cont_no " +
                "LEFT JOIN service_attendance sa ON sa.cont_no = c.cont_no " +
                "WHERE 1 = 1 ";

        // add each filter that was filled in
        if (!isBlank(contNo)) {
            query += "AND c.cont_no LIKE ? ";
            params.add(likeValue(contNo));
        }
        if (!isBlank(pregNo)) {
            query += "AND c.preg_no LIKE ? ";
            params.add(likeValue(pregNo));
        }
        if (!isBlank(woman)) {
            query += "AND (w.woman_no LIKE ? OR w.lastname LIKE ? OR w.frstname LIKE ?) ";
            params.add(likeValue(woman));
            params.add(likeValue(woman));
            params.add(likeValue(woman));
        }
        if (!isBlank(brgyCode)) {
            query += "AND p.brgycode = ? ";   // enrolment barangay of the episode, not where she lives now
            params.add(brgyCode);
        }
        if (!isBlank(kind)) {
            query += "AND c.contype = ? ";
            params.add(kind);
        }
        if (!isBlank(worker)) {
            query += "AND c.worker LIKE ? ";
            params.add(likeValue(worker));
        }
        if (from != null) {
            query += "AND " + timeColumn + " >= ? ";
            params.add(Timestamp.valueOf(from.atStartOfDay()));
        }
        if (to != null) {
            // inclusive end date = before midnight of the next day
            query += "AND " + timeColumn + " < ? ";
            params.add(Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        }
        if (!isBlank(apptNo)) {
            query += "AND sa.appt_no LIKE ? ";
            params.add(likeValue(apptNo));
        }
        query += "ORDER BY c.contdt DESC, c.cont_no";

        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(query)) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString("contype");
                    rows.add(new String[]{
                            rs.getString("cont_no"),
                            rs.getString("preg_no"),
                            rs.getString("woman_no") + " " + rs.getString("lastname") + ", " + rs.getString("frstname"),
                            formatTime(toLocal(rs.getTimestamp("contdt"))),
                            formatTime(toLocal(rs.getTimestamp("recorddt"))),
                            type,
                            rs.getString("worker"),
                            describe(type, rs.getString("visitadr"), rs.getString("accessnt"),
                                    rs.getString("contto"), rs.getString("callout"),
                                    rs.getString("appt_no"), rs.getString("provider"), rs.getString("attendrf"))
                    });
                }
            }
        }
        return rows;
    }

    // the last column of the list, depends on the kind
    static String describe(String type, String visitAdr, String accessNt, String contTo, String callOut,
                           String apptNo, String provider, String attendRf) {
        if (type.equals("HomeVisit")) {
            if (visitAdr == null) return "(home visit details missing, please check)";
            String text = "Visited: " + visitAdr;
            if (!isBlank(accessNt)) text += " | Access: " + accessNt;
            return text;
        }
        if (type.equals("Phone")) {
            if (contTo == null) return "(call details missing, please check)";
            return "Call to: " + contTo + " | Outcome: " + callOut + phoneMeaning(callOut);
        }
        if (apptNo == null) return "(attendance details missing, please check)";
        return "Appt: " + apptNo + " | Provider: " + provider + " | Evidence: " + attendRf;
    }

    // an unanswered call is only an attempt, and even a reached call is not a service
    static String phoneMeaning(String callOut) {
        if ("Reached".equals(callOut)) return " (call only, not a service)";
        return " (attempt only, not reached)";
    }

    // ---------- read ----------

    public static Contact getContact(Connection con, String contNo) throws SQLException {
        return getContact(con, contNo, false);
    }

    // lock = true adds FOR UPDATE so nobody else can change the rows until we commit
    private static Contact getContact(Connection con, String contNo, boolean lock) throws SQLException {
        String forUpdate = lock ? " FOR UPDATE" : "";
        Contact c;

        String query = "SELECT cont_no, preg_no, contdt, recorddt, contype, worker, notes " +
                "FROM contacts WHERE cont_no = ?" + forUpdate;
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, contNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                c = new Contact(rs.getString("cont_no"), rs.getString("preg_no"),
                        toLocal(rs.getTimestamp("contdt")), toLocal(rs.getTimestamp("recorddt")),
                        rs.getString("contype"), rs.getString("worker"), rs.getString("notes"));
            }
        }

        query = "SELECT visitadr, accessnt FROM home_visit WHERE cont_no = ?" + forUpdate;
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, contNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) c.setHomeVisit(rs.getString("visitadr"), rs.getString("accessnt"));
            }
        }

        query = "SELECT contto, callout FROM phone_contact WHERE cont_no = ?" + forUpdate;
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, contNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) c.setPhone(rs.getString("contto"), rs.getString("callout"));
            }
        }

        query = "SELECT appt_no, provider, attendrf FROM service_attendance WHERE cont_no = ?" + forUpdate;
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, contNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) c.setAttendance(rs.getString("appt_no"), rs.getString("provider"), rs.getString("attendrf"));
            }
        }
        return c;
    }

    // all the saved details of one contact, for the View Details window
    public static String detailsText(Connection con, String contNo) throws SQLException {
        Contact c = getContact(con, contNo);
        if (c == null) return null;
        EpisodeInfo ep = getEpisode(con, c.getPregNo());

        StringBuilder sb = new StringBuilder();
        sb.append("Contact:          ").append(c.getContNo()).append("\n");
        sb.append("Episode:          ").append(c.getPregNo());
        if (ep != null) {
            sb.append(" (").append(ep.pregStat);
            if (ep.closeDt != null) sb.append(" ").append(ep.closeDt);
            sb.append(")\n");
            sb.append("Woman:            ").append(ep.womanNo).append(" ").append(ep.womanName()).append("\n");
            sb.append("Enrolment brgy:   ").append(ep.brgyCode).append(" ").append(ep.brgyName).append("\n");
        } else {
            sb.append("\n");
        }
        sb.append("Actual time:      ").append(formatTime(c.getContDt())).append("\n");
        sb.append("Recorded:         ").append(formatTime(c.getRecordDt()));
        if (c.getRecordDt().toLocalDate().isAfter(c.getContDt().toLocalDate())) sb.append("  (late entry)");
        sb.append("\n");
        sb.append("Kind:             ").append(c.getConType()).append("\n");
        sb.append("Worker:           ").append(c.getWorker()).append("  (name only)\n");
        sb.append("Notes:            ").append(isBlank(c.getNotes()) ? "none" : c.getNotes()).append("\n");

        if (c.isHomeVisit()) {
            sb.append("Visited address:  ").append(orNone(c.getVisitAdr())).append("\n");
            sb.append("Access note:      ").append(isBlank(c.getAccessNt()) ? "none" : c.getAccessNt()).append("\n");
            sb.append("Note: a home visit is coordination work, not a prenatal service.\n");
        } else if (c.isPhone()) {
            sb.append("Called:           ").append(orNone(c.getContTo())).append("\n");
            sb.append("Call outcome:     ").append(orNone(c.getCallOut()));
            if (c.getCallOut() != null) sb.append(phoneMeaning(c.getCallOut()));
            sb.append("\n");
        } else if (c.isAttendance()) {
            sb.append("Appointment:      ").append(orNone(c.getApptNo())).append("\n");
            sb.append("Provider:         ").append(orNone(c.getProvider())).append("  (name only, not a license check)\n");
            sb.append("Evidence ref:     ").append(orNone(c.getAttendRf())).append("\n");
            if (c.getApptNo() != null) {
                ApptInfo a = getAppointment(con, c.getApptNo());
                if (a != null) {
                    sb.append("  Facility:       ").append(a.facNo).append(" ").append(a.facName).append("\n");
                    sb.append("  Service:        ").append(a.svcName).append("\n");
                    sb.append("  Booked / sched: ").append(formatTime(a.bookedAt)).append(" / ")
                            .append(formatTime(a.schedAt)).append("\n");
                    sb.append("  Appt state:     ").append(a.apptStat).append("\n");
                    if (a.refNo != null)
                        sb.append("  Referral:       ").append(a.refNo).append(" (").append(a.refStat).append(")\n");
                }
            }
            sb.append("Note: this only records accepted attendance evidence, not clinical results.\n");
        }

        boolean missing = (c.isHomeVisit() && c.getVisitAdr() == null)
                || (c.isPhone() && c.getContTo() == null)
                || (c.isAttendance() && c.getApptNo() == null);
        if (missing) sb.append("WARNING: the details for this kind are missing, please check this record.\n");
        return sb.toString();
    }

    private static String orNone(String s) {
        return s == null ? "(not recorded)" : s;
    }

    // ---------- checks before saving ----------

    // checks the fields, returns an error message or null if everything is ok
    static String validateFields(Contact c, EpisodeInfo ep, LocalDateTime now) {
        if (isBlank(c.getContNo())) return "Contact ref is required.";
        if (c.getContNo().trim().length() > 24) return "Contact ref is too long (max 24 characters).";
        if (ep == null) return "Please select an existing episode.";
        if (!KINDS.contains(c.getConType())) return "Please choose the activity kind.";
        if (c.getContDt() == null) return "Actual time is required (YYYY-MM-DD HH:MM).";
        if (c.getRecordDt() == null) return "Recording time is required (YYYY-MM-DD HH:MM).";

        // time rules
        if (c.getContDt().isAfter(now))
            return "Actual time can't be in the future. Future plans are appointments, not contacts.";
        if (c.getRecordDt().isAfter(now)) return "Recording time can't be in the future.";
        if (c.getRecordDt().isBefore(c.getContDt())) return "Recording time can't be earlier than the actual time.";
        if (c.getContDt().toLocalDate().isBefore(ep.enrollDt))
            return "Actual time can't be before the episode's enrolment date (" + ep.enrollDt + ").";
        if (ep.closeDt != null && c.getContDt().toLocalDate().isAfter(ep.closeDt))
            return "This episode is " + ep.pregStat + " since " + ep.closeDt
                    + ", so an activity after that date can't be added to it.";

        if (isBlank(c.getWorker())) return "Worker is required.";
        if (c.getWorker().trim().length() > 120) return "Worker name is too long (max 120 characters).";
        if (c.getNotes() != null && c.getNotes().trim().length() > 600) return "Notes are too long (max 600 characters).";

        // each kind can only have its own details
        boolean hasHome = !isBlank(c.getVisitAdr()) || !isBlank(c.getAccessNt());
        boolean hasPhone = !isBlank(c.getContTo()) || !isBlank(c.getCallOut());
        boolean hasAttend = !isBlank(c.getApptNo()) || !isBlank(c.getProvider()) || !isBlank(c.getAttendRf());

        if (c.isHomeVisit()) {
            if (hasPhone || hasAttend) return "A home visit can't have phone or attendance details.";
            if (isBlank(c.getVisitAdr())) return "Visited address is required for a home visit.";
            if (c.getVisitAdr().trim().length() > 200) return "Visited address is too long (max 200 characters).";
            if (c.getAccessNt() != null && c.getAccessNt().trim().length() > 500)
                return "Access note is too long (max 500 characters).";
        } else if (c.isPhone()) {
            if (hasHome || hasAttend) return "A phone contact can't have home visit or attendance details.";
            if (isBlank(c.getContTo())) return "Who was called is required, even if no one answered.";
            if (c.getContTo().trim().length() > 120) return "Name of who was called is too long (max 120 characters).";
            if (!CALL_OUTCOMES.contains(c.getCallOut())) return "Please choose the call outcome.";
        } else {
            if (hasHome || hasPhone) return "An attendance record can't have home visit or phone details.";
            if (isBlank(c.getApptNo())) return "Please select the appointment that was attended.";
            if (isBlank(c.getProvider())) return "Provider is required.";
            if (c.getProvider().trim().length() > 120) return "Provider is too long (max 120 characters).";
            if (isBlank(c.getAttendRf())) return "Attendance evidence ref is required.";
            if (c.getAttendRf().trim().length() > 60) return "Evidence ref is too long (max 60 characters).";
        }
        return null;
    }

    // attendance checks using the locked appointment, returns an error message or null
    static String validateAttendance(Contact c, EpisodeInfo ep, ApptInfo a, boolean reviewed) {
        if (a == null) return "Appointment " + c.getApptNo() + " doesn't exist.";
        if (!a.pregNo.equals(c.getPregNo()))
            return "Appointment " + a.apptNo + " belongs to episode " + a.pregNo + ", not " + c.getPregNo() + ".";

        // only one attendance record per appointment
        boolean ownLink = c.getContNo().equals(a.evidenceContNo);
        if (a.evidenceContNo != null && !ownLink)
            return "Appointment " + a.apptNo + " already has an attendance record (" + a.evidenceContNo
                    + "). Duplicate attendance is not allowed.";
        if (!ownLink && !(a.apptStat.equals("Scheduled") || a.apptStat.equals("Missed") || a.apptStat.equals("Attended")))
            return "Appointment " + a.apptNo + " is " + a.apptStat
                    + ", so it can't be marked attended. Use the replacement booking instead.";
        if (c.getContDt().isBefore(a.bookedAt))
            return "Attendance can't be before the booking time (" + formatTime(a.bookedAt) + ").";

        // the referral has to match the appointment
        if (a.refNo != null) {
            if (a.refStat == null) return "Referral " + a.refNo + " of this appointment was not found.";
            if (!a.refPreg.equals(a.pregNo) || !a.refFac.equals(a.facNo))
                return "Referral " + a.refNo + " is for a different episode or facility than the appointment. "
                        + "Fix the appointment's referral first.";
            if (a.refStat.equals("Cancelled"))
                return "Referral " + a.refNo + " is Cancelled, so attendance can't be accepted for it.";
        }

        // late attendance for a closed/transferred episode needs a review first
        if (!ep.isMonitoring() && !reviewed)
            return "Episode " + ep.pregNo + " is " + ep.pregStat + ". Attendance for a " + ep.pregStat
                    + " episode needs supervisor review (tick the review box).";
        return null;
    }

    // ---------- saving helpers ----------

    // read committed so the rows we lock with FOR UPDATE are read with their latest saved values
    private static void startTransaction(Connection con) throws SQLException {
        con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        con.setAutoCommit(false);
    }

    private static void endTransaction(Connection con) throws SQLException {
        con.setAutoCommit(true);
    }

    private static boolean contactExists(Connection con, String contNo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM contacts WHERE cont_no = ?")) {
            ps.setString(1, contNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // inserts the row for the contact's kind
    private static void insertDetails(Connection con, Contact c) throws SQLException {
        if (c.isHomeVisit()) {
            String query = "INSERT INTO home_visit (cont_no, visitadr, accessnt) VALUES (?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, c.getContNo().trim());
                ps.setString(2, c.getVisitAdr().trim());
                ps.setString(3, clean(c.getAccessNt()));
                ps.executeUpdate();
            }
        } else if (c.isPhone()) {
            String query = "INSERT INTO phone_contact (cont_no, contto, callout) VALUES (?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, c.getContNo().trim());
                ps.setString(2, c.getContTo().trim());
                ps.setString(3, c.getCallOut());
                ps.executeUpdate();
            }
        } else {
            String query = "INSERT INTO service_attendance (cont_no, appt_no, provider, attendrf) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, c.getContNo().trim());
                ps.setString(2, c.getApptNo().trim());
                ps.setString(3, c.getProvider().trim());
                ps.setString(4, c.getAttendRf().trim());
                ps.executeUpdate();
            }
        }
    }

    // table name for each kind
    private static String detailTable(Contact c) {
        if (c.isHomeVisit()) return "home_visit";
        if (c.isPhone()) return "phone_contact";
        return "service_attendance";
    }

    // replaces the details row of the contact's own kind (also fixes a missing row)
    private static void replaceDetails(Connection con, Contact c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + detailTable(c) + " WHERE cont_no = ?")) {
            ps.setString(1, c.getContNo());
            ps.executeUpdate();
        }
        insertDetails(con, c);
    }

    // attendance accepted: appointment becomes Attended, an Issued/Arranged referral becomes Received.
    // returns an error message (then the caller rolls back) or null if ok
    private static String markAttended(Connection con, ApptInfo a, String contNo) throws SQLException {
        if (a.apptStat.equals("Missed")) {
            // changing a recorded Missed outcome gets a note (a normal Scheduled one doesn't need it,
            // the service_attendance row already links the contact to the appointment)
            String remarks = addRemark(a.remarks, "Attended (contact " + contNo + "), earlier Missed label corrected");
            if (remarks == null) return remarksFull("appointment", a.apptNo, "Appointments");
            String query = "UPDATE appointments SET apptstat = 'Attended', remarks = ? WHERE appt_no = ?";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, remarks);
                ps.setString(2, a.apptNo);
                ps.executeUpdate();
            }
        } else if (!a.apptStat.equals("Attended")) {
            String query = "UPDATE appointments SET apptstat = 'Attended' WHERE appt_no = ?";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, a.apptNo);
                ps.executeUpdate();
            }
        }
        if (a.refNo != null && (a.refStat.equals("Issued") || a.refStat.equals("Arranged"))) {
            try (PreparedStatement ps = con.prepareStatement("UPDATE referrals SET refstat = 'Received' WHERE ref_no = ?")) {
                ps.setString(1, a.refNo);
                ps.executeUpdate();
            }
        }
        return null;
    }

    // attendance taken away from an appointment: it goes to the state the user picked (with a note),
    // and its referral is not Received anymore unless another appointment still has attendance.
    // both notes are checked first, so if one doesn't fit nothing is changed.
    // returns an error message (then the caller rolls back) or null if ok
    private static String releaseAppointment(Connection con, String apptNo, String newState, String note)
            throws SQLException {
        ApptInfo a = getAppointment(con, apptNo);
        if (a == null) return "Appointment " + apptNo + " doesn't exist anymore.";
        String apptRemarks = addRemark(a.remarks, note);
        if (apptRemarks == null) return remarksFull("appointment", apptNo, "Appointments");

        // does the referral have to go back from Received?
        String newRefStat = null;
        String refRemarks = null;
        if (a.refNo != null && "Received".equals(a.refStat)) {
            // is there another appointment of this referral that still has attendance?
            int otherAttended;
            String query = "SELECT COUNT(*) FROM appointments x JOIN service_attendance s ON s.appt_no = x.appt_no " +
                    "WHERE x.ref_no = ? AND x.appt_no <> ?";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, a.refNo);
                ps.setString(2, apptNo);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    otherAttended = rs.getInt(1);
                }
            }
            if (otherAttended == 0) {
                // Arranged if it still has a booking that isn't cancelled, otherwise back to Issued
                int plans;
                query = "SELECT COUNT(*) FROM appointments WHERE ref_no = ? AND apptstat <> 'Cancelled'";
                try (PreparedStatement ps = con.prepareStatement(query)) {
                    ps.setString(1, a.refNo);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        plans = rs.getInt(1);
                    }
                }
                newRefStat = (plans > 0) ? "Arranged" : "Issued";

                String oldRemarks = null;
                try (PreparedStatement ps = con.prepareStatement("SELECT remarks FROM referrals WHERE ref_no = ?")) {
                    ps.setString(1, a.refNo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) oldRemarks = rs.getString("remarks");
                    }
                }
                refRemarks = addRemark(oldRemarks, "No longer Received: " + note);
                if (refRemarks == null) return remarksFull("referral", a.refNo, "Referrals");
            }
        }

        // both notes fit, now save
        String query = "UPDATE appointments SET apptstat = ?, remarks = ? WHERE appt_no = ?";
        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setString(1, newState);
            ps.setString(2, apptRemarks);
            ps.setString(3, apptNo);
            ps.executeUpdate();
        }
        if (newRefStat != null) {
            query = "UPDATE referrals SET refstat = ?, remarks = ? WHERE ref_no = ?";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, newRefStat);
                ps.setString(2, refRemarks);
                ps.setString(3, a.refNo);
                ps.executeUpdate();
            }
        }
        return null;
    }

    // ---------- create ----------

    // saves a new contact. for attendance, the contact + attendance row + appointment + referral
    // are saved in one transaction, so either all of it is saved or nothing is
    public static String addContact(Connection con, Contact c, boolean reviewed) throws SQLException {
        startTransaction(con);
        try {
            EpisodeInfo ep = isBlank(c.getPregNo()) ? null : getEpisode(con, c.getPregNo());
            String error = validateFields(c, ep, manilaNow());
            if (error == null && contactExists(con, c.getContNo().trim()))
                error = "Contact ref " + c.getContNo().trim() + " already exists.";

            ApptInfo appt = null;
            if (error == null && c.isAttendance()) {
                lockAppointment(con, c.getApptNo().trim());
                appt = getAppointment(con, c.getApptNo().trim());
                error = validateAttendance(c, ep, appt, reviewed);
            }
            if (error != null) {
                con.rollback();
                return error;
            }

            String query = "INSERT INTO contacts (cont_no, preg_no, contdt, recorddt, contype, worker, notes) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setString(1, c.getContNo().trim());
                ps.setString(2, c.getPregNo());
                ps.setTimestamp(3, Timestamp.valueOf(c.getContDt()));
                ps.setTimestamp(4, Timestamp.valueOf(c.getRecordDt()));
                ps.setString(5, c.getConType());
                ps.setString(6, c.getWorker().trim());
                ps.setString(7, clean(c.getNotes()));
                ps.executeUpdate();
            }
            insertDetails(con, c);
            if (appt != null) {
                String noteError = markAttended(con, appt, c.getContNo().trim());
                if (noteError != null) {
                    con.rollback();   // undo the contact we just inserted
                    return noteError;
                }
            }

            con.commit();
            return null;
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            endTransaction(con);
        }
    }

    // ---------- correct ----------

    // ref, episode and kind can't be changed. "original" is the copy the user opened,
    // if the saved record changed since then nothing is saved (stale save check).
    // for attendance, moving it to another appointment needs oldApptState for the old one (Scheduled or Missed)
    public static String correctContact(Connection con, Contact original, Contact changed,
                                        boolean reviewed, String oldApptState) throws SQLException {
        if (!original.getContNo().equals(changed.getContNo())
                || !original.getPregNo().equals(changed.getPregNo())
                || !original.getConType().equals(changed.getConType()))
            return "Contact ref, episode and kind can't be changed. If one of these is wrong, "
                    + "delete the entry and record it again.";

        startTransaction(con);
        try {
            Contact saved = getContact(con, original.getContNo(), true);
            if (saved == null) {
                con.rollback();
                return "This contact doesn't exist anymore (someone may have deleted it). Please refresh.";
            }
            if (!saved.sameAs(original)) {
                con.rollback();
                return "Someone else changed this contact after you opened it. Please refresh and open it again.";
            }

            EpisodeInfo ep = getEpisode(con, changed.getPregNo());
            String error = validateFields(changed, ep, manilaNow());

            ApptInfo newAppt = null;
            boolean newLink = false;   // linked to a different appointment than before
            boolean moving = false;    // and there was an old appointment that has to be released
            if (error == null && changed.isAttendance()) {
                newLink = !changed.getApptNo().trim().equals(original.getApptNo());
                moving = newLink && original.getApptNo() != null;
                if (moving && !("Scheduled".equals(oldApptState) || "Missed".equals(oldApptState)))
                    error = "Choose what the old appointment should become: Scheduled or Missed.";
                if (error == null) {
                    if (original.getApptNo() != null) lockAppointment(con, original.getApptNo());
                    lockAppointment(con, changed.getApptNo().trim());
                    newAppt = getAppointment(con, changed.getApptNo().trim());
                    // review is only needed when attendance goes to a new appointment
                    error = validateAttendance(changed, ep, newAppt, reviewed || !newLink);
                }
            }
            if (error != null) {
                con.rollback();
                return error;
            }

            String query = "UPDATE contacts SET contdt = ?, recorddt = ?, worker = ?, notes = ? WHERE cont_no = ?";
            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setTimestamp(1, Timestamp.valueOf(changed.getContDt()));
                ps.setTimestamp(2, Timestamp.valueOf(changed.getRecordDt()));
                ps.setString(3, changed.getWorker().trim());
                ps.setString(4, clean(changed.getNotes()));
                ps.setString(5, changed.getContNo());
                ps.executeUpdate();
            }

            String noteError = null;
            if (!changed.isAttendance()) {
                replaceDetails(con, changed);
            } else if (original.getApptNo() == null) {
                // the attendance row was missing, add it now
                replaceDetails(con, changed);
                noteError = markAttended(con, newAppt, changed.getContNo());
            } else {
                query = "UPDATE service_attendance SET appt_no = ?, provider = ?, attendrf = ? WHERE cont_no = ?";
                try (PreparedStatement ps = con.prepareStatement(query)) {
                    ps.setString(1, changed.getApptNo().trim());
                    ps.setString(2, changed.getProvider().trim());
                    ps.setString(3, changed.getAttendRf().trim());
                    ps.setString(4, changed.getContNo());
                    ps.executeUpdate();
                }
                if (moving) {
                    noteError = releaseAppointment(con, original.getApptNo(), oldApptState,
                            "Attendance " + changed.getContNo() + " moved to " + changed.getApptNo().trim()
                                    + " on " + manilaToday() + " (was linked to the wrong appointment)");
                    newAppt = getAppointment(con, changed.getApptNo().trim());   // read again, referral may have changed
                }
                if (noteError == null) noteError = markAttended(con, newAppt, changed.getContNo());
            }
            if (noteError != null) {
                con.rollback();   // undo everything above
                return noteError;
            }

            con.commit();
            return null;
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            endTransaction(con);
        }
    }

    // ---------- delete ----------

    // deletes a contact that was entered by mistake. a reason is required.
    // if it was attendance, the user picks what the appointment becomes (Scheduled or Missed)
    // and a Received referral without other attendance goes back to Arranged. all in one transaction
    public static String deleteContact(Connection con, Contact original, String reason, String apptState)
            throws SQLException {
        if (isBlank(reason)) return "Please give the reason why this entry is an error.";
        if (original.getApptNo() != null && !("Scheduled".equals(apptState) || "Missed".equals(apptState)))
            return "Choose what the appointment should become: Scheduled or Missed.";

        startTransaction(con);
        try {
            Contact saved = getContact(con, original.getContNo(), true);
            if (saved == null) {
                con.rollback();
                return "This contact doesn't exist anymore. Please refresh.";
            }
            if (!saved.sameAs(original)) {
                con.rollback();
                return "Someone else changed this contact after you opened it. Please refresh and check it again.";
            }
            if (saved.getApptNo() != null) lockAppointment(con, saved.getApptNo());

            // delete the details first because of the foreign keys
            for (String table : new String[]{"home_visit", "phone_contact", "service_attendance"}) {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM " + table + " WHERE cont_no = ?")) {
                    ps.setString(1, saved.getContNo());
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM contacts WHERE cont_no = ?")) {
                ps.setString(1, saved.getContNo());
                ps.executeUpdate();
            }

            if (saved.getApptNo() != null) {
                String noteError = releaseAppointment(con, saved.getApptNo(), apptState,
                        "Attendance " + saved.getContNo() + " deleted on " + manilaToday()
                                + " as an entry error: " + reason.trim());
                if (noteError != null) {
                    con.rollback();   // the contact is not deleted
                    return noteError + " A shorter reason may also fit.";
                }
            }
            con.commit();
            return null;
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            endTransaction(con);
        }
    }
}
