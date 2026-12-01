
package member2.database.referral;

import member2.database.DBconnection;
import java.sql.Types;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class ReferralDAO {

    //retrieve all referrals
    public List<Object[]> getAllReferrals() {

        List<Object[]> referrals = new ArrayList<>();

        String sql = """
            SELECT r.ref_no,
                   r.preg_no,
                   w.woman_no,
                   f.facname,
                   r.refdate,
                   r.purpose,
                   r.issuedby,
                   r.refstat,
                   r.remarks
            FROM referrals r
            JOIN pregnancies p ON r.preg_no = p.preg_no
            JOIN women w ON p.woman_no = w.woman_no
            JOIN facilities f ON r.fac_no = f.fac_no
            ORDER BY r.refdate DESC, r.ref_no
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                Object[] row = {
                        rs.getString("ref_no"),
                        rs.getString("preg_no"),
                        rs.getString("woman_no"),
                        rs.getString("facname"),
                        rs.getString("refdate"),
                        rs.getString("purpose"),
                        rs.getString("issuedby"),
                        rs.getString("refstat"),
                        rs.getString("remarks")
                };
                referrals.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return referrals;
    }

    //search referrals using keyword and issuedate range
    public List<Object[]> searchReferrals(String keyword) {
        return searchReferrals(keyword, null, null);
    }

    public List<Object[]> searchReferrals(
            String keyword,
            java.time.LocalDate startDate,
            java.time.LocalDate endDate) {

        List<Object[]> referrals = new ArrayList<>();

        String sql = """
        SELECT r.ref_no,
               r.preg_no,
               w.woman_no,
               f.facname,
               r.refdate,
               r.purpose,
               r.issuedby,
               r.refstat,
               r.remarks
        FROM referrals r
        JOIN pregnancies p ON r.preg_no = p.preg_no
        JOIN women w ON p.woman_no = w.woman_no
        JOIN facilities f ON r.fac_no = f.fac_no
        WHERE (
            r.ref_no LIKE ?
            OR r.preg_no LIKE ?
            OR w.woman_no LIKE ?
            OR f.facname LIKE ?
            OR f.fac_no LIKE ?
            OR r.refstat LIKE ?
        )
        AND (? IS NULL OR r.refdate >= ?)
        AND (? IS NULL OR r.refdate <= ?)
        ORDER BY r.refdate DESC, r.ref_no
        """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchValue = "%" + (keyword == null ? "" : keyword.trim()) + "%";

            for (int i = 1; i <= 6; i++) {
                statement.setString(i, searchValue);
            }

            if (startDate == null) {
                statement.setNull(7, Types.DATE);
                statement.setNull(8, Types.DATE);
            } else {
                statement.setDate(7, java.sql.Date.valueOf(startDate));
                statement.setDate(8, java.sql.Date.valueOf(startDate));
            }

            if (endDate == null) {
                statement.setNull(9, Types.DATE);
                statement.setNull(10, Types.DATE);
            } else {
                statement.setDate(9, java.sql.Date.valueOf(endDate));
                statement.setDate(10, java.sql.Date.valueOf(endDate));
            }

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Object[] row = {
                            rs.getString("ref_no"),
                            rs.getString("preg_no"),
                            rs.getString("woman_no"),
                            rs.getString("facname"),
                            rs.getString("refdate"),
                            rs.getString("purpose"),
                            rs.getString("issuedby"),
                            rs.getString("refstat"),
                            rs.getString("remarks")
                    };

                    referrals.add(row);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return referrals;
    }



    //add new member2.database.referral

    public boolean addReferral(Referral referral) {

        String sql = """
            INSERT INTO referrals
            (ref_no, preg_no, fac_no, refdate, purpose,
             issuedby, refstat, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, referral.getRefNo());
            statement.setString(2, referral.getPregNo());
            statement.setString(3, referral.getFacNo());
            statement.setString(4, referral.getRefDate());
            statement.setString(5, referral.getPurpose());
            statement.setString(6, referral.getIssuedBy());
            statement.setString(7, referral.getRefStat());
            statement.setString(8, referral.getRemarks());

            int rowsInserted = statement.executeUpdate();

            return rowsInserted > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //retrieve existing pregnancy episodes and their women
    public List<String[]> getPregnancyEpisodes() {

        List<String[]> episodes = new ArrayList<>();

        String sql = """
            SELECT p.preg_no, w.woman_no
            FROM pregnancies p
            JOIN women w ON p.woman_no = w.woman_no
            ORDER BY p.preg_no
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                episodes.add(new String[]{
                        rs.getString("preg_no"),
                        rs.getString("woman_no")
                });
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return episodes;
    }


    //retrieve existing facilities
    public List<String[]> getFacilities() {

        List<String[]> facilities = new ArrayList<>();
        String sql = """
            SELECT fac_no, facname, facstat
            FROM facilities
            ORDER BY facname, fac_no
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                facilities.add(new String[]{
                        rs.getString("fac_no"),
                        rs.getString("facname"),
                        rs.getString("facstat")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return facilities;
    }


    //check if a member2.database.referral reference alr exists
    public boolean referralExists(String refNo) {

        String sql = """
            SELECT COUNT(*)
            FROM referrals
            WHERE ref_no = ?
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, refNo);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    //retrieve the enrollment date of a pregnancy
    public LocalDate getPregnancyEnrollmentDate(String pregNo) {

        String sql = """
            SELECT enrolldt
            FROM pregnancies
            WHERE preg_no = ?
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pregNo);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getDate("enrolldt").toLocalDate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean isValidReferralDate(String refNo, LocalDate newDate) {

        String sql = """
            SELECT NOT EXISTS (
                SELECT 1
                FROM appointments a
                JOIN referrals r ON a.ref_no = r.ref_no
                WHERE r.ref_no = ?
                  AND DATE(a.bookedat) < ?
            ) AS valid_date
            """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, refNo);
            statement.setDate(2, java.sql.Date.valueOf(newDate));

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean("valid_date");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }



    //check whether a member2.database.referral can move to a requested state
    public boolean isValidReferralState(String refNo, String newState) {

        String sql = """
        SELECT
            CASE
                WHEN ? = 'Issued' THEN
                    NOT EXISTS (
                        SELECT 1
                        FROM appointments a
                        WHERE a.ref_no = r.ref_no
                    )

                WHEN ? = 'Arranged' THEN
                    EXISTS (
                        SELECT 1
                        FROM appointments a
                        WHERE a.ref_no = r.ref_no
                          AND a.preg_no = r.preg_no
                          AND a.fac_no = r.fac_no
                          AND a.apptstat <> 'Cancelled'
                    )

                WHEN ? = 'Received' THEN
                    EXISTS (
                        SELECT 1
                        FROM appointments a
                        JOIN contacts c ON c.appt_no = a.appt_no
                        WHERE a.ref_no = r.ref_no
                          AND a.preg_no = r.preg_no
                          AND a.fac_no = r.fac_no
                          AND c.preg_no = r.preg_no
                          AND c.contype = 'ServiceAttendance'
                    )

                WHEN ? = 'Cancelled' THEN
                    NOT EXISTS (
                        SELECT 1
                        FROM appointments a
                        WHERE a.ref_no = r.ref_no
                          AND a.apptstat IN ('Scheduled', 'Rescheduled')
                    )
                    AND NOT EXISTS (
                        SELECT 1
                        FROM appointments a
                        JOIN contacts c ON c.appt_no = a.appt_no
                        WHERE a.ref_no = r.ref_no
                          AND c.contype = 'ServiceAttendance'
                    )

                ELSE FALSE
            END AS valid_state

        FROM referrals r
        WHERE r.ref_no = ?
        """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, newState);
            statement.setString(2, newState);
            statement.setString(3, newState);
            statement.setString(4, newState);
            statement.setString(5, refNo);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean("valid_state");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }


    // Update referral details with stale-save protection
    public boolean updateReferral(
            String refNo,
            String newDate,
            String newPurpose,
            String newIssuer,
            String newState,
            String newRemarks,
            String oldDate,
            String oldPurpose,
            String oldIssuer,
            String oldState,
            String oldRemarks) {

        // Cancellation requires an explanation
        if ("Cancelled".equals(newState)
                && (newRemarks == null || newRemarks.trim().isEmpty())) {
            return false;
        }

        // Validate only when the referral state is changed
        if (!newState.equals(oldState)
                && !isValidReferralState(refNo, newState)) {
            return false;
        }

        String sql = """
        UPDATE referrals
        SET refdate = ?,
            purpose = ?,
            issuedby = ?,
            refstat = ?,
            remarks = ?
        WHERE ref_no = ?
          AND refdate = ?
          AND purpose = ?
          AND issuedby = ?
          AND refstat = ?
          AND COALESCE(remarks, '') = ?
        """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1,
                    java.sql.Date.valueOf(java.time.LocalDate.parse(newDate)));
            statement.setString(2, newPurpose);
            statement.setString(3, newIssuer);
            statement.setString(4, newState);
            statement.setString(5, newRemarks);
            statement.setString(6, refNo);

            statement.setDate(7,
                    java.sql.Date.valueOf(java.time.LocalDate.parse(oldDate)));
            statement.setString(8, oldPurpose);
            statement.setString(9, oldIssuer);
            statement.setString(10, oldState);
            statement.setString(11, oldRemarks);

            return statement.executeUpdate() == 1;

        } catch (SQLException | java.time.format.DateTimeParseException e) {
            e.printStackTrace();
            return false;
        }
    }


    //check can delete
    public boolean canDeleteReferral(String refNo) {

        String sql = """
        SELECT NOT EXISTS (
            SELECT 1
            FROM appointments a
            WHERE a.ref_no = r.ref_no
        ) AS no_appointments
        FROM referrals r
        WHERE r.ref_no = ?
        """;

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, refNo);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean("no_appointments");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //deletes it
    public boolean deleteReferral(String refNo) {
        if (!canDeleteReferral(refNo)) {
            return false;
        }

        String sql = "DELETE FROM referrals WHERE ref_no = ?";

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, refNo);
            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
