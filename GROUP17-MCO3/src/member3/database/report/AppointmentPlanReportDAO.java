package member3.database.report;

import member3.database.appointment.AppointmentDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class AppointmentPlanReportDAO {

    // Count plans and distinct episodes and women within each group.

    public List<Object[]> getReport(LocalDate start, LocalDate end, String facility, String service, String state, String barangay, int minimum) throws SQLException {
        if (start == null || end == null || start.isAfter(end) || minimum < 0) throw new IllegalArgumentException("Enter valid inclusive dates and a nonnegative minimum.");
        String sql = "SELECT f.fac_no,f.facname,s.svc_name,a.apptstat,COUNT(*) AS total_appointments,COUNT(DISTINCT a.preg_no) AS total_episodes,COUNT(DISTINCT p.woman_no) AS total_women " +
            "FROM appointments a " +
            "JOIN facilities f ON f.fac_no=a.fac_no " +
            "JOIN services s ON s.svc_code=a.svc_code " +
            "JOIN pregnancies p ON p.preg_no=a.preg_no " +
            "WHERE a.schedat >= ? AND a.schedat < ?";
        List<Object> args = new ArrayList<>();
        args.add(start.atStartOfDay());
        // Include the entire final day of the report period.
        args.add(end.plusDays(1).atStartOfDay());
        String[] columns = {"f.fac_no", "a.svc_code", "a.apptstat", "p.brgycode"};
        String[] filters = {facility, service, state, barangay};
        for (int i = 0; i < columns.length; i++) if (filters[i] != null && !filters[i].isBlank()) {
            sql += " AND " + columns[i] + " = ?";
            args.add(filters[i]);
        }
        sql += " GROUP BY f.fac_no,f.facname,s.svc_name,a.apptstat HAVING COUNT(*) >= ? ORDER BY total_appointments DESC,f.fac_no,s.svc_name,a.apptstat";
        args.add(minimum);
        return AppointmentDAO.query(sql, args.toArray());
    }
}
