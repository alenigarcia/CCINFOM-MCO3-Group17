package member1;

import database.DBconnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Episode {

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    // check in the database whether a pregnancy with this reference exists.
    static boolean episodeExists(Connection db_con, String preg_no) throws SQLException{
        String query =  "SELECT 1 " +
                        "FROM pregnancies " +
                        "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);

            try(ResultSet rs = stmt.executeQuery()){
                return rs.next();
            }
        }
    }

    // gets the code of woman's current barangay
    static String currentBrgyCode(Connection db_con, String woman_no) throws SQLException{
        String query =  "SELECT brgycode " +
                        "FROM women " +
                        "WHERE woman_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;
                return rs.getString("brgycode");
            }
        }
    }

    // finds the current monitoring episode, if there is.
    // there should not be unexplained simultaneous current monitoring records
    static String findMonitoring(Connection db_con, String woman_no) throws SQLException{
        String query = "SELECT preg_no " +
                        "FROM pregnancies " +
                        "WHERE woman_no = ? AND pregstat = 'Monitoring' " +
                        "ORDER BY enrolldt DESC, preg_no " +
                        "LIMIT 1";  // returns the newest one

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, woman_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;
                return rs.getString("preg_no");
            }
        }
    }

    static String addEpisode(Connection db_con, String preg_no, String woman_no, LocalDate enrolldt,
                             LocalDate edd, String eddsrc, String brgy_code,
                             String leadwrk, String remarks) throws SQLException{
        // required fields
        if(isBlank(preg_no)) return "Episode reference is required";
        if(isBlank(woman_no)) return "Woman reference is required";
        if(enrolldt == null) return "enrolment date is required";
        if(isBlank(brgy_code)) return "Barangay code is required";
        if(isBlank(leadwrk)) return "Lead worker is required";

        // estimated deliv date (edd) and its source should be both filled or both empty
        if(edd != null && isBlank(eddsrc)) return "An estimated delivery date needs a source.";
        if(edd == null && !isBlank(eddsrc)) return "An source was provided without an estimated delivery date";

        if(enrolldt.isAfter(LocalDate.now())) return "Enrolment date cannot be in the future.";

        // the woman must exit, the enrolment cannot be before her registration date
        String[] w = Woman.getWoman(db_con, woman_no);
        if (w == null) return "No woman has that reference.";
        LocalDate regdate = LocalDate.parse(w[8]);
        if(enrolldt.isBefore(regdate)) return "Enrolment date cannot be before her registration date (" + regdate + ").";

        if(episodeExists(db_con, preg_no)) return "Episode already exists.";

        // Optional episode remarks explain coordination circumstances
        // a second Monitoring episode should indicate an explanation in the remarks
        String current = findMonitoring(db_con, woman_no);
        if(current != null && isBlank(remarks))
            return "She already has a Monitoring episode (" + current + "). Explain in remarks why a second one is needed.";

        String insertQuery =    "INSERT INTO pregnancies (preg_no, woman_no, enrolldt, edd, eddsrc, " +
                                "brgycode, leadwrk, pregstat, remarks) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, 'Monitoring', ?)";

        try(PreparedStatement stmt = db_con.prepareStatement(insertQuery)){
            stmt.setString(1, preg_no);
            stmt.setString(2, woman_no);
            stmt.setDate(3, Date.valueOf(enrolldt));
            stmt.setDate(4, edd == null ? null : Date.valueOf(edd));
            stmt.setString(5, isBlank(eddsrc) ? null : eddsrc.trim());
            stmt.setString(6,  brgy_code);
            stmt.setString(7, leadwrk.trim());
            stmt.setString(8, isBlank(remarks) ? null : remarks.trim());
            stmt.execute();
        }
        return null;
    }

    static List<String[]> searchEpisodes(Connection db_con, String preg_no, String woman_no,
                                         LocalDate from, LocalDate to, String brgy_code,
                                         String leadwrk, String pregstat) throws SQLException{
        List<String[]> rows = new ArrayList<>();
        List<Object> params = new ArrayList<>(); // values for the ? blanks, in order

        // query gets every woman with her barangay name
        String query =  "SELECT p.preg_no, p.woman_no, p.enrolldt, p.edd, p.eddsrc, p.pregstat, " +
                        "p.closedt, p.closersn " +
                        "FROM pregnancies p " +
                        "WHERE 1 = 1 ";

        // for each filter that the user filled in, add a query text
        // add its value to the params list
        if(!isBlank(preg_no)){
            query += " AND p.preg_no LIKE ? ";
            params.add("%" + preg_no.trim() + "%");
        }

        if(!isBlank(woman_no)){
            query += " AND p.woman_no LIKE ? ";
            params.add("%" + woman_no.trim() + "%");
        }

        if(from != null){
            query += " AND p.enrolldt >= ? ";
            params.add(from);
        }

        if(to != null){
            query += " AND p.enrolldt <= ? ";
            params.add(to);
        }

        if(!isBlank(brgy_code)){
            query += " AND p.brgycode = ? ";
            params.add(brgy_code);
        }

        if(!isBlank(leadwrk)){
            query += " AND p.leadwrk LIKE ? ";
            params.add("%" + leadwrk.trim() + "%");
        }

        if(!isBlank(pregstat)){
            query += " AND p.pregstat= ? ";
            params.add(pregstat);
        }

        // sort by family name, given name, and reference
        query += " ORDER BY enrolldt DESC, p.preg_no";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            for (int i = 0; i < params.size(); i++){
                Object value = params.get(i);
                if (value instanceof LocalDate) stmt.setDate(i + 1, Date.valueOf((LocalDate) value));
                else stmt.setString(i + 1, (String)value);
            }

            try(ResultSet rs = stmt.executeQuery()){
                while(rs.next()){
                    rows.add(new String[]{
                            rs.getString("preg_no"),
                            rs.getString("woman_no"),
                            rs.getString("enrolldt"),
                            rs.getDate("edd") == null ? "none" : rs.getString("edd"),
                            rs.getString("eddsrc") == null ? "" : rs.getString("eddsrc"),
                            rs.getString("pregstat"),
                            rs.getString("closedt") == null ? "" : rs.getString("closedt"),
                            rs.getString("closersn") == null ? "" : rs.getString("closersn")});
                }
            }
        }
        return rows;
    }

    // reads a saved episode's details
    static String[] getEpisode(Connection db_con, String preg_no) throws SQLException{
        String query =  "SELECT p.preg_no, p.woman_no, p.enrolldt, p.edd, p.eddsrc, b.brgyname, " +
                "p.leadwrk, p.pregstat, p.closedt, p.closersn, p.remarks " +
                "FROM pregnancies p " +
                "JOIN barangay b ON b.brgycode = p.brgycode " +
                "WHERE p.preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;

                String[] e = new String[11];

                for(int i = 0; i < 11; i++){
                    String v = rs.getString(i + 1);
                    e[i] = (v == null) ? "" : v;
                }
                return e;
            }
        }
    }

    // allows the user to see why an episode cannot be deleted and what history it has
    static int countLinked(Connection db_con, String table, String preg_no) throws SQLException{
        String query =  "SELECT COUNT(*) " +
                "FROM " + table + " " +
                "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);

            try(ResultSet rs = stmt.executeQuery()){
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    static String correctEpisode(Connection db_con, String preg_no, LocalDate edd, String eddsrc,
                                 String leadwrk, String remarks) throws SQLException{
        // required values
        if(isBlank(leadwrk)) return "Lead worker is required.";
        if(edd != null && isBlank(eddsrc)) return "An estimated delivery date needs its source.";
        if(edd == null && !isBlank(eddsrc)) return "A source was given without an estimated delivery date.";

        String query =  "UPDATE pregnancies " +
                "SET edd = ?, eddsrc = ?, leadwrk = ?, remarks = ? " +
                "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setDate(1, edd == null ? null : Date.valueOf(edd));
            stmt.setString(2, isBlank(eddsrc) ? null : eddsrc.trim());
            stmt.setString(3, leadwrk.trim());
            stmt.setString(4, isBlank(remarks) ? null : remarks.trim());
            stmt.setString(5, preg_no);
            if(stmt.executeUpdate() == 0) return "No episode has that reference.";
        }
        return null;
    }

    static String closeEpisode(Connection db_con, String preg_no, String newStat,
                               LocalDate closedt, String closersn) throws SQLException {
        // required values
        if (!newStat.equals("Transferred") && !newStat.equals("Closed")) return "State must be Transferred or Closed.";
        if (closedt == null) return "Ending date is required.";
        if (isBlank(closersn)) return "Ending reason is required.";
        if (closedt.isAfter(LocalDate.now())) return "Ending date cannot be in the future.";

        String[] e = getEpisode(db_con, preg_no);
        if (e == null) return "No episode has that reference.";
        if (!e[7].equals("Monitoring")) return "Only a Monitoring episode can be transferred or closed.";
        if (closedt.isBefore(LocalDate.parse(e[2]))) return "Ending date cannot be before enrolment (" + e[2] + ").";

        db_con.setAutoCommit(false);

        try {
            // cancel scheduled appointments
            String apptQuery = "UPDATE appointments SET apptstat = 'Cancelled' " +
                    "WHERE preg_no = ? AND apptstat = 'Scheduled'";
            try (PreparedStatement stmt = db_con.prepareStatement(apptQuery)) {
                stmt.setString(1, preg_no);
                stmt.executeUpdate();
            }

            // cancel issued or arranged referrals
            String refQuery = "UPDATE referrals SET refstat = 'Cancelled' " +
                    "WHERE preg_no = ? AND refstat IN ('Issued', 'Arranged')";

            try (PreparedStatement stmt = db_con.prepareStatement(refQuery)) {
                stmt.setString(1, preg_no);
                stmt.executeUpdate();
            }

            // close the episode
            // cancelled items are retained in history and nothing is deleted
            String epQuery =    "UPDATE pregnancies SET pregstat = ?, closedt = ?, closersn = ? " +
                                "WHERE preg_no = ? AND pregstat = 'Monitoring'";

            try (PreparedStatement stmt = db_con.prepareStatement(epQuery)) {
                stmt.setString(1, newStat);
                stmt.setDate(2, Date.valueOf(closedt));
                stmt.setString(3, closersn.trim());
                stmt.setString(4, preg_no);
                if (stmt.executeUpdate() == 0) {
                    db_con.rollback();
                    return "The episode was changed while you were working. Nothing was saved.";
                }
            }
            db_con.commit();
        } catch (SQLException ex){
            db_con.rollback();
            throw ex;
        } finally {
            db_con.setAutoCommit(true);
        }
        return null;
    }

    static String deleteEpisode(Connection db_con, String preg_no) throws SQLException{
        if(countLinked(db_con, "appointments", preg_no) > 0 || countLinked(db_con, "referrals", preg_no) > 0
                || countLinked(db_con, "contacts", preg_no) > 0)
            return "This episode has appointments, referrals or contacts, so it cannot be deleted.";

        String query =  "DELETE FROM pregnancies " +
                        "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);
            if(stmt.executeUpdate() == 0) return "No episode has that reference.";
        }
        return null;
    }

    // CLI: will remove when GUI is implemented -----------------------------------------------------------------------------
    static String pickWoman(Connection db_con) throws SQLException{
        while(true){
            String name = Input.text("Search the woman by family or given name (Enter to cancel): ", false);
            if(isBlank(name)) return null;

            List<String[]> rows = Woman.searchWomen(db_con, null, name, null, null, null, null);
            if(rows.isEmpty()){
                System.out.println("  No women match. Try again.");
                continue;
            }

            for(String[] r : rows){
                System.out.println("  " + r[0] + " | " + r[1] + ", " + r[2] + " " + r[3]
                        + " | born " + r[4] + " | " + r[5] + " | registered " + r[6] + " | " + r[7]);
            }

            String pick = Input.text("Enter her reference (Enter to search again): ", false);
            if(isBlank(pick)) continue;

            if(Woman.referenceExists(db_con, pick.trim())) return pick.trim();
            System.out.println("  That reference is not in the list.");
        }
    }

    public static void add(){
        System.out.println("\n===== Enrol a pregnancy-monitoring episode =====");
        try(Connection con = DBconnection.getConnection()){

            String woman_no = pickWoman(con);
            if(woman_no == null) return;

            Woman.view(con, woman_no); // show her details and existing episodes

            String preg_no = Input.text("Episode reference (e.g. PG-00231): ", true);
            if(episodeExists(con, preg_no)){
                System.out.println("  An episode with that reference already exists.");
                return;
            }

            LocalDate enrolldt = Input.date("Enrolment date", true);

            // enrolment barangay: default is her current barangay, but it may differ
            String brgy_code = currentBrgyCode(con, woman_no);
            if(!Woman.yesNo("Use her current barangay as the enrolment barangay?")){
                brgy_code = Woman.chooseBarangay(con, "Enrolment barangay:", false);
                if(brgy_code == null) return;
            }

            LocalDate edd = Input.date("Estimated delivery date (Enter if unknown)", false);
            String eddsrc = null;
            if(edd != null) eddsrc = Input.text("Source of the estimate: ", true);

            String leadwrk = Input.text("Lead coordinating worker (name): ", true);

            String current = findMonitoring(con, woman_no);
            if(current != null)
                System.out.println("\n  Note: she already has a Monitoring episode (" + current + ").");
            String remarks = Input.text("Remarks (Enter to skip): ", false);

            String error = addEpisode(con, preg_no, woman_no, enrolldt, edd, eddsrc,
                    brgy_code, leadwrk, remarks);
            if(error != null) System.out.println("  " + error + " Nothing was saved.");
            else System.out.println("  Saved episode " + preg_no + ".");

        } catch(SQLException e){
            System.out.println("   Database error, nothing was saved: " + e.getMessage());
        }
    }

    static final List<String> STATES = List.of("Monitoring", "Transferred", "Closed");

    public static void search(){
        System.out.println("\n===== Search episodes (Enter to skip any filter) =====");
        try(Connection con = DBconnection.getConnection()){
            String preg_no = Input.text("Episode reference: ", false);
            String woman_no = Input.text("Woman reference: ", false);
            LocalDate from = Input.date("Enrolled from", false);
            LocalDate to = Input.date("Enrolled to", false);
            String brgy_code = Woman.chooseBarangay(con, "Enrolment barangay:", true);
            String leadwrk = Input.text("Lead worker: ", false);
            int i = Input.choose("State:", STATES, true);
            String pregstat = (i >= 0) ? STATES.get(i) : null;

            List<String[]> rows = searchEpisodes(con, preg_no, woman_no, from, to, brgy_code, leadwrk, pregstat);
            if(rows.isEmpty()){
                System.out.println("\n  No episodes match those filters.");
                return;
            }
            System.out.println("\n  " + rows.size() + " match(es):");
            for(String[] r : rows){
                System.out.println("  " + r[0] + " | woman " + r[1] + " | enrolled " + r[2]
                        + " | EDD " + r[3] + (r[4].isEmpty() ? "" : " (" + r[4] + ")")
                        + " | " + r[5] + (r[6].isEmpty() ? "" : " | ended " + r[6] + ": " + r[7]));
            }
            String pick = Input.text("\nEnter an episode reference to view (Enter to go back): ", false);
            if(!isBlank(pick)) view(con, pick.trim());
        } catch(SQLException e){
            System.out.println("   Database error: " + e.getMessage());
        }
    }

    public static void view(Connection db_con, String preg_no) throws SQLException{
        String[] e = getEpisode(db_con, preg_no);
        if(e == null){
            System.out.println("  No episode has that reference.");
            return;
        }
        System.out.println("\n  Episode:      " + e[0]);
        System.out.println("  Woman:        " + e[1]);
        System.out.println("  Enrolled:     " + e[2]);
        System.out.println("  EDD:          " + (e[3].isEmpty() ? "unknown" : e[3] + " (" + e[4] + ")"));
        System.out.println("  Barangay:     " + e[5]);
        System.out.println("  Lead worker:  " + e[6]);
        System.out.println("  State:        " + e[7]);
        if(!e[8].isEmpty()) System.out.println("  Ended:        " + e[8] + " - " + e[9]);
        System.out.println("  Remarks:      " + (e[10].isEmpty() ? "none" : e[10]));
        System.out.println("  Appointments: " + countLinked(db_con, "appointments", preg_no));
        System.out.println("  Referrals:    " + countLinked(db_con, "referrals", preg_no));
        System.out.println("  Contacts:     " + countLinked(db_con, "contacts", preg_no));
    }

    public static void correct(){
        System.out.println("\n===== Correct an episode =====");
        try(Connection con = DBconnection.getConnection()){
            String preg_no = Input.text("Episode reference: ", true);
            String[] e = getEpisode(con, preg_no);
            if(e == null){ System.out.println("  No episode has that reference."); return; }
            view(con, preg_no);
            LocalDate edd = Input.date("New EDD (Enter if unknown)", false);
            String eddsrc = null;
            if(edd != null) eddsrc = Input.text("Source of the estimate: ", true);
            String leadwrk = Input.text("Lead worker: ", true);
            String remarks = Input.text("Remarks (Enter to clear): ", false);
            String error = correctEpisode(con, preg_no, edd, eddsrc, leadwrk, remarks);
            System.out.println(error != null ? "  " + error + " Nothing was saved." : "  Saved.");
        } catch(SQLException ex){
            System.out.println("   Database error, nothing was saved: " + ex.getMessage());
        }
    }

    public static void close(){
        System.out.println("\n===== Transfer or close an episode =====");
        try(Connection con = DBconnection.getConnection()){
            String preg_no = Input.text("Episode reference: ", true);
            if(getEpisode(con, preg_no) == null){ System.out.println("  No episode has that reference."); return; }
            view(con, preg_no);
            int i = Input.choose("New state:", List.of("Transferred", "Closed"), false);
            String newStat = List.of("Transferred", "Closed").get(i);
            LocalDate closedt = Input.date("Ending date", true);
            String closersn = Input.text("Ending reason: ", true);
            System.out.println("  Scheduled appointments and open referrals of this episode will be cancelled.");
            if(!Woman.yesNo("Continue?")) return;
            String error = closeEpisode(con, preg_no, newStat, closedt, closersn);
            System.out.println(error != null ? "  " + error + " Nothing was saved." : "  Saved.");
        } catch(SQLException ex){
            System.out.println("   Database error, nothing was saved: " + ex.getMessage());
        }
    }

    public static void delete(){
        System.out.println("\n===== Delete an erroneous episode =====");
        try(Connection con = DBconnection.getConnection()){
            String preg_no = Input.text("Episode reference: ", true);
            if(getEpisode(con, preg_no) == null){ System.out.println("  No episode has that reference."); return; }
            view(con, preg_no);
            if(!Woman.yesNo("Delete this episode permanently?")) return;
            String error = deleteEpisode(con, preg_no);
            System.out.println(error != null ? "  " + error : "  Deleted.");
        } catch(SQLException ex){
            System.out.println("   Database error: " + ex.getMessage());
        }
    }
}
    // ---------------------------------------------------------------------------------------------------------------------