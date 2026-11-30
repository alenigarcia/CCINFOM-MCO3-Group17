package member4.database.report;

import member2.database.DBconnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// report 4 queries

// one row per enrolment barangay + activity kind. dates use the actual activity time (contdt), not recorddt
// unanswered calls are still counted as activities


public class ContactActivityReportDAO {

    public List<Object[]> find(LocalDate start, LocalDate end, String barangay,
                               String kind, String episode, String worker, int minimum)
            throws SQLException {
        try (Connection db = DBconnection.getConnection()) {
            return find(db, start, end, barangay, kind, episode, worker, minimum);
        }
    }

    public List<Object[]> find(Connection db, LocalDate start, LocalDate end, String barangay,
                               String kind, String episode, String worker, int minimum)
            throws SQLException {
        if (start == null || end == null)
            throw new IllegalArgumentException("Both the start and end dates are required.");
        if (end.isBefore(start))
            throw new IllegalArgumentException("The start date can't be after the end date.");
        if (minimum < 0)
            throw new IllegalArgumentException("Minimum activity count must be a nonnegative whole number.");

        // barangay comes from the episode (pregnancies), not where the woman lives now
        StringBuilder sql = new StringBuilder(
            "SELECT b.brgycode, b.brgyname, c.contype, COUNT(*) AS activities, " +
            "COUNT(DISTINCT p.preg_no) AS episodes, COUNT(DISTINCT p.woman_no) AS women " +
            "FROM contacts c JOIN pregnancies p ON p.preg_no = c.preg_no " +
            "JOIN barangay b ON b.brgycode = p.brgycode " +
            "WHERE c.contdt >= ? AND c.contdt < ? ");
        List<String> filters = new ArrayList<>();
        addFilter(sql, filters, "p.brgycode = ?", barangay, false);
        addFilter(sql, filters, "c.contype = ?", kind, false);
        addFilter(sql, filters, "c.preg_no = ?", episode, false);
        addFilter(sql, filters, "c.worker LIKE ?", worker, true);   // a text selection, not a staff ID
        sql.append("GROUP BY b.brgycode, b.brgyname, c.contype HAVING COUNT(*) >= ? ")
           .append("ORDER BY activities DESC, b.brgycode, c.contype");

        List<Object[]> rows = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement(sql.toString())) {
            // from the start of the first day up to (not including) midnight after the last day
            ps.setTimestamp(1, Timestamp.valueOf(start.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
            int i = 3;
            for (String value : filters) ps.setString(i++, value);
            ps.setInt(i, minimum);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{rs.getString(1), rs.getString(2), rs.getString(3),
                            rs.getLong(4), rs.getLong(5), rs.getLong(6)});
                }
            }
        }
        return rows;
    }

    // for the barangay dropdown
    public List<String[]> barangays() throws SQLException {
        List<String[]> list = new ArrayList<>();
        try (Connection db = DBconnection.getConnection();
             PreparedStatement ps = db.prepareStatement("SELECT brgycode, brgyname FROM barangay ORDER BY brgycode");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new String[]{rs.getString(1), rs.getString(2)});
        }
        return list;
    }

    public boolean episodeExists(String episode) throws SQLException {
        try (Connection db = DBconnection.getConnection();
             PreparedStatement ps = db.prepareStatement("SELECT 1 FROM pregnancies WHERE preg_no = ?")) {
            ps.setString(1, episode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void addFilter(StringBuilder sql, List<String> filters, String condition, String value, boolean contains) {
        if (value != null && !value.trim().isEmpty()) {
            sql.append("AND ").append(condition).append(' ');
            String v = value.trim();
            if (contains)
                v = "%" + v.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            filters.add(v);
        }
    }
}
