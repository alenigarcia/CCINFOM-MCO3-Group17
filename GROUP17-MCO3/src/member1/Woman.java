package member1;

import database.DBconnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Woman {
    static final List<String> REGSTAT = List.of("Active", "MovedOut", "Inactive");

    // ask the database for every brgy's code and name
    // returns every barangay as {brgy_code, brgy_name}
    static List<String[]> listBarangays(Connection db_con) throws SQLException{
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

    static List<String[]> findPossibleMatches(Connection db_con, String lastname, String firstname) throws SQLException{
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
    static boolean referenceExists(Connection db_con, String woman_no) throws SQLException{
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

    static List<String[]> searchWomen(Connection db_con, String woman_no, String name,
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
    static String[] getWoman(Connection db_con, String woman_no) throws SQLException{
        String query =  "SELECT w.woman_no, w.lastname, w.frstname, w.midname, w.birthdt, " +
                        "w.address, b.brgyname, w.phone, w.regdate, w.regstat " +
                        "FROM women w " +
                        "JOIN barangay b ON b.brgycode = w.brgycode " +
                        "WHERE w.woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;

                return new String[]{
                        rs.getString("woman_no"),
                        rs.getString("lastname"),
                        rs.getString("frstname"),
                        nz(rs.getString("midname")),
                        rs.getDate("birthdt") == null ? "unknown" : rs.getDate("birthdt").toString(),
                        rs.getString("address"),
                        rs.getString("brgyname"),
                        nz(rs.getString("phone")),
                        rs.getString("regdate").toString(),
                        rs.getString("regstat")};
            }
        }
    }

    // takes all of a woman's episode references
    // builds a list of {episode reference, enrolment date, state}
    // list is empty if a woman has none
    static List<String[]> listEpisodesRefs(Connection db_con, String woman_no) throws SQLException{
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
    private static boolean isBlank(String s){ return s == null || s.trim().isEmpty(); }
    private static String nz(String s){ return s == null ? "" : s; }

    static String register(Connection db_con, String woman_no, String lastname, String firstname,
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

    static String updateWoman(Connection db_con, String woman_no, String lastname, String firstname,
                              String midname, LocalDate birthdt, String address, String brgy_code,
                              String phone, LocalDate regdate, String regstat,
                              String oldLast, String oldFirst, String oldAddress) throws SQLException{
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
                        "WHERE woman_no = ? AND lastname = ? AND frstname = ? AND address = ?";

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
            stmt.setString(11, oldLast);
            stmt.setString(12, oldFirst);
            stmt.setString(13, oldAddress);
            if(stmt.executeUpdate() == 0) return "Her record changed or was not found. Reload and try again.";
        }
        return null;
    }

    static String deleteWoman(Connection db_con, String woman_no) throws SQLException{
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

    // CLI: will remove when GUI is implemented --------------------------------------
    static boolean yesNo(String message) {
        while (true) {
            String s = Input.text(message + " (y/n): ", true).toLowerCase();
            if (s.equals("y")) return true;
            if (s.equals("n")) return false;
            System.out.println("    Please type y (yes) or n (no).");
        }
    }

    static String chooseBarangay(Connection db_con, String title, boolean optional) throws SQLException {
        List<String[]> barangays = listBarangays(db_con);
        if (barangays.isEmpty()) {
            System.out.println("No barangay exist yet. Request cannot continue.");
            return null;
        }

        List<String> menu = new ArrayList<>();
        for (String[] b : barangays) {
            menu.add(b[0] + " - " + b[1]);
        }

        int i = Input.choose(title, menu, optional);
        if (i >= 0) return barangays.get(i)[0];
        return null;
    }

    public static void add() {
        System.out.println("\n===== Register a new Woman =====");
        try (Connection con = DBconnection.getConnection()) {

            String woman_no = Input.text("Reference (e.g. WM-00231): ", true);
            if (referenceExists(con, woman_no)) {
                System.out.println("  Woman already exists. ");
                return;
            }

            String lastname = Input.text("Family name: ", true);
            String firstname = Input.text("Given name: ", true);
            String midname = Input.text("Middle name (Press Enter to skip): ", false);
            LocalDate birthdt = Input.date("Birth date (Enter if unknown)", false);
            String address = Input.text("Current address: ", true);
            String brgy_code = chooseBarangay(con, "Current barangay:", false);
            if (brgy_code == null) return;
            String phone = Input.text("Phone (Enter to skip): ", false);
            LocalDate regdate = Input.date("Actual registration date", true);
            int choice = Input.choose("Registration state: ", REGSTAT, false);
            String regstat = REGSTAT.get(choice);

            List<String[]> matches = findPossibleMatches(con, lastname, firstname);
            if(!matches.isEmpty()){
                System.out.println("\nPossible matches already registered:");
                for (String[] m : matches) {
                    System.out.println(" " + m[0] + " | " + m[1] + ", " + m[2] + " " + m[3]
                            + " | born " + m[4] + " | " + m[5]);
                }
                if(!yesNo("Is the new woman a different person from the following?")) {
                    System.out.println("    Cancelled. Please use the existing record instead.");
                    return;
                }
            }

            String error = register(con, woman_no, lastname, firstname, midname, birthdt,
                    address, brgy_code, phone, regdate, regstat);
            if(error != null) System.out.println("  " + error + " Nothing was saved.");
            else System.out.println("  Saved " + woman_no + ".");

        } catch (SQLException e) {
            System.out.println("   Database error, nothing was saved: " + e.getMessage());
        }
    }

    public static void view(Connection db_con, String woman_no) throws SQLException {
        String[] w = getWoman(db_con, woman_no);
        if (w == null) {
            System.out.println("  No woman has that reference.");
            return;
        }

        System.out.println("\n  Reference:    " + w[0]);
        System.out.println("  Name:         " + w[1] + ", " + w[2] + " " + w[3]);
        System.out.println("  Birth date:   " + w[4]);
        System.out.println("  Address:      " + w[5]);
        System.out.println("  Barangay:     " + w[6]);
        System.out.println("  Phone:        " + (w[7].isEmpty() ? "none" : w[7]));
        System.out.println("  Registered:   " + w[8]);
        System.out.println("  State:        " + w[9]);

        List<String[]> episodes = listEpisodesRefs(db_con, woman_no);
        if (episodes.isEmpty()) {
            System.out.println("  Episodes:     none");
        } else {
            System.out.println("  Episodes:");
            for (String[] e : episodes) {
                System.out.println("    " + e[0] + " | enrolled " + e[1] + " | " + e[2]);
            }
        }
    }

    public static void search() {
        System.out.println("\n===== Search women (press Enter to skip any filter) =====");
        try (Connection con = DBconnection.getConnection()) {

            String woman_no = Input.text("Reference: ", false);
            String name = Input.text("Family or given name: ", false);
            LocalDate birthdt = Input.date("Birth date", false);
            String brgy_code = chooseBarangay(con, "Barangay:", true);
            String address = Input.text("Address: ", false);
            String phone = Input.text("Phone: ", false);

            List<String[]> rows = searchWomen(con, woman_no, name, birthdt, brgy_code, address, phone);

            if (rows.isEmpty()) {
                System.out.println("\n  No women match those filters.");
                return;
            }

            System.out.println("\n  " + rows.size() + " match(es):");
            for (String[] r : rows) {
                System.out.println("  " + r[0] + " | " + r[1] + ", " + r[2] + " " + r[3]
                        + " | born " + r[4] + " | " + r[5] + " | registered " + r[6] + " | " + r[7]);
            }

            // similar names: same family and given name appear more than once
            for (int i = 0; i < rows.size(); i++) {
                for (int j = i + 1; j < rows.size(); j++) {
                    if (rows.get(i)[1].equalsIgnoreCase(rows.get(j)[1])
                            && rows.get(i)[2].equalsIgnoreCase(rows.get(j)[2])) {
                        System.out.println("\n  Note: some women share the same name. "
                                + "Check the reference or birth date before choosing.");
                        i = rows.size();
                        break;
                    }
                }
            }
            // pick one to view
            String pick = Input.text("\nEnter a reference to view details (Enter to go back): ", false);
            if (pick != null) view(con, pick);

        } catch (SQLException e) {
            System.out.println("   Database error: " + e.getMessage());
        }
    }

    public static void update() {
        System.out.println("\n===== Update a woman's details =====");
        try (Connection con = DBconnection.getConnection()) {

            String woman_no = Input.text("Reference of the woman to update: ", true);
            String[] w = getWoman(con, woman_no);
            if (w == null) {
                System.out.println("  No woman has that reference.");
                return;
            }
            view(con, woman_no);
            System.out.println("\n  Press Enter to keep a value as it is. The reference cannot be changed.");

            // detect if someone changed her records
            String oldLast = w[1], oldFirst = w[2], oldAddress = w[5];

            String lastname = Input.text("Family name [" + w[1] + "]: ", false);
            if (isBlank(lastname)) lastname = w[1];
            String firstname = Input.text("Given name [" + w[2] + "]: ", false);
            if (isBlank(firstname)) firstname = w[2];
            String midname = Input.text("Middle name [" + w[3] + "]: ", false);
            if (isBlank(midname)) midname = w[3];

            LocalDate birthdt = Input.date("Birth date [" + w[4] + "]", false);
            if (birthdt == null && !w[4].equals("unknown")) birthdt = LocalDate.parse(w[4]);

            String address = Input.text("Current address [" + w[5] + "]: ", false);
            if (isBlank(address)) address = w[5];

            String brgy_code = Episode.currentBrgyCode(con, woman_no);
            if (yesNo("Change her current barangay (now " + w[6] + ")? Her past episodes will not change.")) {
                brgy_code = chooseBarangay(con, "New current barangay:", false);
                if (brgy_code == null) return;
            }

            String phone = Input.text("Phone [" + w[7] + "]: ", false);
            if (isBlank(phone)) phone = w[7];

            LocalDate regdate = Input.date("Registration date [" + w[8] + "]", false);
            if (regdate == null) regdate = LocalDate.parse(w[8]);

            int choice = Input.choose("Registration state (now " + w[9] + "):", REGSTAT, true);
            String regstat = (choice >= 0) ? REGSTAT.get(choice) : w[9];

            String error = updateWoman(con, woman_no, lastname, firstname, midname, birthdt, address,
                    brgy_code, phone, regdate, regstat, oldLast, oldFirst, oldAddress);
            System.out.println(error != null ? "  " + error + " Nothing was saved." : "  Saved changes to " + woman_no + ".");
        } catch (SQLException e) {
            System.out.println("   Database error: " + e.getMessage());
        }
    }

    public static void delete() {
        System.out.println("\n===== Delete an erroneous registration =====");
        try (Connection con = DBconnection.getConnection()) {

            String woman_no = Input.text("Reference of the woman to delete: ", true);
            if (getWoman(con, woman_no) == null) {
                System.out.println("  No woman has that reference.");
                return;
            }
            view(con, woman_no);
            System.out.println("\n  Only registrations made by mistake should be deleted.");
            if (!yesNo("Delete this registration permanently?")) {
                System.out.println("  Cancelled.");
                return;
            }

            String error = deleteWoman(con, woman_no);
            System.out.println(error != null ? "  " + error : "  Deleted " + woman_no + ".");

        } catch (SQLException e) {
            System.out.println("   Database error: " + e.getMessage());
        }

        // ------------------------------------------------------------------------------------
    }
}