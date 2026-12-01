package member1.database.woman;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class WomanDAO {
    public static final List<String> REGSTAT = List.of("Active", "MovedOut", "Inactive");

    // ask the database for every brgy's code and name
    // returns every barangay as {brgy_code, brgy_name}
    public static List<String[]> listBarangays(Connection db_con) throws SQLException{
        List<String[]> result = new ArrayList<>();

        String query =  "SELECT brgycode, brgyname " +
                        "FROM barangay " +
                        "ORDER BY brgycode";

        // create statement that will carry the query to the database
        try(Statement stmt = db_con.createStatement()) {
            // run the query to get the rows back
            try(ResultSet rs = stmt.executeQuery(query)){
                while(rs.next()){
                    // for each row, read the code and make a {code, name} pair
                    String brgy_code = rs.getString("brgycode");
                    String brgy_name = rs.getString("brgyname");
                    result.add(new String[]{brgy_code, brgy_name}); //add the {code, name} to the list
                }
            }
        }
        return result;
    }

    public static List<String[]> findPossibleMatches(Connection db_con, String lastname, String firstname) throws SQLException{
        List<String[]> matches = new ArrayList<>();

        String query =  "SELECT w.woman_no, w.lastname, w.frstname, w.midname, w.birthdt, b.brgyname " +
                        "FROM women w " +
                        "JOIN barangay b ON b.brgycode = w.brgycode " +
                        "WHERE w.lastname = ? AND w.frstname = ? " +
                        "ORDER BY w.woman_no";

        // prepare the query and fill the two blanks (?) with the last and first names
        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, lastname);
            stmt.setString(2, firstname);

            // run the query to get the rows back
            try(ResultSet rs = stmt.executeQuery()) {
                while(rs.next()){
                    // read details
                    String woman_no = rs.getString("woman_no");
                    String last = rs.getString("lastname");
                    String first = rs.getString("frstname");
                    String mid = nz(rs.getString("midname"));
                    String born = (rs.getDate("birthdt") == null) ? "unknown" : rs.getDate("birthdt").toString();
                    String brgy = rs.getString("brgyname");
                    matches.add(new String[]{woman_no, last, first, mid, born, brgy});
                }
            }
        }
        return matches;
    }

    // check in the database whether a woman with this reference exists.
    public static boolean referenceExists(Connection db_con, String woman_no) throws SQLException{
        String query =  "SELECT 1 " +
                        "FROM women " +
                        "WHERE woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                return rs.next();
            }
        }
    }

    public static List<String[]> searchWomen(Connection db_con, String woman_no, String name,
                                      LocalDate birthdt, String brgy_code,
                                      String address, String phone) throws SQLException{
        List<String[]> rows = new ArrayList<>();
        List<Object> params = new ArrayList<>(); // values for the ? blanks, in order

        // query gets every woman with her barangay name
        String query =  "SELECT w.woman_no, w.lastname, w.frstname, w.midname, w.birthdt, " +
                        "b.brgyname, w.regdate, w.regstat " +
                        "FROM women w " +
                        "JOIN barangay b ON b.brgycode = w.brgycode " +
                        "WHERE 1 = 1 ";

        // for each filter that the user filled in, add a query text
        // add its value to the params list
        if(!isBlank(woman_no)){
            query += " AND w.woman_no LIKE ? ";
            params.add("%" + woman_no.trim() + "%");
        }

        if(!isBlank(name)){
            // LIKE ? and % value % so 'Marq' finds 'Marquez'
            query += " AND (w.lastname LIKE ? OR w.frstname LIKE ?) ";
            params.add("%" + name.trim() + "%");
            params.add("%" + name.trim() + "%");
        }

        if(birthdt != null){
            query += " AND w.birthdt = ? ";
            params.add(birthdt);
        }

        if(!isBlank(brgy_code)){
            query += " AND w.brgycode = ? ";
            params.add(brgy_code);
        }

        if(!isBlank(address)){
            query += " AND w.address LIKE ? ";
            params.add("%" + address.trim() + "%");
        }

        if(!isBlank(phone)){
            query += " AND w.phone LIKE ? ";
            params.add("%" + phone.trim() + "%");
        }

        // sort by family name, given name, and reference
        query += " ORDER BY w.lastname, w.frstname, w.woman_no";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            for (int i = 0; i < params.size(); i++){
                Object value = params.get(i);
                if (value instanceof LocalDate) stmt.setDate(i + 1, Date.valueOf((LocalDate) value));
                else stmt.setString(i + 1, (String)value);
            }

            try(ResultSet rs = stmt.executeQuery()){
                while(rs.next()){
                    rows.add(new String[]{
                            rs.getString("woman_no"),
                            rs.getString("lastname"),
                            rs.getString("frstname"),
                            nz(rs.getString("midname")),
                            rs.getDate("birthdt") == null ? "unknown" : rs.getDate("birthdt").toString(),
                            rs.getString("brgyname"),
                            rs.getString("regdate").toString(),
                            rs.getString("regstat")});
                }
            }
        }
        return rows;
    }

    // Read a woman's saved details
    // return null if no row comes back
    public static Woman getWoman(Connection db_con, String woman_no) throws SQLException{
        String query =  "SELECT woman_no, lastname, frstname, midname, birthdt, " +
                        "address, brgycode, phone, regdate, regstat " +
                        "FROM women " +
                        "WHERE woman_no = ?";


        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;

                Date born = rs.getDate("birthdt");   // may be null if unknown

                return new Woman(
                        rs.getString("woman_no"),
                        rs.getString("lastname"),
                        rs.getString("frstname"),
                        nz(rs.getString("midname")),
                        born == null ? null : born.toLocalDate(),
                        rs.getString("address"),
                        rs.getString("brgycode"),
                        nz(rs.getString("phone")),
                        rs.getDate("regdate").toLocalDate(),
                        rs.getString("regstat"));
            }
        }
    }

    // look up a barangay's name from its code
    public static String getBrgyName(Connection db_con, String brgy_code) throws SQLException{
        String query =  "SELECT brgyname " +
                        "FROM barangay " +
                        "WHERE brgycode = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, brgy_code);

            try(ResultSet rs = stmt.executeQuery()){
                return rs.next() ? rs.getString("brgyname") : null;
            }
        }
    }

    // takes all of a woman's episode references
    // builds a list of {episode reference, enrolment date, state}
    // list is empty if a woman has none
    public static List<String[]> listEpisodesRefs(Connection db_con, String woman_no) throws SQLException{
        List <String[]> rows = new ArrayList<>();

        String query =  "SELECT preg_no, enrolldt, pregstat " +
                        "FROM pregnancies " +
                        "WHERE woman_no = ? " +
                        "ORDER BY enrolldt DESC, preg_no";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                while(rs.next()){
                    rows.add(new String[]{
                            rs.getString("preg_no"),
                            rs.getString("enrolldt"),
                            rs.getString("pregstat")});
                }
            }
        }
        return rows;
    }
    public static boolean isBlank(String s){ return s == null || s.trim().isEmpty(); }
    private static String nz(String s){ return s == null ? "" : s; }

    public static String register(Connection db_con, String woman_no, String lastname, String firstname,
                           String midname, LocalDate birthdt, String address, String brgy_code,
                           String phone, LocalDate regdate, String regstat) throws SQLException{
        if(isBlank(woman_no)) return "Woman reference code is required.";
        if(isBlank(lastname)) return "Family name is required.";
        if(isBlank(firstname)) return "Given name is required.";
        if(isBlank(address)) return "Address is required.";
        if(isBlank(brgy_code)) return "Barangay code is required.";
        if(regdate == null) return "Registration date is required.";
        if(regstat == null || !REGSTAT.contains(regstat)) return "Registration status is required.";

        // dates cannot be in the future
        if(birthdt != null && birthdt.isAfter(LocalDate.now())) return "Birth date cannot be in the future.";
        if(regdate.isAfter(LocalDate.now())) return "Registration time cannot be in the future.";

        String query =  "SELECT 1 " +
                        "FROM women " +
                        "WHERE woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(rs.next()) return "Woman already exists."; //if a row comes back, woman already exists
            }
        }


        // otherwise, save new registration
        String insertQuery =    "INSERT INTO women (woman_no, lastname, frstname, midname, birthdt, " +
                                "address, brgycode, phone, regdate, regstat) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement stmt = db_con.prepareStatement(insertQuery)){
            stmt.setString(1, woman_no);
            stmt.setString(2, lastname);
            stmt.setString(3, firstname);
            stmt.setString(4, midname);
            stmt.setDate(5, birthdt == null ? null: Date.valueOf(birthdt));
            stmt.setString(6, address);
            stmt.setString(7, brgy_code);
            stmt.setString(8, phone);
            stmt.setDate(9, Date.valueOf(regdate));
            stmt.setString(10, regstat);
            stmt.executeUpdate();
        }
        return null;
    }

    public static String updateWoman(Connection db_con, String woman_no, String lastname, String firstname,
                              String midname, LocalDate birthdt, String address, String brgy_code,
                              String phone, LocalDate regdate, String regstat,
                              Woman old) throws SQLException{
        // required values
        if(isBlank(woman_no)) return "Woman reference code is required.";
        if(isBlank(lastname)) return "Family name is required.";
        if(isBlank(firstname)) return "Given name is required.";
        if(isBlank(address)) return "Address is required.";
        if(isBlank(brgy_code)) return "Barangay code is required.";
        if(regdate == null) return "Registration date is required.";
        if(regstat == null || !REGSTAT.contains(regstat)) return "Registration status is required.";

        // dates cannot be in the future
        if(birthdt != null && birthdt.isAfter(LocalDate.now())) return "Birth date cannot be in the future.";
        if(regdate.isAfter(LocalDate.now())) return "Registration time cannot be in the future.";


        // registration date cannot move after her earliest episode
        String earliestQuery =  "SELECT MIN(enrolldt) " +
                                "FROM pregnancies " +
                                "WHERE woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(earliestQuery)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                rs.next();
                Date earliest = rs.getDate(1);
                if(earliest != null && regdate.isAfter(earliest.toLocalDate()))
                    return "Registration date cannot be after her earliest episode enrolment (" + earliest + ").";
            }
        }

        String query =  "UPDATE women " +
                        "SET lastname = ?, frstname = ?, midname = ?, birthdt = ?, address = ?, " +
                        "brgycode = ?, phone = ?, regdate = ?, regstat = ? " +
                        "WHERE woman_no = ? AND lastname = ? AND frstname = ? AND COALESCE(midname,'') = ? " +
                        "AND birthdt <=> ? AND address = ? AND brgycode = ? AND COALESCE(phone,'') = ? " +
                        "AND regdate = ? AND regstat = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, lastname);
            stmt.setString(2, firstname);
            stmt.setString(3, midname);
            stmt.setDate(4, birthdt == null ? null: Date.valueOf(birthdt));
            stmt.setString(5, address);
            stmt.setString(6, brgy_code);
            stmt.setString(7, phone);
            stmt.setDate(8, Date.valueOf(regdate));
            stmt.setString(9, regstat);
            stmt.setString(10, woman_no);
            stmt.setString(11, old.getLastname());
            stmt.setString(12, old.getFirstname());
            stmt.setString(13, old.getMidname());
            stmt.setDate(14, old.getBirthdt() == null ? null : Date.valueOf(old.getBirthdt()));
            stmt.setString(15, old.getAddress());
            stmt.setString(16, old.getBrgyCode());
            stmt.setString(17, old.getPhone());
            stmt.setDate(18, Date.valueOf(old.getRegdate()));
            stmt.setString(19, old.getRegstat());
            if(stmt.executeUpdate() == 0) return "Her record changed or was not found. Reload and try again.";
        }
        return null;
    }

    public static String deleteWoman(Connection db_con, String woman_no) throws SQLException{
        String countQuery = "SELECT COUNT(*) FROM pregnancies WHERE woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(countQuery)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                rs.next();
                if(rs.getInt(1) > 0) return "She has episodes, so her registration cannot be deleted.";
            }
        }

        String query = "DELETE FROM women WHERE woman_no = ?";
        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);
            if(stmt.executeUpdate() == 0) return "No woman has that reference.";
        }
        return null;
    }
}