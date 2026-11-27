package member1;

import database.DBconnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Report1 {

    private static boolean isBlank(String s){ return s == null || s.trim().isEmpty();}

    // check the inputs before running the report
    static String checkReport(LocalDate start, LocalDate end, int minCount){
        if(start == null) return "Enrolment start date is required.";
        if(end == null) return "Enrolment end date is required.";
        if(end.isBefore(start)) return "The end date cannot be before the start date.";
        if(minCount < 0) return "The minimum episode count cannot be negative.";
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

    // CLI: will remove when GUI is implemented -----------------------------------------------------------------------------

        private static String orAll(String s){ return isBlank(s) ? "all" : s; }

    public static void run(){
        System.out.println("\n=== Report 1: Registered Women and Episode Enrolment ===");
        try(Connection con = DBconnection.getConnection()){

            LocalDate start = Input.date("Enrolment start date", true);
            LocalDate end = Input.date("Enrolment end date", true);
            String woman_no = Input.text("Person reference (Enter for all): ", false);
            String lastname = Input.text("Family name search (Enter for all): ", false);
            String brgy_code = Woman.chooseBarangay(con, "Current barangay of the woman:", true);

            int i = Input.choose("Registration state:", Woman.REGSTAT, true);
            String regstat = (i >= 0) ? Woman.REGSTAT.get(i) : null;

            int j = Input.choose("Episode state:", Episode.STATES, true);
            String pregstat = (j >= 0) ? Episode.STATES.get(j) : null;

            int minCount = Input.nonNegativeInt("Minimum episode count", 0);

            String error = checkReport(start, end, minCount);
            if(error != null){
                System.out.println("  " + error);
                return;
            }

            List<String[]> rows = reportRows(con, start, end, woman_no, lastname, brgy_code,
                    regstat, pregstat, minCount);

            System.out.println("\nReport 1: Registered Women and Episode Enrolment");
            System.out.println("Owner: Member 1");
            System.out.println("Period: " + start + " to " + end + " (inclusive)");
            System.out.println("Date basis: episode enrolment date; women registered on or before " + end);
            System.out.println("Filters: person=" + orAll(woman_no) + ", family name=" + orAll(lastname)
                    + ", barangay=" + orAll(brgy_code) + ", registration state=" + orAll(regstat)
                    + ", episode state=" + orAll(pregstat));
            System.out.println("Minimum episode count: " + minCount);
            System.out.println();

            if(rows.isEmpty()){
                System.out.println("No women match these filters. Try widening the dates, "
                        + "removing a filter, or lowering the minimum episode count.");
            } else {
                System.out.printf("%-10s %-16s %-16s %-18s %-10s %8s%n",
                        "Reference", "Family name", "Given name", "Current barangay", "State", "Episodes");
                for(String[] r : rows){
                    System.out.printf("%-10s %-16s %-16s %-18s %-10s %8s%n", r[0], r[1], r[2], r[3], r[4], r[5]);
                }
                System.out.println("\n" + rows.size() + " woman/women listed.");
            }

            System.out.println("\nNotes: an episode count of 0 does not show that a woman has no pregnancy "
                    + "outside this register. States shown are current, not as of the end date.");

        } catch(SQLException e){
            System.out.println("Could not generate the report: " + e.getMessage());
        }
    }
}

// ----------------------------------------------------------------------------------------------------------------------