
package member2.database.report;

import member2.database.DBconnection;
import java.sql.*;
import java.util.*;

public class FacilityAppointmentReportDAO {

    //retrieves appt participation counts for every registered member2.database.facility.
    public List<Object[]> getFacilityAppointmentReport(
            java.time.LocalDate startDate,
            java.time.LocalDate endDate,
            int minAppointments,  String facilityNo, String facilityType, String cityCode,
                String serviceCode, String appointmentState) {

        List<Object[]> report = new ArrayList<>();

        String sql = """
            SELECT
                f.fac_no,
                f.facname,
                ft.ft_name,
                f.facstat,
                COUNT(a.appt_no) AS total_appointments,
                COUNT(DISTINCT a.preg_no) AS total_episodes,
                COUNT(DISTINCT p.woman_no) AS total_women

            FROM facilities f

            JOIN factype ft
                ON f.ft_code = ft.ft_code

            LEFT JOIN appointments a
                ON f.fac_no = a.fac_no
                AND a.schedat >= ?
                AND a.schedat < ?
                AND (? IS NULL OR a.svc_code = ?)
                AND (? IS NULL OR a.apptstat = ?)
            LEFT JOIN
                pregnancies p
                ON a.preg_no =  p.preg_no
            WHERE (? IS NULL OR f.fac_no = ?)
                AND (? IS NULL OR f.ft_code = ?)
                AND (? IS NULL OR f.citycode = ?)
            GROUP BY f.fac_no,
                f.facname,
                ft.ft_name,
                f.facstat
            HAVING COUNT(a.appt_no) >= ?
            ORDER BY
                total_appointments DESC,
                f.fac_no
            """;

        try (Connection conn = DBconnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setTimestamp(1, java.sql.Timestamp.valueOf(startDate.atStartOfDay()));
            pstmt.setTimestamp(2, java.sql.Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            pstmt.setString(3, serviceCode);
            pstmt.setString(4, serviceCode);
            pstmt.setString(5, appointmentState);
            pstmt.setString(6, appointmentState);
            pstmt.setString(7, facilityNo);
            pstmt.setString(8, facilityNo);
            pstmt.setString(9, facilityType);
            pstmt.setString(10, facilityType);
            pstmt.setString(11, cityCode);
            pstmt.setString(12, cityCode);
            pstmt.setInt(13, minAppointments);

            try (ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {
                    Object[] row = {
                            rs.getString("fac_no"),
                            rs.getString("facname"),
                            rs.getString("ft_name"),
                            rs.getString("facstat"),
                            rs.getInt("total_appointments"),
                            rs.getInt("total_episodes"),
                            rs.getInt("total_women")
                    };

                    report.add(row);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return report;
    }
}
