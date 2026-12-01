package member1.database.episode;

import member1.database.woman.Woman;
import member1.database.woman.WomanDAO;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class EpisodeDAO {

    static boolean isBlank(String s) {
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
        if(edd == null && !isBlank(eddsrc)) return "A source was provided without an estimated delivery date";

        if(enrolldt.isAfter(LocalDate.now())) return "Enrolment date cannot be in the future.";

        // the woman must exist, the enrolment cannot be before her registration date
        Woman w = WomanDAO.getWoman(db_con, woman_no);
        if (w == null) return "No woman has that reference.";
        LocalDate regdate = w.getRegdate();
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

        // query gets every episode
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

        // newest enrolment first, then reference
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
    static Episode getEpisode(Connection db_con, String preg_no) throws SQLException {
        String query =  "SELECT preg_no, woman_no, enrolldt, edd, eddsrc, brgycode, " +
                        "leadwrk, pregstat, closedt, closersn, remarks " +
                        "FROM pregnancies " +
                        "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);

            try(ResultSet rs = stmt.executeQuery()){
                if(!rs.next()) return null;

                Date edd = rs.getDate("edd");           // null if unknown
                Date closedt = rs.getDate("closedt");   // null while still Monitoring

                return new Episode(
                        rs.getString("preg_no"),
                        rs.getString("woman_no"),
                        rs.getDate("enrolldt").toLocalDate(),
                        edd == null ? null : edd.toLocalDate(),
                        rs.getString("eddsrc"),
                        rs.getString("brgycode"),
                        rs.getString("leadwrk"),
                        rs.getString("pregstat"),
                        closedt == null ? null : closedt.toLocalDate(),
                        rs.getString("closersn"),
                        rs.getString("remarks"));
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
                                 String leadwrk, String remarks, Episode old) throws SQLException{
        // required values
        if(isBlank(leadwrk)) return "Lead worker is required.";
        if(edd != null && isBlank(eddsrc)) return "An estimated delivery date needs its source.";
        if(edd == null && !isBlank(eddsrc)) return "A source was given without an estimated delivery date.";

        // only update if the episode is still as it was when the form was opened
        String query =  "UPDATE pregnancies " +
                        "SET edd = ?, eddsrc = ?, leadwrk = ?, remarks = ? " +
                        "WHERE preg_no = ? AND edd <=> ? AND eddsrc <=> ? " +
                        "AND leadwrk = ? AND remarks <=> ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setDate(1, edd == null ? null : Date.valueOf(edd));
            stmt.setString(2, isBlank(eddsrc) ? null : eddsrc.trim());
            stmt.setString(3, leadwrk.trim());
            stmt.setString(4, isBlank(remarks) ? null : remarks.trim());
            stmt.setString(5, preg_no);

            stmt.setDate(6, old.getEdd() == null ? null : Date.valueOf(old.getEdd()));
            stmt.setString(7, old.getEddsrc());
            stmt.setString(8, old.getLeadwrk());
            stmt.setString(9, old.getRemarks());

            if(stmt.executeUpdate() == 0) return "The episode was changed or not found. Reload and try again.";
        }
        return null;
    }

    // counts scheduled appointments that closing would cancel
    static int countPendingAppointments(Connection db_con, String preg_no) throws SQLException{
        String query = "SELECT COUNT(*) FROM appointments WHERE preg_no = ? AND apptstat = 'Scheduled'";
        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);
            try(ResultSet rs = stmt.executeQuery()){
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // counts issued or arranged referrals that closing would cancel
    static int countPendingReferrals(Connection db_con, String preg_no) throws SQLException{
        String query = "SELECT COUNT(*) FROM referrals WHERE preg_no = ? AND refstat IN ('Issued', 'Arranged')";
        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);
            try(ResultSet rs = stmt.executeQuery()){
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    static String closeEpisode(Connection db_con, String preg_no, String newStat,
                               LocalDate closedt, String closersn) throws SQLException {
        // required values
        if (!newStat.equals("Transferred") && !newStat.equals("Closed")) return "State must be Transferred or Closed.";
        if (closedt == null) return "Ending date is required.";
        if (isBlank(closersn)) return "Ending reason is required.";
        if (closedt.isAfter(LocalDate.now())) return "Ending date cannot be in the future.";

        Episode e = getEpisode(db_con, preg_no);
        if (e == null) return "No episode has that reference.";
        if (!e.getPregstat().equals("Monitoring")) return "Only a Monitoring episode can be transferred or closed.";
        if (closedt.isBefore(e.getEnrolldt())) return "Ending date cannot be before enrolment (" + e.getEnrolldt() + ").";

        db_con.setAutoCommit(false);

        try {
            // cancel scheduled appointments
            String apptQuery =  "UPDATE appointments SET apptstat = 'Cancelled', " +
                                "remarks = CONCAT_WS('; ', remarks, 'Closed with the episode') " +
                                "WHERE preg_no = ? AND apptstat = 'Scheduled'";
            try (PreparedStatement stmt = db_con.prepareStatement(apptQuery)) {
                stmt.setString(1, preg_no);
                stmt.executeUpdate();
            }

            // cancel issued or arranged referrals
            String refQuery =   "UPDATE referrals SET refstat = 'Cancelled', " +
                                "remarks = CONCAT_WS('; ', remarks, 'Closed with the episode') " +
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
        int appointments = countLinked(db_con, "appointments", preg_no);
        int referrals = countLinked(db_con, "referrals", preg_no);
        int contacts = countLinked(db_con, "contacts", preg_no);
        if(appointments + referrals + contacts > 0)
            return "This episode has " + appointments + " appointment(s), " + referrals + " referral(s) and "
                    + contacts + " contact(s), so it cannot be deleted.";

        String query =  "DELETE FROM pregnancies " +
                        "WHERE preg_no = ?";

        try(PreparedStatement stmt = db_con.prepareStatement(query)){
            stmt.setString(1, preg_no);
            if(stmt.executeUpdate() == 0) return "No episode has that reference.";
        }
        return null;
    }
}