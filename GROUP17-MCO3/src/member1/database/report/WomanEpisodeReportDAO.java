package member1.database.report;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class WomanEpisodeReportDAO {

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    // check the inputs before running the report
    static String checkReport(LocalDate start, LocalDate end, int minCount) {
        if (start == null) return "Enrolment start date is required.";
        if (end == null) return "Enrolment end date is required.";
        if (end.isBefore(start)) return "The end date cannot be before the start date.";
        if (minCount < 0) return "The minimum episode count cannot be negative.";
        return null;
    }

    static List<String[]> reportRows(Connection db_con, LocalDate start, LocalDate end,
                                     String woman_no, String lastname, String brgy_code,
                                     String regstat, String pregstat, int minCount) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        String query = "SELECT w.woman_no, w.lastname, w.frstname, b.brgyname, w.regstat, " +
                "COUNT(p.preg_no) AS episodes " +
                "FROM women w " +
                "JOIN barangay b ON b.brgycode = w.brgycode " +
                "LEFT JOIN pregnancies p ON p.woman_no = w.woman_no " +
                "AND p.enrolldt BETWEEN ? AND ? ";
        params.add(start);
        params.add(end);

        if (!isBlank(pregstat)) {
            query += " AND p.pregstat = ? ";
            params.add(pregstat);
        }

        // the woman filters go in the WHERE
        query += " WHERE w.regdate <= ? ";
        params.add(end);

        if (!isBlank(woman_no)) {
            query += " AND w.woman_no = ? ";
            params.add(woman_no.trim());
        }

        if (!isBlank(lastname)) {
            query += " AND w.lastname LIKE ? ";
            params.add("%" + lastname.trim() + "%");
        }

        if (!isBlank(brgy_code)) {
            query += " AND w.brgycode = ? ";
            params.add(brgy_code);
        }

        if (!isBlank(regstat)) {
            query += " AND w.regstat = ? ";
            params.add(regstat);
        }

        query += " GROUP BY w.woman_no, w.lastname, w.frstname, b.brgyname, w.regstat " +
                "HAVING COUNT(p.preg_no) >= ? " +
                "ORDER BY episodes DESC, w.lastname, w.frstname, w.woman_no";
        params.add(minCount);

        try (PreparedStatement stmt = db_con.prepareStatement(query)) {
            for (int i = 0; i < params.size(); i++) {
                Object v = params.get(i);
                if (v instanceof LocalDate) stmt.setDate(i + 1, Date.valueOf((LocalDate) v));
                else if (v instanceof Integer) stmt.setInt(i + 1, (Integer) v);
                else stmt.setString(i + 1, (String) v);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString("woman_no"),
                            rs.getString("lastname"),
                            rs.getString("frstname"),
                            rs.getString("brgyname"),
                            rs.getString("regstat"),
                            String.valueOf(rs.getInt("episodes"))});
                }
            }
        }
        return rows;
    }
}